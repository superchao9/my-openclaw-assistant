import { defineStore } from 'pinia'
import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1'
})

export const useProjectStore = defineStore('project', {
  state: () => ({
    projects: [],
    currentProject: null,
    loading: false
  }),

  actions: {
    async fetchProjects() {
      this.loading = true
      try {
        const res = await api.get('/projects')
        if (res.data.code === 200) {
          this.projects = res.data.data || []
        }
      } catch (e) {
        console.error('Failed to fetch projects', e)
      } finally {
        this.loading = false
      }
    },

    async fetchProject(id) {
      this.loading = true
      try {
        const res = await api.get(`/projects/${id}`)
        if (res.data.code === 200) {
          this.currentProject = res.data.data
        }
      } catch (e) {
        console.error('Failed to fetch project', e)
      } finally {
        this.loading = false
      }
    },

    async createProject(data) {
      const res = await api.post('/projects', data)
      if (res.data.code === 200) {
        this.projects.unshift(res.data.data)
        return res.data.data
      }
      return null
    },

    async updateRequirement(id, requirement) {
      await api.put(`/projects/${id}/requirement`, { requirement })
    },

    async deleteProject(id) {
      await api.delete(`/projects/${id}`)
      this.projects = this.projects.filter(p => p.id !== id)
    },

    async startGeneration(id) {
      const res = await api.post(`/projects/${id}/generate`)
      return res.data.code === 200
    },

    async getProgress(id) {
      const res = await api.get(`/projects/${id}/progress`)
      if (res.data.code === 200) {
        return res.data.data
      }
      return null
    }
  }
})
