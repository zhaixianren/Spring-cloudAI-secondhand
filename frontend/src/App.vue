<template>
  <el-config-provider :locale="zhCn">
    <router-view />
    <!-- 全局登录模态框 -->
    <LoginModal 
      v-model="userStore.showLoginModal"
      @close="userStore.closeLoginModal"
    />
  </el-config-provider>
</template>

<script setup>
import { onMounted } from 'vue'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import { useUserStore } from '@/stores/user'
import LoginModal from '@/components/LoginModal.vue'

const userStore = useUserStore()

onMounted(async () => {
  // 检查登录状态
  await userStore.checkSession()
  // 如果未登录，设置自动显示登录窗口（但用户可以关闭）
  if (!userStore.isLoggedIn) {
    userStore.autoShowLogin = true
    // 延迟显示，给用户一点时间看到页面内容
    setTimeout(() => {
      if (!userStore.isLoggedIn && !userStore.showLoginModal) {
        userStore.showLoginModal = true
      }
    }, 1500)
  }
})
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

/* 移动端全局样式 */
@media (max-width: 768px) {
  html {
    font-size: 14px;
  }
  
  body {
    font-size: 14px;
  }
  
  /* 防止移动端横向滚动 */
  body, html {
    overflow-x: hidden;
    width: 100%;
  }
  
  /* 移动端触摸优化 */
  * {
    -webkit-tap-highlight-color: transparent;
  }
}
</style>

