<template>
  <div class="file-explorer">
    <el-card>
      <template #header>
        <div class="explorer-header">
          <div class="path-input">
            <el-input
              v-model="currentPath"
              placeholder="请输入文件夹路径，按回车打开"
              @keyup.enter="loadFiles"
            >
              <template #append>
                <el-button @click="loadFiles" type="primary">
                  <el-icon><FolderOpened /></el-icon>
                  打开
                </el-button>
              </template>
            </el-input>
          </div>
        </div>
        <!-- 工具栏 -->
        <div v-if="currentPath" class="toolbar">
        <!-- 磁盘选择器 (仅Windows) -->
        <el-select
          v-if="isWindows && drives.length > 0"
          v-model="currentDrive"
          size="small"
          style="width: 80px"
          @change="switchDrive"
        >
          <el-option
            v-for="drive in drives"
            :key="drive"
            :label="drive"
            :value="drive"
          />
        </el-select>

        <el-button @click="goToParent" :disabled="!canGoParent" size="small">
          <el-icon><ArrowUp /></el-icon>
          上级目录
        </el-button>
        <el-button @click="goHome" size="small">
          <el-icon><HomeFilled /></el-icon>
          工作目录
        </el-button>
        <el-button @click="refresh" size="small">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <span class="path-info">{{ files.length }} 个项目</span>
      </div>
      </template>

      <div v-if="loading" class="loading">
        <el-skeleton :rows="10" animated />
      </div>

      <div v-else-if="error" class="error">
        <el-alert :title="error" type="error" show-icon />
      </div>

      <div v-else-if="files.length === 0 && currentPath" class="empty">
        <el-empty description="该文件夹为空" />
      </div>

      <div v-else-if="!currentPath" class="empty">
        <el-empty description="正在加载...">
          <template #description>
            <p>正在获取默认路径...</p>
          </template>
        </el-empty>
      </div>

      <el-table v-else :data="files" style="width: 100%" @row-click="handleRowClick" class="file-table">
        <el-table-column width="50">
          <template #default="{ row }">
            <el-icon v-if="row.type === 'directory'" :size="20" color="#409eff"><Folder /></el-icon>
            <el-icon v-else :size="20" color="#909399"><Document /></el-icon>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="文件名" />
        <el-table-column prop="size" label="大小" width="120">
          <template #default="{ row }">
            {{ row.type === 'directory' ? '-' : formatSize(row.size) }}
          </template>
        </el-table-column>
        <el-table-column prop="modifiedTime" label="修改时间" width="180" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button
              v-if="row.type === 'file' && isCodeFile(row.name)"
              type="primary"
              link
              @click.stop="viewCode(row)"
            >
              查看代码
            </el-button>
            <el-button
              v-if="row.type === 'file'"
              type="primary"
              link
              @click.stop="downloadFile(row)"
            >
              下载
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="currentPath" class="breadcrumb">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item
            v-for="(part, index) in pathParts"
            :key="index"
            @click="navigateTo(index)"
            :class="{ clickable: index < pathParts.length - 1 }"
          >
            {{ part }}
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { FolderOpened, Folder, Document, ArrowUp, Refresh, HomeFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const router = useRouter()

const currentPath = ref('')
const files = ref([])
const loading = ref(false)
const error = ref('')
const systemInfo = ref(null)
const drives = ref([])
const currentDrive = ref('')
const isWindows = ref(false)
const defaultWorkspace = ref('')

// 获取系统信息
const loadSystemInfo = async () => {
  try {
    const res = await axios.get('/api/v1/files/system-info')
    if (res.data.code === 200) {
      systemInfo.value = res.data.data
      isWindows.value = res.data.data.isWindows
      drives.value = res.data.data.drives || []
      defaultWorkspace.value = res.data.data.defaultWorkspace

      // 设置当前磁盘
      if (isWindows.value && drives.value.length > 0) {
        // 从默认路径提取磁盘
        const match = defaultWorkspace.value.match(/^([A-Za-z]:)/)
        if (match) {
          currentDrive.value = match[1] + '\\'
        } else {
          currentDrive.value = drives.value[0]
        }
      }

      return defaultWorkspace.value
    }
  } catch (e) {
    console.error('Failed to load system info:', e)
  }
  // 降级方案
  return 'C:\\.openclaw\\workspace'
}

// 切换磁盘
const switchDrive = (drive) => {
  currentPath.value = drive
  loadFiles()
}

// 返回工作目录
const goHome = () => {
  currentPath.value = defaultWorkspace.value
  loadFiles()
}

const pathParts = computed(() => {
  if (!currentPath.value) return []
  return currentPath.value.split(/[\\/]/).filter(Boolean)
})

// 是否可以返回上级
const canGoParent = computed(() => {
  if (!currentPath.value) return false
  const parts = currentPath.value.split(/[\\/]/).filter(Boolean)
  return parts.length > 1
})

// 刷新当前目录
const refresh = () => {
  loadFiles()
  ElMessage.success('已刷新')
}

const formatSize = (bytes) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const isCodeFile = (filename) => {
  const codeExtensions = ['.java', '.js', '.vue', '.html', '.css', '.sql', '.xml', '.yml', '.yaml', '.json', '.md']
  return codeExtensions.some(ext => filename.toLowerCase().endsWith(ext))
}

const loadFiles = async () => {
  if (!currentPath.value) {
    ElMessage.warning('请输入文件夹路径')
    return
  }

  loading.value = true
  error.value = ''

  try {
    const res = await axios.get('/api/v1/files/list', {
      params: { path: currentPath.value }
    })

    if (res.data.code === 200) {
      files.value = res.data.data
    } else {
      error.value = res.data.msg || '加载失败'
      files.value = []
    }
  } catch (e) {
    error.value = '加载失败: ' + (e.response?.data?.msg || e.message)
    files.value = []
  } finally {
    loading.value = false
  }
}

// 返回上级目录
const goToParent = () => {
  if (!currentPath.value) return
  const parts = currentPath.value.split(/[\\/]/).filter(Boolean)
  if (parts.length <= 1) return // 已经是根目录
  parts.pop()
  const separator = currentPath.value.includes('\\') ? '\\' : '/'
  currentPath.value = parts.join(separator)
  // Windows 根目录需要加冒号
  if (parts.length === 1 && currentPath.value.includes(':')) {
    currentPath.value += separator
  }
  loadFiles()
}

const handleRowClick = (row) => {
  if (row.type === 'directory') {
    currentPath.value = row.path
    loadFiles()
  }
}

const navigateTo = (index) => {
  const parts = pathParts.value.slice(0, index + 1)
  currentPath.value = parts.join('\\')
  loadFiles()
}

const viewCode = (row) => {
  router.push({
    name: 'CodeViewer',
    query: { path: row.path }
  })
}

const downloadFile = (row) => {
  window.open(`/api/v1/files/download?path=${encodeURIComponent(row.path)}`)
}

onMounted(async () => {
  // 先加载系统信息获取真实路径
  const defaultPath = await loadSystemInfo()

  // 尝试从 localStorage 获取上次的路径
  const savedPath = localStorage.getItem('last-explorer-path')
  currentPath.value = savedPath || defaultPath
  loadFiles()
})
</script>

<style scoped>
.file-explorer {
  height: calc(100vh - 80px);
}

.file-explorer :deep(.el-card) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.file-explorer :deep(.el-card__header) {
  flex-shrink: 0;
  padding: 15px;
  border-bottom: 1px solid #e4e7ed;
}

.file-explorer :deep(.el-card__header) .explorer-header {
  margin-bottom: 10px;
}

.file-explorer :deep(.el-card__body) {
  flex: 1;
  overflow: auto;
  padding: 15px;
}

.explorer-header {
  display: flex;
  gap: 10px;
}

.path-input {
  flex: 1;
}

.loading,
.empty,
.error {
  padding: 40px;
}

.hint {
  color: #909399;
  font-size: 14px;
  margin-top: 10px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0 0 0;
  margin-top: 10px;
  border-top: 1px solid #e4e7ed;
  flex-wrap: wrap;
}

.toolbar :deep(.el-select) {
  flex-shrink: 0;
}

.toolbar :deep(.el-button) {
  flex-shrink: 0;
}

.path-info {
  margin-left: auto;
  color: #909399;
  font-size: 14px;
}

.file-table {
  margin-top: 10px;
}

.breadcrumb {
  margin-top: 20px;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.clickable {
  cursor: pointer;
  color: #409eff;
}

.clickable:hover {
  text-decoration: underline;
}
</style>
