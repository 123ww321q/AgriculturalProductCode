import axios from 'axios'
import { ElMessage } from 'element-plus'

const api = axios.create({
  baseURL: '/api/v1',
  timeout: 30000
})

api.interceptors.response.use(
  response => response,
  error => {
    const message = error.response?.data || '请求失败，请检查网络连接'
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
  getUsers: () => api.get('/auth/users'),
  toggleUser: (id) => api.post(`/auth/users/${id}/toggle`),
  resetPwd: (id) => api.post(`/auth/users/${id}/reset-pwd`)
}

export const traceApi = {
  getProducts: () => api.get('/trace/list'),
  createProduct: (data) => api.post('/trace/create', data),
  updateProduct: (id, data) => api.put(`/trace/${id}`, data),
  getTraceability: (id) => api.get(`/trace/${id}`),
  updateStatus: (id, data) => api.post(`/trace/${id}/update`, data),
  downloadReport: (id) => `/api/v1/trace/${id}/report`,
  
  addQuality: (productId, data) => api.post(`/trace/${productId}/quality`, data),
  getQualityList: (status) => api.get(`/trace/quality/list`, { params: { status } }),
  auditQuality: (id, auditor, action) => api.post(`/trace/quality/${id}/audit`, null, { params: { auditor, action } }),
  downloadQualityTemplate: () => '/api/v1/trace/quality/template',
  importQualityExcel: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/trace/quality/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  uploadAttachment: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/trace/quality/upload-attachment', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  
  getWarnings: () => api.get('/trace/warnings'),
  getWarningDashboard: () => api.get('/trace/warnings/dashboard'),
  handleWarning: (id) => api.post(`/trace/warnings/${id}/handle`),
  processWarning: (id, data) => api.post(`/trace/warnings/${id}/process`, data),
  
  submitFeedback: (productId, data) => api.post(`/trace/${productId}/feedback`, data)
}

export default api
