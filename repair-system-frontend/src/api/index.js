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

// 请求拦截器 — 自动带上 Token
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

// 响应拦截器 — 统一处理错误
http.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        localStorage.removeItem('token')
        window.location.href = '/#/login'
      }
      return Promise.reject(new Error(res.message))
    }
    return res
  },
  error => {
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

// ============ API 方法封装 ============

export const authApi = {
  login: data => http.post('/auth/login', data),
  register: data => http.post('/auth/register', data),
  getInfo: () => http.get('/auth/info')
}

export const orderApi = {
  submit: data => http.post('/orders', data),
  list: params => http.get('/orders', { params }),
  detail: id => http.get(`/orders/${id}`),
  accept: id => http.put(`/orders/${id}/accept`),
  assign: (id, data) => http.put(`/orders/${id}/assign`, data),
  start: id => http.put(`/orders/${id}/start`),
  complete: (id, data) => http.put(`/orders/${id}/complete`, data),
  evaluate: (id, data) => http.put(`/orders/${id}/evaluate`, data),
  cancel: id => http.put(`/orders/${id}/cancel`),
  aiClassify: desc => http.get('/orders/ai/classify', { params: { description: desc } }),
  aiMatch: (categoryId, buildingId) => http.get('/orders/ai/match', { params: { categoryId, buildingId } })
}

export const userApi = {
  page: params => http.get('/users', { params }),
  updateProfile: data => http.put('/users/profile', data)
}

export const buildingApi = {
  list: () => http.get('/buildings'),
  getById: id => http.get(`/buildings/${id}`),
  create: data => http.post('/buildings', data),
  update: (id, data) => http.put(`/buildings/${id}`, data),
  delete: id => http.delete(`/buildings/${id}`)
}

export default http
