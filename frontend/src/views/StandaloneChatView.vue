<template>
  <div class="chat-view">
    <el-card class="chat-card" v-loading="loading">
      <template #header>
        <div class="chat-header">
          <div class="header-left">
            <span class="title">🦞 OpenClaw 对话</span>
            <el-tag size="small" type="success" v-if="isConnected">已连接</el-tag>
            <el-tag size="small" type="danger" v-else>未连接</el-tag>
          </div>
          <div class="header-actions">
            <el-button size="small" @click="clearChat">
              <el-icon><Delete /></el-icon>
              清空对话
            </el-button>
          </div>
        </div>
      </template>

      <div class="chat-messages" ref="messagesRef">
        <div v-if="messages.length === 0" class="empty-message">
          <el-empty description="暂无消息，开始对话吧">
            <template #description>
              <div class="welcome-text">
                <p>我是 FJC 代码生成助手，可以帮您：</p>
                <ul>
                  <li>🗄️ 设计数据库表结构</li>
                  <li>☕ 生成 Java 后端代码</li>
                  <li>🎨 生成 Vue3 前端页面</li>
                  <li>🚀 创建完整项目</li>
                </ul>
                <p class="hint">直接描述您的需求，例如："创建一个用户管理系统"</p>
              </div>
            </template>
          </el-empty>
        </div>

        <div
          v-for="(msg, index) in messages"
          :key="index"
          class="message"
          :class="[msg.type, { 'error': msg.isError, 'rate-limit': msg.isRateLimit, 'generating': msg.isGenerating }]"
        >
          <div class="message-avatar">
            <el-avatar v-if="msg.type === 'user'" :icon="UserFilled" />
            <el-avatar v-else :icon="ChatDotRound" />
          </div>
          <div class="message-body">
            <div class="message-header">
              <span class="sender">{{ msg.type === 'user' ? '我' : 'AI助手' }}</span>
              <span class="time">{{ formatTime(msg.timestamp) }}</span>
            </div>
            <div class="message-content" v-html="renderContent(msg)"></div>
          </div>
        </div>
      </div>

      <div class="chat-input-area">
        <div v-if="rateLimitInfo.show" class="rate-limit-warning">
          <el-alert
            :title="rateLimitInfo.message"
            type="warning"
            :closable="false"
            show-icon
          />
        </div>
        <div class="chat-input">
          <el-input
            v-model="inputMessage"
            placeholder="请输入需求描述，例如：创建一个用户管理系统..."
            :disabled="sending"
            @keyup.enter="sendMessage"
            type="textarea"
            :rows="3"
            resize="none"
          />
          <div class="input-actions">
            <el-button
              type="primary"
              @click="sendMessage"
              :loading="sending"
              :disabled="!inputMessage.trim()"
              size="large"
            >
              <el-icon><Promotion /></el-icon>
              发送
            </el-button>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, computed } from 'vue'
import { useRouter } from 'vue-router'
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { Search, UserFilled, ChatDotRound, Plus, Delete, Promotion } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useGenerationStore } from '@/stores/generation'

const router = useRouter()
const generationStore = useGenerationStore()

// 配置 marked
marked.setOptions({
  highlight: function(code, lang) {
    const language = hljs.getLanguage(lang) ? lang : 'plaintext'
    return hljs.highlight(code, { language }).value
  },
  langPrefix: 'hljs language-',
  breaks: true,
  gfm: true
})

const inputMessage = ref('')
const messagesRef = ref(null)
const messages = ref([])
const loading = ref(false)
const sending = ref(false)
const isConnected = ref(true)
const rateLimitInfo = ref({ show: false, message: '' })

// 是否可以创建项目（有对话内容且最后一条是AI回复）
const canCreateProject = computed(() => {
  if (messages.value.length === 0) return false
  const lastMsg = messages.value[messages.value.length - 1]
  return lastMsg.type === 'assistant' && !lastMsg.isError && !lastMsg.isRateLimit
})

onMounted(() => {
  initChat()
  checkConnection()
})

const initChat = () => {
  loading.value = true
  try {
    // 从 localStorage 加载历史消息
    const savedMessages = localStorage.getItem('fjc-chat-messages')
    if (savedMessages) {
      messages.value = JSON.parse(savedMessages)
    }
  } finally {
    loading.value = false
  }
}

const checkConnection = async () => {
  try {
    isConnected.value = await generationStore.checkHealth()
  } catch (error) {
    isConnected.value = false
  }
}

const formatTime = (timestamp) => {
  if (!timestamp) return ''
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const renderContent = (msg) => {
  if (msg.isError || msg.isRateLimit) {
    return `<div class="error-content">${msg.content}</div>`
  }
  if (msg.type === 'assistant') {
    return marked(msg.content)
  }
  return msg.content
}

const saveMessages = () => {
  localStorage.setItem('fjc-chat-messages', JSON.stringify(messages.value))
}

// 当前任务信息
const currentTask = ref(null)
const eventSource = ref(null)

const sendMessage = async () => {
  if (!inputMessage.value.trim() || sending.value) return

  const userMsg = inputMessage.value.trim()
  messages.value.push({
    type: 'user',
    content: userMsg,
    timestamp: Date.now()
  })
  inputMessage.value = ''
  rateLimitInfo.value.show = false
  sending.value = true
  saveMessages()

  await nextTick()
  scrollToBottom()

  try {
    // 添加一个"生成中"的消息
    const generatingIndex = messages.value.length
    messages.value.push({
      type: 'assistant',
      content: '🤔 正在思考中...',
      isGenerating: true,
      timestamp: Date.now()
    })
    saveMessages()
    await nextTick()
    scrollToBottom()

    // 调用 chat 接口
    const result = await generationStore.sendChat(userMsg)

    // 更新消息
    if (result.code === 200 || result.code === 429) {
      messages.value[generatingIndex] = {
        type: 'assistant',
        content: result.response,
        isRateLimit: result.code === 429,
        timestamp: Date.now()
      }
    } else {
      messages.value[generatingIndex] = {
        type: 'assistant',
        content: '请求失败: ' + result.response,
        isError: true,
        timestamp: Date.now()
      }
    }
    saveMessages()
    sending.value = false
    await nextTick()
    scrollToBottom()

  } catch (error) {
    console.error('Send message error:', error)
    messages.value.push({
      type: 'assistant',
      content: '发送失败: ' + (error.message || '未知错误'),
      isError: true,
      timestamp: Date.now()
    })
    saveMessages()
    sending.value = false
    ElMessage.error('发送消息失败')
    await nextTick()
    scrollToBottom()
  }
}

const clearChat = () => {
  ElMessageBox.confirm('确定要清空所有对话记录吗?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // 关闭 SSE 连接
    if (eventSource.value) {
      eventSource.value.close()
      eventSource.value = null
    }
    messages.value = []
    currentTask.value = null
    sending.value = false
    localStorage.removeItem('fjc-chat-messages')
    ElMessage.success('已清空对话')
  }).catch(() => {})
}

const createNewProject = async () => {
  // 获取最后几条对话作为项目需求
  const recentMessages = messages.value.slice(-6)
  const requirement = recentMessages
    .filter(m => m.type === 'user')
    .map(m => m.content)
    .join('\n')

  try {
    const { value: projectName } = await ElMessageBox.prompt(
      '请输入项目名称',
      '创建项目',
      {
        confirmButtonText: '创建',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：user-management-system',
        inputValidator: (value) => {
          if (!value) return '请输入项目名称'
          if (!/^[a-zA-Z][a-zA-Z0-9_-]*$/.test(value)) {
            return '项目名称只能包含字母、数字、下划线和横线，且必须以字母开头'
          }
          return true
        }
      }
    )

    if (projectName) {
      // 调用后端创建项目
      const result = await generationStore.createProjectFromChat({
        name: projectName,
        requirement: requirement,
        messages: recentMessages
      })

      if (result) {
        ElMessage.success('项目创建成功')
        router.push(`/projects/${result.id}`)
      }
    }
  } catch (error) {
    // 用户取消
  }
}

const scrollToBottom = () => {
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}
</script>

<style scoped>
.chat-view {
  height: calc(100vh - 80px);
  display: flex;
  flex-direction: column;
}

.chat-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-card :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 15px;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title {
  font-weight: 500;
  font-size: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f7fa;
  border-radius: 4px;
  min-height: 200px;
}

.empty-message {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  min-height: 300px;
}

.welcome-text {
  text-align: left;
  color: #606266;
}

.welcome-text ul {
  list-style: none;
  padding: 0;
  margin: 15px 0;
}

.welcome-text li {
  margin: 8px 0;
  font-size: 14px;
}

.welcome-text .hint {
  margin-top: 20px;
  color: #909399;
  font-size: 13px;
}

.message {
  margin-bottom: 20px;
  display: flex;
  gap: 12px;
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.message-body {
  max-width: 80%;
  display: flex;
  flex-direction: column;
}

.message.user .message-body {
  align-items: flex-end;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
  color: #909399;
}

.message.user .message-header {
  flex-direction: row-reverse;
}

.sender {
  font-weight: 500;
}

.message-content {
  padding: 12px 16px;
  border-radius: 8px;
  background-color: #fff;
  border: 1px solid #e4e7ed;
  word-wrap: break-word;
  line-height: 1.6;
}

.message.user .message-content {
  background-color: #409eff;
  color: #fff;
  border: none;
}

.message.error .message-content {
  background-color: #fef0f0;
  border-color: #fde2e2;
  color: #f56c6c;
}

.message.rate-limit .message-content {
  background-color: #fdf6ec;
  border-color: #faecd8;
  color: #e6a23c;
}

.message.generating .message-content {
  background-color: #f0f9ff;
  border-color: #bae6fd;
  color: #0369a1;
  position: relative;
}

.message.generating .message-content::after {
  content: '';
  display: inline-block;
  width: 3px;
  height: 16px;
  background-color: #0369a1;
  margin-left: 4px;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

/* Markdown 样式 */
:deep(.message-content) {
  h1, h2, h3, h4, h5, h6 {
    margin: 16px 0 8px;
    font-weight: 600;
  }

  h1 { font-size: 1.5em; }
  h2 { font-size: 1.3em; }
  h3 { font-size: 1.1em; }

  p {
    margin: 8px 0;
  }

  code {
    background-color: #f4f4f5;
    padding: 2px 6px;
    border-radius: 4px;
    font-family: 'Courier New', monospace;
    font-size: 0.9em;
  }

  pre {
    background-color: #f6f8fa;
    padding: 16px;
    border-radius: 8px;
    overflow-x: auto;
    margin: 12px 0;

    code {
      background-color: transparent;
      padding: 0;
    }
  }

  ul, ol {
    margin: 8px 0;
    padding-left: 20px;
  }

  li {
    margin: 4px 0;
  }

  table {
    border-collapse: collapse;
    margin: 12px 0;
    width: 100%;
  }

  th, td {
    border: 1px solid #dcdfe6;
    padding: 8px 12px;
    text-align: left;
  }

  th {
    background-color: #f5f7fa;
    font-weight: 600;
  }

  blockquote {
    border-left: 4px solid #409eff;
    margin: 12px 0;
    padding: 8px 16px;
    background-color: #f5f7fa;
    color: #606266;
  }
}

:deep(.message.user .message-content) {
  code {
    background-color: rgba(255, 255, 255, 0.2);
    color: #fff;
  }
}

.chat-input-area {
  margin-top: 15px;
  flex-shrink: 0;
  background-color: #fff;
  border-top: 1px solid #e4e7ed;
  padding-top: 15px;
}

.rate-limit-warning {
  margin-bottom: 10px;
}

.chat-input {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.input-actions {
  display: flex;
  justify-content: flex-end;
}

.error-content {
  color: inherit;
}
</style>
