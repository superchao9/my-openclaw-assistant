import { defineStore } from 'pinia'
import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1'
})

export const useGenerationStore = defineStore('generation', {
  state: () => ({
    progress: 0,
    status: 'DRAFT',
    errorMsg: '',
    ws: null,
    messages: []
  }),

  actions: {
    async fetchProgress(projectId) {
      try {
        const res = await api.get(`/projects/${projectId}/progress`)
        if (res.data.code === 200) {
          this.progress = res.data.data.progress
          this.status = res.data.data.status
          this.errorMsg = res.data.data.errorMsg
        }
      } catch (e) {
        console.error('Failed to fetch progress', e)
      }
    },

    connectWebSocket() {
      const ws = new WebSocket(`ws://${window.location.host}/ws/chat`)

      ws.onopen = () => {
        console.log('WebSocket connected')
      }

      ws.onmessage = (event) => {
        console.log('Received:', event.data)
        this.messages.push({
          type: 'assistant',
          content: event.data
        })
      }

      ws.onerror = (error) => {
        console.error('WebSocket error', error)
      }

      ws.onclose = () => {
        console.log('WebSocket closed')
      }

      this.ws = ws
    },

    sendMessage(message) {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(message)
        this.messages.push({
          type: 'user',
          content: message
        })
      }
    },

    closeWebSocket() {
      if (this.ws) {
        this.ws.close()
        this.ws = null
      }
    },

    async sendChat(message) {
      try {
        const res = await api.post('/chat', { message })
        if (res.data.code === 200 || res.data.code === 429) {
          return {
            code: res.data.code,
            response: res.data.data.response
          }
        } else {
          throw new Error(res.data.msg || '请求失败')
        }
      } catch (e) {
        console.error('Chat error:', e)
        return {
          code: 500,
          response: '请求失败: ' + (e.message || '未知错误')
        }
      }
    },

    async checkHealth() {
      try {
        const res = await api.get('/health')
        return res.data.code === 200
      } catch (e) {
        return false
      }
    },

    async createProjectFromChat(data) {
      try {
        const res = await api.post('/projects/from-chat', data)
        if (res.data.code === 200) {
          return res.data.data
        } else {
          throw new Error(res.data.msg || '创建失败')
        }
      } catch (e) {
        console.error('Create project error:', e)
        throw e
      }
    },

    // 创建异步生成任务
    async createGenerationTask(message) {
      try {
        const res = await api.post('/generation/tasks', { message })
        if (res.data.code === 200) {
          return res.data.data
        } else {
          throw new Error(res.data.msg || '创建任务失败')
        }
      } catch (e) {
        console.error('Create task error:', e)
        throw e
      }
    },

    // 查询任务状态
    async getTaskStatus(taskId) {
      try {
        const res = await api.get(`/generation/tasks/${taskId}`)
        if (res.data.code === 200) {
          return res.data.data
        } else {
          throw new Error(res.data.msg || '查询失败')
        }
      } catch (e) {
        console.error('Get task status error:', e)
        throw e
      }
    },

    // SSE 流式连接
    connectTaskStream(taskId, onUpdate, onComplete, onError) {
      const eventSource = new EventSource(`/api/v1/generation/tasks/${taskId}/stream`)

      eventSource.addEventListener('update', (event) => {
        const data = JSON.parse(event.data)
        onUpdate(data)
      })

      eventSource.addEventListener('complete', (event) => {
        const data = JSON.parse(event.data)
        onComplete(data)
        eventSource.close()
      })

      eventSource.addEventListener('error', (event) => {
        const data = JSON.parse(event.data)
        onError(data)
        eventSource.close()
      })

      eventSource.onerror = (error) => {
        console.error('SSE error:', error)
        onError({ type: 'error', message: '连接中断' })
        eventSource.close()
      }

      return eventSource
    }
  }
})
