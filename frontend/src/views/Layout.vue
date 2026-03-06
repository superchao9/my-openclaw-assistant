<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="sidebar">
      <div class="logo">
        <h3>🦞 My OpenClaw</h3>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        class="sidebar-menu"
      >
        <el-menu-item index="/chat">
          <el-icon><ChatDotRound /></el-icon>
          <span>OpenClaw 对话</span>
        </el-menu-item>
        <el-menu-item index="/explorer">
          <el-icon><Document /></el-icon>
          <span>文件预览</span>
        </el-menu-item>
      </el-menu>

      <!-- 作者信息 -->
      <div class="author-info">
        <el-divider />
        <div class="author-designed">Designed by</div>
        <div class="author-content">
          <el-avatar :size="32" :icon="UserFilled" />
          <div class="author-text">
            <div class="author-name">superchao9</div>
            <a href="https://github.com/superchao9" target="_blank" class="author-link">
              <el-icon><Link /></el-icon> GitHub
            </a>
          </div>
        </div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ pageTitle }}</div>
      </el-header>
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { ChatDotRound, Document, UserFilled, Link } from '@element-plus/icons-vue'

const route = useRoute()

const pageTitle = computed(() => {
  if (route.name === 'StandaloneChat') return 'OpenClaw 对话'
  if (route.name === 'FileExplorer') return '文件预览'
  if (route.name === 'CodeViewer') return '代码查看'
  return 'My OpenClaw'
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.sidebar {
  background-color: #304156;
  color: #fff;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #263445;
}

.logo h3 {
  color: #fff;
  font-size: 18px;
  margin: 0;
}

.sidebar-menu {
  border-right: none;
  background-color: #304156;
}

.sidebar-menu .el-menu-item {
  color: #bfcbd9;
}

.sidebar-menu .el-menu-item:hover,
.sidebar-menu .el-menu-item.is-active {
  background-color: #263445;
  color: #409eff;
}

.header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  padding: 0 20px;
}

.header-title {
  font-size: 18px;
  font-weight: 500;
  color: #333;
}

.main-content {
  background-color: #f0f2f5;
  padding: 20px;
}

/* 作者信息样式 */
.author-info {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 8px 12px;
  background-color: #263445;
}

.author-info :deep(.el-divider) {
  margin: 0 0 4px 0;
  background-color: #409eff;
}

.author-designed {
  color: #909399;
  font-size: 9px;
  margin-bottom: 4px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.author-content {
  display: flex;
  align-items: center;
  gap: 8px;
}

.author-text {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.author-name {
  color: #fff;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.2;
}

.author-link {
  color: #bfcbd9;
  font-size: 11px;
  text-decoration: none;
  display: flex;
  align-items: center;
  gap: 2px;
  transition: color 0.3s;
  line-height: 1.2;
}

.author-link:hover {
  color: #409eff;
}

.sidebar {
  position: relative;
  background-color: #304156;
  color: #fff;
}

.sidebar-menu {
  border-right: none;
  background-color: #304156;
  height: calc(100% - 110px);
  overflow-y: auto;
}
</style>
