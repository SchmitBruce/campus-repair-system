import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建 Axios 实例
const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器，自动带上 Token
http.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// 响应拦截器，统一处理错误
http.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        localStorage.removeItem('token')
        window.location.href = '/login'
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  error => {
    const msg = error.response && error.response.data && error.response.data.message
      ? error.response.data.message
      : (error.message || '网络错误')
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

// API 方法封装

export const authApi = {
  login: data => http.post('/auth/login', data),
  register: data => http.post('/auth/register', data),
  getInfo: () => http.get('/auth/info')
}

export const orderApi = {
  submit: data => http.post('/orders', data),
  list: params => http.get('/orders', { params }),
  detail: id => http.get(`/orders/${id}`),
  logs: id => http.get(`/orders/${id}/logs`),
  accept: id => http.put(`/orders/${id}/accept`),
  assign: (id, data) => http.put(`/orders/${id}/assign`, data),
  claim: id => http.put(`/orders/${id}/claim`),
  start: id => http.put(`/orders/${id}/start`),
  complete: (id, data) => http.put(`/orders/${id}/complete`, data),
  evaluate: (id, data) => http.put(`/orders/${id}/evaluate`, data),
  cancel: id => http.put(`/orders/${id}/cancel`),
  aiClassify: desc => http.get('/orders/ai/classify', { params: { description: desc } }),
  aiMatch: (categoryId, buildingId) => http.get('/orders/ai/match', { params: { categoryId, buildingId } })
}

export const userApi = {
  page: params => http.get('/users', { params }),
  create: data => http.post('/users', data),
  updateProfile: data => http.put('/users/profile', data),
  updateStatus: (id, status) => http.put(`/users/${id}/status`, null, { params: { status } }),
  remove: id => http.delete(`/users/${id}`)
}

export const buildingApi = {
  list: () => http.get('/buildings'),
  getById: id => http.get(`/buildings/${id}`),
  create: data => http.post('/buildings', data),
  update: (id, data) => http.put(`/buildings/${id}`, data),
  delete: id => http.delete(`/buildings/${id}`)
}

export const statisticsApi = {
  overview: () => http.get('/statistics/overview')
}

export const notificationApi = {
  list: () => http.get('/notifications'),
  unreadCount: () => http.get('/notifications/unread-count'),
  markRead: id => http.put(`/notifications/${id}/read`),
  readAll: () => http.put('/notifications/read-all')
}

/**
 * 文件上传使用原生 axios（不设置 JSON Content-Type），
 * 这样浏览器会自动生成带 boundary 的 multipart/form-data 头。
 */
export const uploadApi = {
  image: async formData => {
    const token = localStorage.getItem('token')
    const res = await axios.post('/api/upload/image', formData, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      timeout: 30000
    })
    if (!res.data || res.data.code !== 200) {
      const msg = (res.data && res.data.message) || '上传失败'
      ElMessage.error(msg)
      throw new Error(msg)
    }
    return res.data
  }
}

export default http
