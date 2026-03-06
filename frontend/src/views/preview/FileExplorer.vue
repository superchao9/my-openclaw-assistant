<template>
  <div class="file-explorer">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>文件列表</span>
          <el-button @click="loadFiles">刷新</el-button>
        </div>
      </template>

      <el-table :data="files" v-loading="loading" style="width: 100%">
        <el-table-column prop="fileName" label="文件名" />
        <el-table-column prop="filePath" label="路径" />
        <el-table-column prop="fileType" label="类型" width="120">
          <template #default="{ row }">
            <el-tag>{{ getFileTypeText(row.fileType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="language" label="语言" width="100" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewFile(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()

const projectId = route.params.id
const files = ref([])
const loading = ref(false)

onMounted(() => {
  loadFiles()
})

const loadFiles = async () => {
  loading.value = true
  try {
    const res = await axios.get(`/api/v1/projects/${projectId}/files`)
    if (res.data.code === 200) {
      files.value = res.data.data || []
    }
  } catch (e) {
    console.error('Failed to load files', e)
    ElMessage.error('加载文件列表失败')
  } finally {
    loading.value = false
  }
}

const viewFile = (file) => {
  router.push({
    name: 'CodeViewer',
    params: { id: projectId },
    query: { path: file.filePath }
  })
}

const getFileTypeText = (type) => {
  const map = {
    'SQL_SCHEMA': 'SQL',
    'BACKEND_JAVA': 'Java',
    'BACKEND_RESOURCE': '资源',
    'FRONTEND_VUE': 'Vue',
    'FRONTEND_ASSET': '资源',
    'README': 'README'
  }
  return map[type] || type
}
</script>

<style scoped>
.file-explorer {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
