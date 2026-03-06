<template>
  <div class="project-detail">
    <el-card v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>项目详情</span>
          <el-button type="primary" @click="startGenerate" :disabled="project.status === 'GENERATING'">
            <el-icon><CaretRight /></el-icon>
            开始生成
          </el-button>
        </div>
      </template>

      <el-form label-width="100px">
        <el-form-item label="项目名称">
          <el-input v-model="project.name" disabled />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="project.description" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-tag :type="getStatusType(project.status)">{{ getStatusText(project.status) }}</el-tag>
        </el-form-item>
        <el-form-item label="进度">
          <el-progress :percentage="project.progress || 0" />
        </el-form-item>
        <el-form-item label="需求描述">
          <el-input
            v-model="requirement"
            type="textarea"
            :rows="8"
            placeholder="请输入需求描述"
            @blur="saveRequirement"
          />
        </el-form-item>
      </el-form>

      <div class="actions">
        <el-button @click="goToChat">代码对话</el-button>
        <el-button @click="goToProgress">查看进度</el-button>
        <el-button @click="goToFiles">文件预览</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProjectStore } from '@/stores/project'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const projectStore = useProjectStore()

const projectId = parseInt(route.params.id)
const loading = computed(() => projectStore.loading)
const project = computed(() => projectStore.currentProject)
const requirement = ref('')

onMounted(async () => {
  await projectStore.fetchProject(projectId)
  if (project.value) {
    requirement.value = project.value.requirement || ''
    // 保存当前项目ID到本地存储
    localStorage.setItem('fjc-current-project-id', projectId.toString())
    console.log('ProjectDetail: Saved projectId to localStorage:', projectId)
  }
})

const saveRequirement = async () => {
  await projectStore.updateRequirement(projectId, requirement.value)
  ElMessage.success('需求已保存')
}

const startGenerate = async () => {
  await projectStore.startGeneration(projectId)
  ElMessage.success('开始生成代码')
  router.push(`/generator/${projectId}/progress`)
}

const goToChat = () => {
  router.push(`/generator/${projectId}/chat`)
}

const goToProgress = () => {
  router.push(`/generator/${projectId}/progress`)
}

const goToFiles = () => {
  router.push(`/preview/${projectId}/files`)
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
.project-detail {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.actions {
  margin-top: 20px;
  display: flex;
  gap: 10px;
}
</style>
