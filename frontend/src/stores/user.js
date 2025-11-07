import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '@/utils/api'

export const useUserStore = defineStore('user', () => {
  const userId = ref(null)
  const nickname = ref('')
  const role = ref(0)
  const isLoggedIn = ref(false)
  const showLoginModal = ref(false)
  const redirectPath = ref(null)
  const autoShowLogin = ref(false) // 是否自动显示登录窗口

  function login(userData) {
    userId.value = userData.userId
    nickname.value = userData.nickname
    // 确保role是数字类型
    role.value = Number(userData.role) || 0
    isLoggedIn.value = true
    // 登录成功后关闭登录模态框
    showLoginModal.value = false
  }

  function logout() {
    userId.value = null
    nickname.value = ''
    role.value = 0
    isLoggedIn.value = false
  }

  function openLoginModal(redirect = null) {
    redirectPath.value = redirect
    showLoginModal.value = true
  }

  function closeLoginModal() {
    showLoginModal.value = false
    redirectPath.value = null
  }

  async function checkSession() {
    try {
      const res = await api.get('/auth/me')
      if (res.data.code === 0 && res.data.data && res.data.data.userId) {
        isLoggedIn.value = true
        userId.value = res.data.data.userId
        // 确保role是数字类型
        role.value = Number(res.data.data.role) || 0
        // 如果有nickname，也更新
        if (res.data.data.nickname) {
          nickname.value = res.data.data.nickname
        }
        return true
      } else {
        isLoggedIn.value = false
        userId.value = null
        role.value = 0
        nickname.value = ''
        // 如果未登录且设置了自动显示登录窗口，则显示登录模态框
        if (autoShowLogin.value && !showLoginModal.value) {
          showLoginModal.value = true
        }
        return false
      }
    } catch (e) {
      isLoggedIn.value = false
      userId.value = null
      role.value = 0
      nickname.value = ''
      // 如果未登录且设置了自动显示登录窗口，则显示登录模态框
      if (autoShowLogin.value && !showLoginModal.value) {
        showLoginModal.value = true
      }
      return false
    }
  }

  return { 
    userId, 
    nickname, 
    role, 
    isLoggedIn, 
    showLoginModal,
    redirectPath,
    autoShowLogin,
    login, 
    logout, 
    checkSession,
    openLoginModal,
    closeLoginModal
  }
})

