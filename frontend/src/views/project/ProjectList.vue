<template>
  <div class="project-list">
    <div class="toolbar">
      <el-button type="primary" @click="showCreateDialog">
        <el-icon><Plus /></el-icon>
        新建项目
      </el-button>
    </div>

    <el-table :data="projects" v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="项目名称" />
      <el-table-column prop="description" label="描述" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="progress" label="进度" width="120">
        <template #default="{ row }">
          <el-progress :percentage="row.progress || 0" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button type="primary" link @click="viewProject(row.id)">查看</el-button>
          <el-button type="danger" link @click="deleteProject(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新建项目" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="项目名称">
          <el-input v-model="form.name" placeholder="请输入项目名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" placeholder="请输入项目描述" />
        </el-form-item>
        <el-form-item label="需求">
          <el-input v-model="form.requirement" type="textarea" :rows="4" placeholder="请输入需求描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="createProject">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useProjectStore } from '@/stores/project'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const projectStore = useProjectStore()

const projects = computed(() => projectStore.projects)
const loading = computed(() => projectStore.loading)

const dialogVisible = ref(false)
const form = ref({
  name: '',
  description: '',
  requirement: ''
})

onMounted(() => {
  projectStore.fetchProjects()
})

const showCreateDialog = () => {
  form.value = { name: '', description: '', requirement: '' }
  dialogVisible.value = true
}

const createProject = async () => {
  if (!form.value.name) {
    ElMessage.warning('请输入项目名称')
    return
  }

  const project = await projectStore.createProject(form.value)
  if (project) {
    dialogVisible.value = false
    ElMessage.success('创建成功')
    router.push(`/projects/${project.id}`)
  }
}

const viewProject = (id) => {
  router.push(`/projects/${id}`)
}

const deleteProject = (id) => {
  ElMessageBox.confirm('确定要删除该项目吗?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await projectStore.deleteProject(id)
    ElMessage.success('删除成功')
  }).catch(() => {})
}

const getStatusType = (status) => {
  const map = {
    'DRAFT': 'info',
    'ANALYZING': 'warning',
    'GENERATING': 'warning',
    'COMPLETED': 'success',
    'FAILED': 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = {
    'DRAFT': '草稿',
    'ANALYZING': '分析中',
    'GENERATING': '生成中',
    'COMPLETED': '已完成',
    'FAILED': '失败'
  }
  return map[status] || status
}
</script>

<style scoped>
.project-list {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.toolbar {
  margin-bottom: 20px;
}
</style>
