<template>
  <div class="shop-page">
    <Header />
    <FloatingActions />
    <div class="container" v-loading="loading">
      <el-empty v-if="!loading && !shopInfo" description="店铺不存在或加载失败" />
      <div v-else-if="shopInfo">
        <!-- 卖家基本信息 -->
        <div class="shop-header">
          <el-avatar :src="getAvatarUrl(shopInfo.user.avatarUrl)" :size="100" class="shop-avatar" />
          <div class="shop-info">
            <h1 class="shop-name">{{ shopInfo.user.nickname || '用户' + shopInfo.user.userId }}</h1>
            <div class="shop-meta">
              <el-tag :type="getCreditTagType(shopInfo.user.creditLevel)" size="large" class="credit-tag">
                {{ shopInfo.user.creditLevel || '一般' }}
              </el-tag>
              <span class="follower-count" v-if="shopInfo.user.followerCount !== undefined">
                <el-icon><User /></el-icon>
                {{ shopInfo.user.followerCount }} 粉丝
              </span>
            </div>
            <div class="shop-details">
              <span v-if="shopInfo.user.address" class="shop-detail-item">
                <el-icon><Location /></el-icon>
                {{ shopInfo.user.address }}
              </span>
              <span v-if="shopInfo.user.createTime" class="shop-detail-item">
                <el-icon><Clock /></el-icon>
                注册{{ formatTimeAgo(shopInfo.user.createTime) }}
              </span>
            </div>
            <el-button 
              :type="isFollowing ? 'info' : 'primary'" 
              size="large" 
              @click="toggleFollow"
              :loading="following"
              :disabled="Number(userStore.userId) === Number(shopInfo.user.userId)"
              class="follow-button"
            >
              <el-icon><Plus v-if="!isFollowing" /><Check v-else /></el-icon>
              {{ Number(userStore.userId) === Number(shopInfo.user.userId) ? '自己' : (isFollowing ? '已关注' : '关注') }}
            </el-button>
          </div>
        </div>

        <el-divider />

        <!-- 商品列表 -->
        <div class="goods-section">
          <h2>商品列表 ({{ shopInfo.goodsCount || 0 }})</h2>
          <el-row :gutter="20" v-if="goodsList.length > 0">
            <el-col :span="6" v-for="item in goodsList" :key="item.goodsId" class="goods-item">
              <el-card shadow="hover" @click="goToDetail(item.goodsId)">
                <div class="goods-image-wrapper">
                  <img 
                    v-if="item.coverImage"
                    :src="getImageUrl(item.coverImage)"
                    class="goods-image"
                    :alt="item.title || '商品图片'"
                    @error="handleImageError"
                  />
                  <div v-else class="goods-image-placeholder">
                    <el-icon :size="40"><Picture /></el-icon>
                    <span>暂无图片</span>
                  </div>
                </div>
                <div class="goods-info">
                  <div class="goods-title">{{ item.title }}</div>
                  <div class="goods-price">¥{{ item.price }}</div>
                  <div class="goods-stats">
                    <span class="goods-stat-item">
                      <el-icon><View /></el-icon>
                      {{ item.viewCount || 0 }}
                    </span>
                    <span class="goods-stat-item">
                      <el-icon><Star /></el-icon>
                      {{ item.collectCount || 0 }}
                    </span>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <el-empty v-else description="暂无商品" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { User, Location, Clock, Plus, Check, Picture, View, Star } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatarUrl'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const shopInfo = ref(null)
const goodsList = ref([])
const isFollowing = ref(false)
const following = ref(false)
const userStore = useUserStore()

function getAvatarUrl(url) {
  return resolveAvatarUrl(url)
}

function getImageUrl(url) {
  if (!url) return '/placeholder.png'
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  if (url.startsWith('/')) {
    return url
  }
  return '/uploads/' + url
}

function getCreditTagType(level) {
  if (level === '极好') return 'success'
  if (level === '好') return 'warning'
  return 'info'
}

function formatTimeAgo(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days < 1) return '不到1天'
  if (days < 30) return days + '天'
  const months = Math.floor(days / 30)
  if (months < 12) return months + '个月'
  const years = Math.floor(months / 12)
  return years + '年'
}

function handleImageError(event) {
  event.target.style.display = 'none'
  const placeholder = event.target.parentElement.querySelector('.goods-image-placeholder')
  if (placeholder) {
    placeholder.style.display = 'flex'
  }
}

function goToDetail(goodsId) {
  router.push(`/goods/${goodsId}`)
}

async function loadShop() {
  loading.value = true
  await userStore.checkSession()
  const userId = route.params.userId
  console.log('加载店铺信息，用户ID:', userId)
  
  try {
    const res = await api.get(`/shop/${userId}`)
    console.log('店铺信息响应:', res.data)
    
    if (res.data.code === 0 && res.data.data) {
      shopInfo.value = res.data.data
      goodsList.value = res.data.data.goods || []
      isFollowing.value = res.data.data.user.isFollowing || false
      
      console.log('店铺信息:', shopInfo.value)
      console.log('商品列表:', goodsList.value)
    } else {
      ElMessage.error(res.data.message || '店铺不存在')
      shopInfo.value = null
    }
  } catch (e) {
    console.error('加载店铺失败:', e)
    if (e.response) {
      if (e.response.status === 404) {
        ElMessage.error('店铺不存在')
      } else {
        ElMessage.error(e.response.data?.message || '加载店铺失败')
      }
    } else {
      ElMessage.error('网络错误')
    }
    shopInfo.value = null
  } finally {
    loading.value = false
  }
}

async function toggleFollow() {
  if (!shopInfo.value) return
  if (userStore.isLoggedIn && Number(userStore.userId) === Number(shopInfo.value.user.userId)) {
    ElMessage.warning('不能关注自己')
    return
  }
  
  following.value = true
  const userId = shopInfo.value.user.userId
  
  try {
    if (isFollowing.value) {
      // 取消关注
      const res = await api.delete(`/follow/user/${userId}`)
      if (res.data.code === 0 && res.data.data === true) {
        isFollowing.value = false
        shopInfo.value.user.followerCount = Math.max(0, (shopInfo.value.user.followerCount || 0) - 1)
        ElMessage.success('已取消关注')
      } else {
        ElMessage.error(res.data.message || '取消关注失败')
      }
    } else {
      // 关注
      const res = await api.post(`/follow/user/${userId}`)
      if (res.data.code === 0 && res.data.data === true) {
        isFollowing.value = true
        shopInfo.value.user.followerCount = (shopInfo.value.user.followerCount || 0) + 1
        ElMessage.success('关注成功')
      } else {
        ElMessage.error(res.data.message || '关注失败')
      }
    }
  } catch (e) {
    console.error('关注操作失败:', e)
    if (e.response) {
      if (e.response.status === 401) {
        ElMessage.warning('请先登录')
      } else {
        ElMessage.error(e.response.data?.message || '操作失败')
      }
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    following.value = false
  }
}

onMounted(() => {
  loadShop()
})
</script>

<style scoped>
.shop-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 1200px;
  margin: 20px auto;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}

.shop-header {
  display: flex;
  gap: 30px;
  padding: 30px 0;
}

.shop-avatar {
  border: 3px solid #ffd600;
}

.shop-info {
  flex: 1;
}

.shop-name {
  font-size: 28px;
  font-weight: bold;
  color: #333;
  margin: 0 0 15px 0;
}

.shop-meta {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.credit-tag {
  font-weight: bold;
  font-size: 14px;
}

.follower-count {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #666;
  font-size: 16px;
}

.shop-details {
  display: flex;
  gap: 20px;
  margin-bottom: 20px;
  color: #666;
}

.shop-detail-item {
  display: flex;
  align-items: center;
  gap: 5px;
}

.follow-button {
  margin-top: 10px;
}

.goods-section {
  margin-top: 30px;
}

.goods-section h2 {
  font-size: 20px;
  margin-bottom: 20px;
  color: #333;
}

.goods-item {
  margin-bottom: 20px;
}

.goods-item :deep(.el-card) {
  border-radius: 8px;
  transition: all 0.3s;
  cursor: pointer;
}

.goods-item :deep(.el-card:hover) {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.goods-image-wrapper {
  width: 100%;
  height: 200px;
  position: relative;
  overflow: hidden;
  border-radius: 4px;
  background: #f5f5f5;
}

.goods-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.goods-image-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
  background: #f5f5f5;
}

.goods-info {
  padding: 10px 0;
}

.goods-title {
  font-size: 14px;
  color: #333;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.4;
  min-height: 20px;
}

.goods-price {
  font-size: 18px;
  color: #ff5722;
  font-weight: bold;
  margin-bottom: 6px;
}

.goods-stats {
  display: flex;
  gap: 15px;
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.goods-stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}
</style>
















