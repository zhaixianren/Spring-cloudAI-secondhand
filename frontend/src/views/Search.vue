<template>
  <div class="search-page">
    <Header />
    <FloatingActions />
    <div class="container">
      <div v-if="keyword" class="result-info">找到 {{ total }} 个结果</div>

      <el-row :gutter="20" v-loading="loading" class="goods-row">
        <el-col :xs="12" :sm="8" :md="6" :lg="6" v-for="item in goodsList" :key="item.goodsId" class="goods-item">
          <el-card shadow="hover" @click="goDetail(item.goodsId)">
            <div class="goods-image-wrapper">
              <img 
                v-if="hasRealImage(item)"
                :data-src="getFirstImage(item)"
                class="goods-image lazy-load" 
                :alt="item.title || '商品图片'"
                loading="lazy"
                @error="handleImageError($event, item)"
                @load="handleImageLoad($event, item)"
              />
              <div v-else class="goods-image-placeholder">
                <el-icon :size="40"><Picture /></el-icon>
                <span>暂无图片</span>
              </div>
            </div>
            <div class="goods-info">
              <div class="goods-title">{{ item.title }}</div>
              <div class="goods-price">¥{{ item.price }}</div>
              <div class="goods-collect">
                <el-icon><Star /></el-icon>
                <span>{{ item.collectCount || 0 }}人收藏</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      
      <el-empty v-if="!loading && goodsList.length === 0 && keyword" description="没有找到相关商品" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star, Picture } from '@element-plus/icons-vue'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'

const route = useRoute()
const router = useRouter()
const keyword = ref(route.query.keyword || '')
const total = ref(0)
const loading = ref(false)
const goodsList = ref([])

// 监听路由变化，更新搜索关键词
watch(() => route.query.keyword, (newKeyword) => {
  keyword.value = newKeyword || ''
  if (keyword.value) {
    doSearch()
  } else {
    goodsList.value = []
    total.value = 0
  }
})

function hasRealImage(goods) {
  // 检查是否有真实图片（排除占位图）
  if (goods.images && Array.isArray(goods.images) && goods.images.length > 0) {
    const firstImage = goods.images[0]
    const url = firstImage.imageUrl || firstImage.image_url || firstImage.url
    if (url) {
      // 排除占位图URL
      const lowerUrl = url.toLowerCase()
      if (lowerUrl.includes('placeholder') || lowerUrl.includes('default')) {
        return false
      }
      return true
    }
  }
  return false
}

function getFirstImage(goods) {
  // 从商品的images列表中取第一张图片
  if (goods.images && Array.isArray(goods.images) && goods.images.length > 0) {
    const firstImage = goods.images[0]
    // 尝试多种可能的字段名
    const url = firstImage.imageUrl || firstImage.image_url || firstImage.url
    if (url) {
      // 排除占位图
      const lowerUrl = url.toLowerCase()
      if (lowerUrl.includes('placeholder') || lowerUrl.includes('default')) {
        return null
      }
      
      let finalUrl = url
      // 如果是完整URL，直接返回
      if (url.startsWith('http://') || url.startsWith('https://')) {
        return finalUrl
      }
      // 如果是相对路径（以/开头），直接返回（Vite代理会处理）
      if (url.startsWith('/')) {
        return finalUrl
      }
      // 否则添加/uploads前缀
      finalUrl = '/uploads/' + url
      return finalUrl
    }
  }
  return null
}

function handleImageLoad(event, goods) {
  // 图片加载成功
  const dataSrc = event.target.getAttribute('data-src')
  if (dataSrc) {
    event.target.src = dataSrc
    event.target.removeAttribute('data-src')
    event.target.classList.remove('lazy-load')
  }
}

function handleImageError(event, goods) {
  // 图片加载失败时，隐藏img标签，显示占位符
  const failedSrc = event.target.src
  console.warn('图片加载失败:', failedSrc, '商品ID:', goods?.goodsId)
  
  // 隐藏图片元素，显示占位符
  const wrapper = event.target.closest('.goods-image-wrapper')
  if (wrapper) {
    event.target.style.display = 'none'
    const placeholder = wrapper.querySelector('.goods-image-placeholder')
    if (placeholder) {
      placeholder.style.display = 'flex'
    }
  }
  
  event.target.onerror = null // 防止无限循环
}

async function doSearch() {
  if (!keyword.value.trim()) return
  loading.value = true
  try {
    console.log('搜索商品:', keyword.value)
    const res = await api.get('/goods/search', {
      params: { keyword: keyword.value }
    })
    console.log('搜索响应:', res.data)
    if (res.data.code === 0) {
      goodsList.value = res.data.data.records || []
      total.value = res.data.data.total || 0
      
      // 延迟加载图片
      await nextTick()
      loadLazyImages()
    }
  } catch (e) {
    console.error('搜索错误:', e)
  } finally {
    loading.value = false
  }
}

// 懒加载图片
function loadLazyImages() {
  const lazyImages = document.querySelectorAll('.lazy-load[data-src]')
  const imageObserver = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        const img = entry.target
        const dataSrc = img.getAttribute('data-src')
        if (dataSrc) {
          const tempImg = new Image()
          tempImg.onload = () => {
            img.src = dataSrc
            img.removeAttribute('data-src')
            img.classList.remove('lazy-load')
          }
          tempImg.onerror = () => {
            img.removeAttribute('data-src')
            img.style.display = 'none'
            const placeholder = img.closest('.goods-image-wrapper')?.querySelector('.goods-image-placeholder')
            if (placeholder) {
              placeholder.style.display = 'flex'
            }
          }
          tempImg.src = dataSrc
          imageObserver.unobserve(img)
        }
      }
    })
  })
  
  lazyImages.forEach(img => imageObserver.observe(img))
}

function goDetail(id) {
  router.push(`/goods/${id}`)
}

onMounted(() => {
  if (keyword.value) {
    doSearch()
  }
})
</script>

<style scoped>
.search-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  background: #fff;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .container {
    padding: 10px;
  }
}

.result-info {
  margin-bottom: 20px;
  color: #666;
  font-size: 14px;
}

.goods-row {
  margin: 0 -10px;
}

.goods-item {
  margin-bottom: 20px;
  padding: 0 10px;
}

/* 移动端商品间距调整 */
@media (max-width: 768px) {
  .goods-row {
    margin: 0 -5px;
  }
  
  .goods-item {
    margin-bottom: 15px;
    padding: 0 5px;
  }
}

.goods-item :deep(.el-card) {
  border-radius: 8px;
  transition: all 0.3s;
  border: 1px solid #f0f0f0;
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

/* 移动端图片高度调整 */
@media (max-width: 768px) {
  .goods-image-wrapper {
    height: 180px;
  }
}

.goods-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.goods-image.lazy-load {
  opacity: 0;
  transition: opacity 0.3s;
  background: #f5f5f5;
}

.goods-image:not(.lazy-load) {
  opacity: 1;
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

.goods-image-placeholder .el-icon {
  margin-bottom: 8px;
  color: #ccc;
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

.goods-collect {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.goods-collect .el-icon {
  font-size: 14px;
  color: #ffd600;
}

/* 移动端商品信息字体调整 */
@media (max-width: 768px) {
  .goods-title {
    font-size: 13px;
    margin-bottom: 6px;
  }
  
  .goods-price {
    font-size: 16px;
    margin-bottom: 4px;
  }
  
  .goods-collect {
    font-size: 11px;
  }
  
  .goods-info {
    padding: 8px 0;
  }
}
</style>

