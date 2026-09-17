import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => userInfo.value?.role || 'STUDENT')

  function setToken(newToken) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function setUserInfo(info) {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  async function login(credentials) {
    const res = await authApi.login(credentials)
    setToken(res.data.token)
    setUserInfo(res.data.userInfo)
    return res
  }

  async function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  async function fetchUserInfo() {
    if (!token.value) return null
    try {
      const res = await authApi.getInfo()
      setUserInfo(res.data.userInfo)
      return res.data
    } catch (e) {
      await logout()
      return null
    }
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    role,
    login,
    logout,
    fetchUserInfo,
    setToken,
    setUserInfo
  }
})

