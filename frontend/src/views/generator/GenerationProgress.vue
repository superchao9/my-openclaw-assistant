<template>
  <div class="generation-progress">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>代码生成进度</span>
          <el-button @click="refreshProgress">刷新</el-button>
        </div>
      </template>

      <div class="progress-info">
        <el-progress
          :percentage="progress"
          :status="progressStatus"
          :stroke-width="20"
        />

        <div class="status-text">
          <el-tag :type="statusType">{{ statusText }}</el-tag>
        </div>

        <div v-if="errorMsg" class="error-message">
          <el-alert type="error" :title="errorMsg" show-icon />
        </div>

        <div class="steps">
          <div class="step" :class="{ active: progress >= 10, completed: progress > 10 }">
            <div class="step-icon">1</div>
            <div class="step-text">需求分析</div>
          </div>
          <div class="step-line" :class="{ active: progress > 30 }"></div>
          <div class="step" :class="{ active: progress >= 30, completed: progress > 30 }">
            <div class="step-icon">2</div>
            <div class="step-text">SQL生成</div>
          </div>
          <div class="step-line" :class="{ active: progress > 50 }"></div>
          <div class="step" :class="{ active: progress >= 50, completed: progress > 50 }">
            <div class="step-icon">3</div>
            <div class="step-text">后端代码</div>
          </div>
          <div class="step-line" :class="{ active: progress > 70 }"></div>
          <div class="step" :class="{ active: progress >= 70, completed: progress > 70 }">
            <div class="step-icon">4</div>
            <div class="step-text">前端代码</div>
          </div>
          <div class="step-line" :class="{ active: progress > 90 }"></div>
          <div class="step" :class="{ active: progress >= 90, completed: progress === 100 }">
            <div class="step-icon">5</div>
            <div class="step-text">完成</div>
          </div>
        </div>

        <div class="actions">
          <el-button v-if="status === 'COMPLETED'" type="primary" @click="goToFiles">
            查看生成文件
          </el-button>
          <el-button v-if="status === 'FAILED'" type="primary" @click="retry">
            重新生成
          </el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useProjectStore } from '@/stores/project'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const projectStore = useProjectStore()

const projectId = route.params.id
const progress = ref(0)
const status = ref('DRAFT')
const errorMsg = ref('')

let timer = null

const progressStatus = computed(() => {
  if (status.value === 'FAILED') return 'exception'
  if (status.value === 'COMPLETED') return 'success'
  return undefined
})

const statusType = computed(() => {
  const map = {
    'DRAFT': 'info',
    'ANALYZING': 'warning',
    'GENERATING': 'warning',
    'COMPLETED': 'success',
    'FAILED': 'danger'
  }
  return map[status.value] || 'info'
})

const statusText = computed(() => {
  const map = {
    'DRAFT': '草稿',
    'ANALYZING': '分析中',
    'GENERATING': '生成中',
    'COMPLETED': '已完成',
    'FAILED': '失败'
  }
  return map[status.value] || status.value
})

onMounted(() => {
  fetchProgress()
  timer = setInterval(fetchProgress, 2000)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
})

const fetchProgress = async () => {
  const data = await projectStore.getProgress(projectId)
  if (data) {
    progress.value = data.progress
    status.value = data.status
    errorMsg.value = data.errorMsg || ''

    if (status.value === 'COMPLETED' || status.value === 'FAILED') {
      clearInterval(timer)
    }
  }
}

const refreshProgress = () => {
  fetchProgress()
  ElMessage.success('已刷新')
}

const goToFiles = () => {
  router.push(`/preview/${projectId}/files`)
}

const retry = async () => {
  await projectStore.startGeneration(projectId)
  ElMessage.success('开始重新生成')
  timer = setInterval(fetchProgress, 2000)
}
</script>

<style scoped>
.generation-progress {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.progress-info {
  padding: 20px;
}

.status-text {
  margin: 20px 0;
  text-align: center;
}

.error-message {
  margin: 20px 0;
}

.steps {
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 40px 0;
}

.step {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.step-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: #e4e7ed;
  color: #909399;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 500;
  margin-bottom: 8px;
}

.step.active .step-icon {
  background-color: #409eff;
  color: #fff;
}

.step.completed .step-icon {
  background-color: #67c23a;
  color: #fff;
}

.step-text {
  font-size: 14px;
  color: #606266;
}

.step.active .step-text {
  color: #409eff;
  font-weight: 500;
}

.step-line {
  flex: 1;
  height: 2px;
  background-color: #e4e7ed;
  margin: 0 10px;
  max-width: 60px;
}

.step-line.active {
  background-color: #67c23a;
}

.actions {
  text-align: center;
  margin-top: 30px;
}
</style>
