import axios from 'axios'

const request = axios.create({
  baseURL: '/intelligence/api',
  timeout: 30000
})

request.interceptors.response.use(
  response => response.data,
  error => {
    console.error('API Error:', error)
    return Promise.reject(error)
  }
)

export default {
  extract: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/intelligence/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  batchExtract: (files) => {
    const formData = new FormData()
    files.forEach(file => formData.append('files', file))
    return request.post('/intelligence/extract/batch', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  getRecords: () => request.get('/intelligence/records'),

  search: (keyword) => request.get('/intelligence/search', { params: { keyword } }),

  searchItems: (keyword, type) => request.get('/intelligence/items/search', { params: { keyword, type } }),

  getItemDetail: (id) => request.get(`/intelligence/items/${id}`),

  searchByEntity: (type, value) => request.get('/intelligence/search/entity', { params: { type, value } }),

  getDetail: (id) => request.get(`/intelligence/${id}`),

  deleteRecord: (id) => request.delete(`/intelligence/${id}`),

  getGraph: () => request.get('/intelligence/graph'),

  getGraphById: (id) => request.get(`/intelligence/graph/${id}`),

  fusion: (params) => request.post('/intelligence/fusion', params),

  getFusionResult: (id) => request.get(`/intelligence/fusion/result/${id}`),

  searchEntities: (keyword) => request.get('/intelligence/entity/search', { params: { keyword } }),

  getEntityDetail: (id) => request.get(`/intelligence/entity/${id}`),

  getEntityGraph: (id, depth, type) => request.get(`/intelligence/entity/${id}/graph`, {
    params: { depth, type }
  }),

  reprocessEntities: () => request.post('/intelligence/entity/reprocess'),

  getDashboardStats: () => request.get('/intelligence/dashboard/stats'),

  getDataCounts: () => request.get('/admin/data/counts'),

  getDataRows: (resource, keyword) => request.get(`/admin/data/${resource}`, { params: { keyword } }),

  deleteDataRows: (resource, ids) => request.delete(`/admin/data/${resource}`, { data: { ids } })
}
