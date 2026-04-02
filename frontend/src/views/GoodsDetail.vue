<template>
  <div class="goods-detail">
    <Header />
    <FloatingActions />
    <div class="container" v-loading="loading">
      <el-empty v-if="!loading && !goods" description="商品不存在或加载失败" />
      <div v-else-if="goods">
        <!-- 卖家信息卡片 -->
        <div v-if="seller" class="seller-card" @click="goToShop(seller.userId)">
          <div class="seller-header">
            <el-avatar 
              :src="getAvatarUrl(seller.avatarUrl)" 
              :size="60" 
              class="seller-avatar"
              @click.stop="goToShop(seller.userId)"
            />
            <div class="seller-info">
              <div class="seller-name-row">
                <span class="seller-name" @click.stop="goToShop(seller.userId)">{{ seller.nickname || '用户' + seller.userId }}</span>
                <el-tag :type="getCreditTagType(seller.creditLevel)" size="small" class="credit-tag">
                  {{ seller.creditLevel || '一般' }}
                </el-tag>
              </div>
              <div class="seller-details">
                <span v-if="seller.address" class="seller-detail-item">
                  <el-icon><Location /></el-icon>
                  {{ seller.address }}
                </span>
                <span v-if="seller.createTime" class="seller-detail-item">
                  <el-icon><Clock /></el-icon>
                  注册{{ formatTimeAgo(seller.createTime) }}
                </span>
                <span v-if="seller.updateTime" class="seller-detail-item">
                  <el-icon><View /></el-icon>
                  {{ formatLastVisit(seller.updateTime) }}
                </span>
              </div>
            </div>
          </div>
          <el-button 
            text 
            class="shop-button" 
            @click.stop="goToShop(seller.userId)"
          >
            <el-icon><Shop /></el-icon>
            闲人商铺
          </el-button>
        </div>
        
      <el-row :gutter="20">
        <el-col :span="12">
          <el-image
            :src="getImageUrl(currentImage || (images[0]?.imageUrl || '/placeholder.png'))"
            fit="contain"
            style="width: 100%; height: 500px"
            :preview-src-list="images.map(img => getImageUrl(img.imageUrl || img.image_url || img.url))"
          />
          <div class="image-thumbs" v-if="images.length > 1">
            <el-image
              v-for="(img, idx) in images"
              :key="idx"
              :src="getImageUrl(img.imageUrl || img.image_url || img.url)"
              fit="cover"
              class="thumb"
              @click="currentImage = img.imageUrl || img.image_url || img.url"
            />
          </div>
        </el-col>
        <el-col :span="12">
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;">
            <h1 style="margin: 0; flex: 1;">{{ goods.title }}</h1>
            <div class="stats-info">
              {{ goods.collectCount || 0 }}收藏量 | {{ goods.viewCount || 0 }}浏览
            </div>
          </div>
          <div class="price">¥{{ goods.price }}</div>
          <div v-if="goods.originalPrice && goods.originalPrice > 0" class="original-price">
            原价：¥{{ goods.originalPrice }}
          </div>
          <el-divider />
          <div class="info">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="发布时间">
                {{ formatDate(goods.createTime) }}
              </el-descriptions-item>
            </el-descriptions>
            <div style="margin-top: 20px;">
              <p><strong>商品描述：</strong></p>
              <p style="white-space: pre-wrap; line-height: 1.6;">{{ goods.description }}</p>
            </div>
            <div class="action-buttons-inline">
              <div class="combined-buttons">
                <button class="chat-button" @click="handleContact">
                  <el-icon><ChatLineRound /></el-icon>
                  <span>聊一聊</span>
                </button>
                <button class="buy-button" @click="handleBuy">
                  <span>立即购买</span>
                </button>
              </div>
              <button 
                class="collect-button"
                :class="{ 'is-collected': isCollected }"
                @click="toggleCollect"
                :disabled="collecting || isOwnGoods"
              >
                <el-icon class="collect-icon"><Star /></el-icon>
                <span>{{ isOwnGoods ? '我的商品' : (isCollected ? '已收藏' : '收藏') }}</span>
              </button>
            </div>
          </div>
        </el-col>
      </el-row>
      </div>
    </div>

    <!-- 联系卖家对话框 -->
    <el-dialog v-model="contactDialogVisible" title="联系卖家" width="400px">
      <div v-if="seller" style="text-align: center;">
        <el-avatar :src="getAvatarUrl(seller.avatarUrl)" :size="80" style="margin-bottom: 20px;" />
        <h3 style="margin: 10px 0;">{{ seller.nickname || '用户' + seller.userId }}</h3>
        <div v-if="seller.phone" style="margin: 20px 0;">
          <p style="color: #666; margin-bottom: 10px;">手机号码：</p>
          <p style="font-size: 20px; font-weight: bold; color: #409eff;">{{ seller.phone }}</p>
        </div>
        <div style="display: flex; gap: 10px; margin-top: 30px; justify-content: center;">
          <el-button type="primary" @click="callPhone" v-if="seller.phone">
            <el-icon style="margin-right: 5px;"><Phone /></el-icon>
            拨打电话
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, provide } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Phone, Star, Location, Clock, View, Shop, ChatLineRound } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatarUrl'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const goods = ref(null)
const images = ref([])
const seller = ref(null)
const currentSellerId = ref(null)

// 提供给Header组件使用
provide('currentSellerId', currentSellerId)
const currentImage = ref('')
const contactDialogVisible = ref(false)
const isCollected = ref(false)
const collecting = ref(false)
const isOwnGoods = ref(false)

async function syncCollectedState(goodsId) {
  if (!goodsId) return
  try {
    const checkRes = await api.get(`/collect/goods/${goodsId}/check`)
    if (checkRes?.data?.code === 0) {
      isCollected.value = Boolean(checkRes.data.data)
    }
  } catch (e) {
    // 非阻塞校准：保持页面可用，状态沿用已有值
    console.warn('校准收藏状态失败:', e)
  }
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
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

function getAvatarUrl(url) {
  return resolveAvatarUrl(url)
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

function formatLastVisit(dateStr) {
  if (!dateStr) return '从未浏览'
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  const minutes = Math.floor(diff / (1000 * 60))
  if (minutes < 1) return '刚刚浏览'
  if (minutes < 60) return minutes + '分钟前浏览'
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return hours + '小时前浏览'
  const days = Math.floor(hours / 24)
  if (days < 7) return days + '天前浏览'
  const weeks = Math.floor(days / 7)
  if (weeks < 4) return weeks + '周前浏览'
  const months = Math.floor(days / 30)
  return months + '个月前浏览'
}

async function goToShop(userId) {
  // 确保登录状态是最新的
  await userStore.checkSession()
  
  // 检查用户是否登录
  if (!userStore.isLoggedIn) {
    // 显示登录模态框，登录后跳转到店铺
    userStore.openLoginModal(`/shop/${userId}`)
    return
  }
  
  // 已登录，跳转到店铺页面
  router.push(`/shop/${userId}`)
}

async function loadDetail() {
  loading.value = true
  const goodsId = route.params.id
  console.log('========== 加载商品详情 ==========')
  console.log('商品ID:', goodsId)
  console.log('路由参数:', route.params)
  
  try {
    const res = await api.get(`/goods/${goodsId}`)
    console.log('========== 收到响应 ==========')
    console.log('完整响应:', JSON.stringify(res.data, null, 2))
    console.log('响应码:', res.data.code)
    console.log('响应消息:', res.data.message)
    
      if (res.data.code === 0 && res.data.data) {
      goods.value = res.data.data.goods
      images.value = res.data.data.images || []
      seller.value = res.data.data.seller || null
      currentSellerId.value = seller.value ? seller.value.userId : null
      isCollected.value = Boolean(res.data.data.isCollected)
      isOwnGoods.value = Boolean(
        seller.value &&
        userStore.isLoggedIn &&
        Number(seller.value.userId) === Number(userStore.userId)
      )
      
      console.log('商品数据:', goods.value)
      console.log('图片数量:', images.value.length)
      console.log('卖家信息:', seller.value)
      
      if (!goods.value) {
        console.error('商品数据为空')
        ElMessage.error('商品数据不存在')
        return
      }
      
      if (images.value.length > 0) {
        // 确保图片URL正确
        const firstImage = images.value[0]
        let imageUrl = firstImage.imageUrl || firstImage.image_url || firstImage.url
        if (imageUrl && !imageUrl.startsWith('http') && !imageUrl.startsWith('/')) {
          imageUrl = '/uploads/' + imageUrl
        }
        currentImage.value = imageUrl
        console.log('第一张图片URL:', currentImage.value)
      } else {
        console.log('该商品没有图片')
      }
      // 以 collect 服务结果为准，避免详情接口状态偶发不一致
      await syncCollectedState(goods.value.goodsId)
      console.log('========== 加载成功 ==========')
    } else {
      console.error('获取商品详情失败:', res.data.message)
      ElMessage.error(res.data.message || '商品不存在')
      goods.value = null
    }
  } catch (e) {
    console.error('========== 请求错误 ==========')
    console.error('错误对象:', e)
    console.error('错误消息:', e.message)
    if (e.response) {
      console.error('响应状态:', e.response.status)
      console.error('响应数据:', e.response.data)
      if (e.response.status === 404) {
        ElMessage.error('商品不存在')
      } else {
        ElMessage.error(e.response.data?.message || '加载商品详情失败')
      }
    } else {
      ElMessage.error('网络错误，请检查后端服务是否启动')
    }
    goods.value = null
  } finally {
    loading.value = false
    console.log('========== 加载完成 ==========')
  }
}

async function handleContact() {
  if (!seller.value) {
    ElMessage.warning('卖家信息不可用')
    return
  }
  // 检查登录状态
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    // 显示登录模态框，登录后跳转到聊天页面
    const chatPath = `/chat/${seller.value.userId}?goodsId=${goods.value.goodsId}`
    userStore.openLoginModal(chatPath)
    return
  }
  // 跳转到聊天页面，并传递卖家ID和商品ID
  router.push({
    name: 'ChatWithUser',
    params: { userId: seller.value.userId },
    query: { goodsId: goods.value.goodsId }
  })
}

async function handleBuy() {
  if (!seller.value || !goods.value) {
    ElMessage.warning('商品信息不可用')
    return
  }
  
  // 检查登录状态
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal(`/order/create?goodsId=${goods.value.goodsId}`)
    return
  }
  
  // 检查商品状态
  if (goods.value.status !== 1) {
    ElMessage.warning('商品不在售状态，无法购买')
    return
  }
  
  // 检查是否是自己的商品
  if (seller.value.userId === userStore.userId) {
    ElMessage.warning('不能购买自己的商品')
    return
  }
  
  // 获取商品第一张图片
  let goodsImage = ''
  if (images.value && images.value.length > 0) {
    goodsImage = images.value[0].imageUrl || ''
  }
  
  // 跳转到创建订单页面
  router.push({
    path: '/order/create',
    query: {
      goodsId: goods.value.goodsId,
      goodsImage: goodsImage
    }
  })
}

function callPhone() {
  if (!seller.value || !seller.value.phone) {
    ElMessage.warning('卖家手机号不可用')
    return
  }
  // 使用tel:协议拨打电话
  window.location.href = `tel:${seller.value.phone}`
}

async function toggleCollect() {
  if (!goods.value) return
  if (isOwnGoods.value) {
    ElMessage.warning('不能收藏自己的商品')
    return
  }
  
  collecting.value = true
  try {
    if (isCollected.value) {
      // 取消收藏
      const res = await api.delete(`/collect/goods/${goods.value.goodsId}`)
      if (res.data.code === 0 && res.data.data === true) {
        isCollected.value = false
        ElMessage.success('已取消收藏')
        // 更新收藏数
        if (goods.value.collectCount > 0) {
          goods.value.collectCount--
        }
      } else {
        ElMessage.error(res.data.message || '取消收藏失败')
      }
    } else {
      // 收藏
      const res = await api.post(`/collect/goods/${goods.value.goodsId}`)
      if (res.data.code === 0 && res.data.data === true) {
        isCollected.value = true
        ElMessage.success('收藏成功')
        // 更新收藏数
        goods.value.collectCount = (goods.value.collectCount || 0) + 1
      } else {
        ElMessage.error(res.data.message || '收藏失败')
      }
    }
  } catch (e) {
    console.error('收藏操作失败:', e)
    if (e.response) {
      if (e.response.status === 401) {
        // 显示登录模态框
        userStore.openLoginModal()
      } else {
        ElMessage.error(e.response.data?.message || '操作失败')
      }
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    collecting.value = false
  }
}

onMounted(async () => {
  // 先检查登录状态
  await userStore.checkSession()
  // 然后加载商品详情
  loadDetail()
})
</script>

<style scoped>
.goods-detail {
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

.image-thumbs {
  display: flex;
  gap: 10px;
  margin-top: 10px;
}

.thumb {
  width: 80px;
  height: 80px;
  cursor: pointer;
  border: 2px solid transparent;
}

.thumb:hover {
  border-color: #409eff;
}

.price {
  font-size: 32px;
  color: #ff5722;
  font-weight: bold;
  margin: 20px 0;
}

.original-price {
  font-size: 18px;
  color: #999;
  text-decoration: line-through;
  margin-bottom: 10px;
}

.info {
  margin: 20px 0;
}

.seller-card {
  background: #fff;
  border: 1px solid #e0e0e0;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  cursor: pointer;
  transition: all 0.3s;
}

.seller-card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  border-color: #ffd600;
}

.seller-header {
  display: flex;
  align-items: center;
  gap: 15px;
  flex: 1;
}

.seller-avatar {
  cursor: pointer;
  border: 2px solid #ffd600;
}

.seller-info {
  flex: 1;
}

.seller-name-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.seller-name {
  font-size: 18px;
  font-weight: bold;
  color: #333;
  cursor: pointer;
}

.seller-name:hover {
  color: #409eff;
}

.credit-tag {
  font-weight: bold;
}

.seller-details {
  display: flex;
  gap: 20px;
  font-size: 14px;
  color: #666;
  flex-wrap: wrap;
}

.seller-detail-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.shop-button {
  color: #409eff;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 5px;
}

.shop-button:hover {
  color: #66b1ff;
}

.stats-info {
  font-size: 12px;
  color: #999;
  white-space: nowrap;
}

.action-buttons-inline {
  margin-top: 30px;
  display: flex;
  gap: 0;
  align-items: center;
}

.combined-buttons {
  display: flex;
  flex: 1;
  border-radius: 25px;
  overflow: hidden;
}

.chat-button {
  flex: 1;
  background: #ffd600;
  color: #000;
  border: none;
  padding: 14px 20px;
  font-size: 16px;
  font-weight: bold;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border-radius: 25px 0 0 25px;
  transition: all 0.3s;
}

.chat-button:hover {
  background: #ffed4e;
}

.chat-button:active {
  background: #ffcc00;
}

.buy-button {
  flex: 1;
  background: #333;
  color: #fff;
  border: none;
  padding: 14px 20px;
  font-size: 16px;
  font-weight: bold;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 0 25px 25px 0;
  transition: all 0.3s;
}

.buy-button:hover {
  background: #555;
}

.buy-button:active {
  background: #222;
}

.collect-button {
  background: #f5f5f5;
  color: #333;
  border: none;
  padding: 14px 24px;
  font-size: 16px;
  font-weight: bold;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  border-radius: 25px;
  margin-left: 10px;
  transition: all 0.3s;
  min-width: 100px;
}

.collect-button:hover {
  background: #e8e8e8;
}

.collect-button:active {
  background: #ddd;
}

.collect-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.collect-button.is-collected {
  background: #ffd600;
  color: #111;
}

.collect-button.is-collected:hover {
  background: #ffcc00;
}

.collect-button .collect-icon {
  color: #999;
  transition: color 0.2s;
}

.collect-button.is-collected .collect-icon {
  color: #f59f00;
}

.action-buttons .el-icon {
  font-size: 18px;
}
</style>

