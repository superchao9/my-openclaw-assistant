<template>
  <div class="code-viewer">
    <el-card>
      <template #header>
        <div class="viewer-header">
          <div class="file-info">
            <el-button @click="goBack" link>
              <el-icon><ArrowLeft /></el-icon>
              返回
            </el-button>
            <span class="filename">{{ fileName }}</span>
            <el-tag v-if="language" size="small" type="info">{{ language }}</el-tag>
          </div>
          <div class="actions">
            <el-button @click="copyCode" type="primary" link>
              <el-icon><CopyDocument /></el-icon>
              复制
            </el-button>
            <el-button @click="downloadFile" type="success" link>
              <el-icon><Download /></el-icon>
              下载
            </el-button>
          </div>
        </div>
      </template>

      <div v-if="loading" class="loading">
        <el-skeleton :rows="20" animated />
      </div>

      <div v-else-if="error" class="error">
        <el-alert :title="error" type="error" show-icon />
      </div>

      <div v-else class="code-container">
        <pre><code ref="codeRef" class="hljs">{{ code }}</code></pre>
      </div>
    </el-card>
  </div>
</template>

<script setup>
/**
 * CodeViewer.vue
 * 代码查看组件 - 支持语法高亮显示代码文件
 *
 * @author superchao9
 * @since 1.0.0
 */
import { ref, onMounted, computed, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, CopyDocument, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import hljs from 'highlight.js'
import 'highlight.js/styles/github-dark.css'

const route = useRoute()
const router = useRouter()

const code = ref('')
const loading = ref(false)
const error = ref('')
const codeRef = ref(null)
const filePath = ref('')

const fileName = computed(() => {
  if (!filePath.value) return ''
  const parts = filePath.value.split(/[\\/]/)
  return parts[parts.length - 1]
})

const language = computed(() => {
  if (!fileName.value) return ''
  const ext = fileName.value.split('.').pop().toLowerCase()
  const langMap = {
    'java': 'Java',
    'js': 'JavaScript',
    'vue': 'Vue',
    'html': 'HTML',
    'css': 'CSS',
    'scss': 'SCSS',
    'less': 'Less',
    'sql': 'SQL',
    'xml': 'XML',
    'yml': 'YAML',
    'yaml': 'YAML',
    'json': 'JSON',
    'md': 'Markdown',
    'txt': 'Text',
    'py': 'Python',
    'ts': 'TypeScript',
    'tsx': 'TSX',
    'jsx': 'JSX',
    'sh': 'Shell',
    'bash': 'Bash',
    'properties': 'Properties',
    'gradle': 'Gradle',
    'kt': 'Kotlin',
    'go': 'Go',
    'rs': 'Rust',
    'c': 'C',
    'cpp': 'C++',
    'h': 'C Header',
    'cs': 'C#',
    'php': 'PHP',
    'rb': 'Ruby',
    'swift': 'Swift'
  }
  return langMap[ext] || ext.toUpperCase()
})

const loadFile = async () => {
  const path = route.query.path
  if (!path) {
    error.value = '未指定文件路径'
    return
  }

  filePath.value = path
  loading.value = true
  error.value = ''

  try {
    const res = await axios.get('/api/v1/files/content', {
      params: { path: path }
    })

    if (res.data.code === 200) {
      code.value = res.data.data
      nextTick(() => {
        highlightCode()
      })
    } else {
      error.value = res.data.msg || '加载失败'
    }
  } catch (e) {
    error.value = '加载失败: ' + (e.response?.data?.msg || e.message)
  } finally {
    loading.value = false
  }
}

const highlightCode = () => {
  if (codeRef.value) {
    hljs.highlightElement(codeRef.value)
  }
}

const goBack = () => {
  router.back()
}

const copyCode = async () => {
  try {
    await navigator.clipboard.writeText(code.value)
    ElMessage.success('代码已复制到剪贴板')
  } catch (e) {
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = code.value
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    ElMessage.success('代码已复制到剪贴板')
  }
}

const downloadFile = () => {
  window.open(`/api/v1/files/download?path=${encodeURIComponent(filePath.value)}`)
}

onMounted(() => {
  loadFile()
})
</script>

<style scoped>
.code-viewer {
  height: calc(100vh - 100px);
}

.viewer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.filename {
  font-weight: 500;
  font-size: 16px;
}

.actions {
  display: flex;
  gap: 8px;
}

.loading,
.error {
  padding: 40px;
}

.code-container {
  background-color: #0d1117;
  border-radius: 8px;
  overflow: auto;
  max-height: calc(100vh - 200px);
}

.code-container pre {
  margin: 0;
  padding: 20px;
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.6;
}

.code-container code {
  font-family: inherit;
}

/* 自定义滚动条 */
.code-container::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}

.code-container::-webkit-scrollbar-track {
  background: #0d1117;
}

.code-container::-webkit-scrollbar-thumb {
  background: #30363d;
  border-radius: 5px;
}

.code-container::-webkit-scrollbar-thumb:hover {
  background: #484f58;
}
</style>
