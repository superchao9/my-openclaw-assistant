import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/',
    redirect: '/chat'
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    children: [
      {
        path: '/chat',
        name: 'StandaloneChat',
        component: () => import('@/views/StandaloneChatView.vue'),
        meta: { title: 'OpenClaw 对话' }
      },
      {
        path: '/explorer',
        name: 'FileExplorer',
        component: () => import('@/views/explorer/FileExplorer.vue'),
        meta: { title: '文件预览' }
      },
      {
        path: '/explorer/code',
        name: 'CodeViewer',
        component: () => import('@/views/explorer/CodeViewer.vue'),
        meta: { title: '代码查看' }
      }
    ]
  },
  // 404 页面
  {
    path: '/:pathMatch(.*)*',
    redirect: '/chat'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.onError((error) => {
  console.error('Router error:', error)
  ElMessage.error('页面加载失败，请刷新重试')
})

export default router
