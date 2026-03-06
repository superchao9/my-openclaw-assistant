<template>
  <div class="code-viewer">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="file-info">
            <span class="file-path">{{ filePath }}</span>
            <el-tag>{{ language }}</el-tag>
          </div>
          <el-button @click="copyCode">复制</el-button>
        </div>
      </template>

      <div v-loading="loading" class="code-container">
        <pre><code>{{ content }}</code></pre>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const route = useRoute()

const projectId = route.params.id
const filePath = ref(route.query.path || '')
const content = ref('')
const language = ref('')
const loading = ref(false)

onMounted(() => {
  if (filePath.value) {
    loadFileContent()
  }
})

const loadFileContent = async () => {
  loading.value = true
  try {
    const res = await axios.get(`/api/v1/projects/${projectId}/files/content?path=${encodeURIComponent(filePath.value)}`)
    if (res.data.code === 200) {
      content.value = res.data.data.content || ''
      language.value = res.data.data.language || ''
    }
  } catch (e) {
    console.error('Failed to load file content', e)
    ElMessage.error('加载文件内容失败')
  } finally {
    loading.value = false
  }
}

const copyCode = () => {
  navigator.clipboard.writeText(content.value)
  ElMessage.success('已复制到剪贴板')
}
</script>

<style scoped>
.code-viewer {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.file-path {
  font-family: monospace;
  font-size: 14px;
  color: #606266;
}

.code-container {
  min-height: 400px;
  max-height: 600px;
  overflow: auto;
  background-color: #1e1e1e;
  border-radius: 4px;
  padding: 16px;
}

.code-container pre {
  margin: 0;
}

.code-container code {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.5;
  color: #d4d4d4;
  white-space: pre-wrap;
  word-wrap: break-word;
}
</style>
