<template>
  <div class="preview-view">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>预览</span>
          <div class="actions">
            <el-button @click="refresh">刷新</el-button>
            <el-button type="primary" @click="openNewWindow">新窗口打开</el-button>
          </div>
        </div>
      </template>

      <div class="preview-container">
        <el-empty v-if="!previewUrl" description="暂无预览内容">
          <el-button type="primary" @click="goToFiles">去生成代码</el-button>
        </el-empty>
        <iframe v-else :src="previewUrl" class="preview-iframe" frameborder="0" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const projectId = route.params.id
const previewUrl = ref('')

const refresh = () => {
  const current = previewUrl.value
  previewUrl.value = ''
  setTimeout(() => {
    previewUrl.value = current
  }, 100)
}

const openNewWindow = () => {
  if (previewUrl.value) {
    window.open(previewUrl.value, '_blank')
  }
}

const goToFiles = () => {
  router.push(`/preview/${projectId}/files`)
}
</script>

<style scoped>
.preview-view {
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
  display: flex;
  gap: 10px;
}

.preview-container {
  min-height: 600px;
}

.preview-iframe {
  width: 100%;
  height: 600px;
  background-color: #fff;
}
</style>
