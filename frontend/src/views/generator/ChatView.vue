<template>
  <div class="chat-view">
    <el-card class="chat-card" v-loading="loading">
      <template #header>
        <div class="chat-header">
          <span>代码对话</span>
          <el-tag v-if="projectId" size="small" type="info">项目 #{{ projectId }}</el-tag>
        </div>
      </template>

      <div class="chat-messages" ref="messagesRef">
        <div v-if="messages.length === 0" class="empty-message">
          <el-empty description="暂无消息，开始对话吧" />
        </div>
        <div
          v-for="(msg, index) in messages"
          :key="index"
          class="message"
          :class="msg.type"
        >
          <div class="message-content">{{ msg.content }}</div>
        </div>
      </div>

      <div class="chat-input">
        <el-input
          v-model="inputMessage"
          placeholder="请输入需求描述..."
          :disabled="sending"
          @keyup.enter="sendMessage"
        >
          <template #append>
            <el-button 
              :icon="Search" 
              @click="sendMessage" 
              :loading="sending"
              :disabled="!inputMessage.trim()"
            >
              发送
            </el-button>
          </template>
        </el-input>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useGenerationStore } from '@/stores/generation'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const route = useRoute()
const generationStore = useGenerationStore()

const projectId = ref(route.params.id)
const inputMessage = ref('')
const messagesRef = ref(null)
const messages = ref([])
const loading = ref(false)
const sending = ref(false)

// 监听路由参数变化
watch(() => route.params.id, (newId) => {
  projectId.value = newId
  initChat()
})

onMounted(() => {
  initChat()
})

const initChat = () => {
  loading.value = true
  try {
    messages.value = [
      { type: 'assistant', content: '您好！我是 FJC 代码生成助手。请描述您的需求，我将为您生成相应的代码。' }
    ]
    console.log('ChatView initialized, projectId:', projectId.value)
  } finally {
    loading.value = false
  }
}

const sendMessage = async () => {
  if (!inputMessage.value.trim() || sending.value) return

  const userMsg = inputMessage.value.trim()
  messages.value.push({ type: 'user', content: userMsg })
  inputMessage.value = ''
  sending.value = true

  const thinkingIndex = messages.value.length
  messages.value.push({ type: 'assistant', content: '正在分析您的需求...' })

  await nextTick()
  scrollToBottom()

  try {
    const result = await generationStore.sendChat(userMsg)
    if (result && result.response) {
      messages.value[thinkingIndex] = { type: 'assistant', content: result.response }
    } else {
      messages.value[thinkingIndex] = { type: 'assistant', content: '抱歉，处理请求时出现问题，请稍后再试。' }
    }
  } catch (error) {
    console.error('Send message error:', error)
    messages.value[thinkingIndex] = { type: 'assistant', content: '发送失败: ' + (error.message || '未知错误') }
    ElMessage.error('发送消息失败')
  } finally {
    sending.value = false
    await nextTick()
    scrollToBottom()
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
  height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
}

.chat-card {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-header {
  font-weight: 500;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background-color: #f5f7fa;
  border-radius: 4px;
  min-height: 400px;
}

.message {
  margin-bottom: 20px;
  display: flex;
}

.message.user {
  justify-content: flex-end;
}

.message.assistant {
  justify-content: flex-start;
}

.message-content {
  max-width: 70%;
  padding: 12px 16px;
  border-radius: 8px;
  word-wrap: break-word;
}

.message.user .message-content {
  background-color: #409eff;
  color: #fff;
}

.message.assistant .message-content {
  background-color: #fff;
  border: 1px solid #e4e7ed;
}

.chat-input {
  margin-top: 20px;
  display: flex;
}

.chat-input .el-input {
  flex: 1;
}

.empty-message {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  min-height: 300px;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
