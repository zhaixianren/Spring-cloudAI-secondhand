<template>
  <el-header class="header">
    <div class="header-content">
      <div class="logo" @click="$router.push('/')">闲人二手</div>
      <div class="search-container">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索商品..."
          class="search-input"
          @keyup.enter="handleSearch"
        >
          <template #suffix>
            <el-icon class="search-icon" @click="handleSearch"><Search /></el-icon>
          </template>
        </el-input>
      </div>
      <div class="nav">
        <el-button 
          text 
          v-if="currentSellerId && route.name === 'GoodsDetail' && currentSellerId.value"
          @click="goToShop(currentSellerId.value)"
          class="shop-nav-button"
        >
          <el-icon><Shop /></el-icon>
          闲人商铺
        </el-button>
        <el-button text v-if="!userStore.isLoggedIn" @click="userStore.openLoginModal()">
          <el-icon><UserFilled /></el-icon>
          登录
        </el-button>
        <el-dropdown v-else>
          <span class="user-info">
            <el-icon><User /></el-icon>
            {{ userStore.nickname || '用户' }}
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="$router.push('/order')">我的订单</el-dropdown-item>
              <el-dropdown-item @click="$router.push('/profile')">个人中心</el-dropdown-item>
              <el-dropdown-item v-if="userStore.role === 1" @click="$router.push('/admin')">管理后台</el-dropdown-item>
              <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </el-header>
</template>

<script setup>
import { ref, onMounted, inject } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { User, UserFilled, Search, Shop } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const searchKeyword = ref('')
const currentSellerId = inject('currentSellerId', ref(null))

onMounted(async () => {
  // 页面加载时检查登录状态
  await userStore.checkSession()
})

async function handleLogout() {
  try {
    await api.post('/auth/logout')
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  } catch (e) {
    console.error('登出失败:', e)
    // 即使登出请求失败，也清除本地状态
    userStore.logout()
    router.push('/')
  }
}

function handleSearch() {
  if (searchKeyword.value.trim()) {
    router.push({ name: 'Search', query: { keyword: searchKeyword.value } })
  }
}

function goToShop(userId) {
  if (userId) {
    router.push(`/shop/${userId}`)
  }
}
</script>

<style scoped>
.header {
  background: #ffd600;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  height: 80px;
  line-height: 80px;
}

/* 移动端Header高度调整 */
@media (max-width: 768px) {
  .header {
    height: 60px;
    line-height: 60px;
  }
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 40px;
  gap: 30px;
}

/* 移动端Header内容调整 */
@media (max-width: 768px) {
  .header-content {
    padding: 0 10px;
    gap: 8px;
  }
  
  /* 确保Logo在移动端不会占用太多空间 */
  .logo {
    flex-shrink: 1;
    min-width: 0;
  }
  
  /* 搜索框在移动端可以适当缩小 */
  .search-container {
    flex: 1;
    min-width: 0;
    max-width: none;
    margin: 0 5px;
  }
}

.logo {
  font-size: 32px;
  font-weight: 600;
  color: #000;
  cursor: pointer;
  letter-spacing: 2px;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  white-space: nowrap;
}

/* 移动端Logo字体调整 */
@media (max-width: 768px) {
  .logo {
    font-size: 20px;
    letter-spacing: 1px;
  }
}

.search-container {
  flex: 1;
  max-width: 600px;
  margin: 0 auto;
}

/* 移动端搜索框调整 */
@media (max-width: 768px) {
  .search-container {
    flex: 1;
    max-width: none;
    margin: 0 5px;
  }
}

.search-input {
  width: 100%;
}

.search-input :deep(.el-input__wrapper) {
  border-radius: 25px;
  border: 2px solid #000;
  background: #fff;
  padding-left: 20px;
  padding-right: 15px;
}

.search-input :deep(.el-input__inner) {
  padding-right: 40px;
}

.search-input :deep(.el-input__suffix) {
  right: 15px;
}

/* 移动端搜索框样式调整 */
@media (max-width: 768px) {
  .search-input :deep(.el-input__wrapper) {
    border-radius: 20px;
    border: 1px solid #000;
    padding-left: 12px;
    padding-right: 10px;
  }
  
  .search-input :deep(.el-input__inner) {
    font-size: 14px;
    padding-right: 30px;
  }
  
  .search-input :deep(.el-input__suffix) {
    right: 10px;
  }
}

.search-icon {
  cursor: pointer;
  font-size: 20px;
  color: #000;
  transition: transform 0.2s;
}

/* 移动端搜索图标调整 */
@media (max-width: 768px) {
  .search-icon {
    font-size: 16px;
  }
}

.search-icon:hover {
  transform: scale(1.1);
}

.nav {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 移动端导航调整 */
@media (max-width: 768px) {
  .nav {
    gap: 5px;
  }
}

.nav :deep(.el-button) {
  color: #000;
  display: flex;
  align-items: center;
  gap: 5px;
}

.nav :deep(.el-button:hover) {
  background: rgba(255, 255, 255, 0.2);
}

.nav :deep(.el-button .el-icon) {
  font-size: 18px;
}

/* 移动端导航按钮调整 */
@media (max-width: 768px) {
  /* 商铺按钮：隐藏文字，只显示图标 */
  .nav :deep(.shop-nav-button span) {
    display: none;
  }
  
  /* 登录按钮：保留文字和图标，优化显示 */
  .nav :deep(.el-button:not(.shop-nav-button)) {
    padding: 6px 10px;
    font-size: 13px;
    min-width: auto;
    white-space: nowrap;
    display: flex;
    align-items: center;
    gap: 4px;
  }
  
  .nav :deep(.el-button:not(.shop-nav-button) .el-icon) {
    font-size: 18px;
    flex-shrink: 0;
  }
  
  .nav :deep(.el-button:not(.shop-nav-button) span) {
    display: inline;
    font-weight: 500;
  }
  
  /* 已登录用户信息：隐藏文字，只显示图标 */
  .user-info span {
    display: none;
  }
  
  .user-info .el-icon {
    font-size: 22px;
  }
  
  /* 确保导航区域不被压缩 */
  .nav {
    flex-shrink: 0;
    min-width: fit-content;
  }
  
  /* 登录按钮在移动端更明显 */
  .nav :deep(.el-button:not(.shop-nav-button)) {
    background: rgba(255, 255, 255, 0.3);
    border-radius: 20px;
    font-weight: 600;
  }
  
  .nav :deep(.el-button:not(.shop-nav-button):hover) {
    background: rgba(255, 255, 255, 0.5);
  }
}

.user-info {
  color: #000;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 5px;
}

.shop-nav-button {
  margin-right: 10px;
}
</style>

