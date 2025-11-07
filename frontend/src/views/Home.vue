<template>
  <div class="home">
    <Header />
    <FloatingActions />
    <div class="container">

      <div class="category-nav">
        <el-tag
          v-for="category in categories"
          :key="category.id"
          class="category-tag"
          :data-active="activeCategory === category.id"
          @click="selectCategory(category.id)"
        >
          {{ category.name }}
        </el-tag>
      </div>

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
      <el-empty v-if="!loading && goodsList.length === 0 && !hasMore" description="暂无商品数据" />
      <div v-if="loading && goodsList.length > 0" class="loading-more">
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      <div v-if="!hasMore && goodsList.length > 0" class="no-more">
        没有更多商品了
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Picture, Star, Loading } from '@element-plus/icons-vue'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'

const router = useRouter()
const keyword = ref('')
const activeCategory = ref(null) // null表示全部
const page = ref(1)
const size = ref(12)
const total = ref(0)
const loading = ref(false)
const hasMore = ref(true)
const goodsList = ref([])

const categories = ref([
  { id: null, name: '全部' },
  { id: 1, name: '书籍教材' },
  { id: 2, name: '电子产品' },
  { id: 3, name: '生活用品' },
  { id: 4, name: '美妆护肤' },
  { id: 5, name: '运动器材' },
  { id: 6, name: '服装配饰' },
  { id: 7, name: '家具家电' },
  { id: 8, name: '数码配件' },
  { id: 9, name: '文具用品' },
  { id: 10, name: '其他物品' }
])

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
  console.log('图片加载成功:', event.target.src, '商品ID:', goods.goodsId)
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

function handleSearch() {
  if (keyword.value.trim()) {
    router.push({ name: 'Search', query: { keyword: keyword.value } })
  }
}

function selectCategory(categoryId) {
  if (activeCategory.value === categoryId) return
  activeCategory.value = categoryId
  page.value = 1
  goodsList.value = []
  hasMore.value = true
  loadGoods(true)
  // 滚动到顶部
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function loadGoods(reset = false) {
  if (loading.value) return
  if (!hasMore.value && !reset) return
  
  loading.value = true
  try {
    const params = {
      page: page.value,
      size: size.value
    }
    if (activeCategory.value !== null) {
      params.categoryId = activeCategory.value
    }
    
    const res = await api.get('/goods/list', { params })
    
    if (res.data.code === 0 && res.data.data) {
      const newGoods = res.data.data.records || []
      if (reset) {
        goodsList.value = newGoods
      } else {
        goodsList.value = [...goodsList.value, ...newGoods]
      }
      total.value = res.data.data.total || 0
      
      // 判断是否还有更多
      if (newGoods.length < size.value || goodsList.value.length >= total.value) {
        hasMore.value = false
      }
      
      // 加载懒加载图片
      await nextTick()
      setTimeout(() => {
        loadLazyImages()
      }, 100)
    } else {
      hasMore.value = false
    }
  } catch (e) {
    console.error('加载商品失败:', e)
    hasMore.value = false
  } finally {
    loading.value = false
  }
}

let imageObserver = null

function loadLazyImages() {
  // 如果已经有observer，先断开
  if (imageObserver) {
    imageObserver.disconnect()
  }
  
  // 创建新的IntersectionObserver
  imageObserver = new IntersectionObserver((entries, observer) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        const img = entry.target
        const dataSrc = img.getAttribute('data-src')
        if (dataSrc) {
          // 创建新图片对象来预加载
          const tempImg = new Image()
          tempImg.onload = () => {
            img.src = dataSrc
            img.removeAttribute('data-src')
            img.classList.remove('lazy-load')
            observer.unobserve(img)
          }
          tempImg.onerror = () => {
            // 图片加载失败，移除data-src，显示占位符
            img.removeAttribute('data-src')
            img.style.display = 'none'
            const placeholder = img.closest('.goods-image-wrapper')?.querySelector('.goods-image-placeholder')
            if (placeholder) {
              placeholder.style.display = 'flex'
            }
            observer.unobserve(img)
          }
          tempImg.src = dataSrc
        }
      }
    })
  }, {
    rootMargin: '50px' // 提前50px开始加载
  })
  
  // 观察所有懒加载图片
  const lazyImages = document.querySelectorAll('.lazy-load[data-src]')
  lazyImages.forEach(img => {
    // 检查图片是否已经在视窗内
    const rect = img.getBoundingClientRect()
    const isVisible = rect.top < window.innerHeight + 50 && rect.bottom > -50
    if (isVisible) {
      // 如果已经在视窗内，立即加载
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
      }
    } else {
      // 不在视窗内，使用observer
      imageObserver.observe(img)
    }
  })
}

function handleScroll() {
  // 检查是否滚动到底部
  const scrollTop = window.pageYOffset || document.documentElement.scrollTop
  const windowHeight = window.innerHeight
  const documentHeight = document.documentElement.scrollHeight
  
  // 距离底部100px时开始加载
  if (scrollTop + windowHeight >= documentHeight - 100) {
    if (hasMore.value && !loading.value) {
      page.value++
      loadGoods(false)
    }
  }
}

onMounted(() => {
  loadGoods(true)
  window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
  if (imageObserver) {
    imageObserver.disconnect()
    imageObserver = null
  }
})

function goDetail(id) {
  router.push(`/goods/${id}`)
}
</script>

<style scoped>
.home {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  background: #fff;
  min-height: calc(100vh - 60px);
}

/* 移动端适配 */
@media (max-width: 768px) {
  .container {
    padding: 10px;
  }
}

.search-box {
  margin-bottom: 20px;
  max-width: 600px;
  margin-left: auto;
  margin-right: auto;
}

.search-box :deep(.el-input__wrapper) {
  border-radius: 20px;
}

.search-box :deep(.el-input-group__append) {
  border-radius: 0 20px 20px 0;
}

.search-box :deep(.el-button) {
  background: #ffd600;
  color: #000;
  border: none;
  border-radius: 0 20px 20px 0;
  font-weight: bold;
}

.search-box :deep(.el-button:hover) {
  background: #ffed4e;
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

.goods-collect .el-icon {
  font-size: 14px;
  color: #ffd600;
}

.category-nav {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  padding: 15px 0;
  border-bottom: 1px solid #f0f0f0;
}

/* 移动端分类按钮调整 */
@media (max-width: 768px) {
  .category-nav {
    gap: 8px;
    padding: 10px 0;
    margin-bottom: 15px;
  }
}

.category-tag {
  cursor: pointer;
  padding: 12px 24px;
  font-size: 16px;
  font-weight: bold;
  border-radius: 25px;
  transition: all 0.3s;
  border: none !important;
}

.category-tag :deep(.el-tag__content) {
  font-weight: bold;
  font-size: 16px;
}

/* 移动端分类按钮字体和间距调整 */
@media (max-width: 768px) {
  .category-tag {
    padding: 8px 16px;
    font-size: 14px;
  }
  
  .category-tag :deep(.el-tag__content) {
    font-size: 14px;
  }
}

.category-nav .category-tag[data-active="true"] {
  background: #ffd600 !important;
  color: #000 !important;
}

.category-nav .category-tag[data-active="false"] {
  background: #ffd600 !important;
  color: #000 !important;
  opacity: 0.7;
}

.category-tag:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  opacity: 1 !important;
}

.loading-more {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 20px;
  color: #999;
}

.loading-more .el-icon {
  font-size: 20px;
}

.no-more {
  text-align: center;
  padding: 20px;
  color: #999;
  font-size: 14px;
}

.goods-image.lazy-load {
  opacity: 0;
  transition: opacity 0.3s;
  background: #f5f5f5;
}

.goods-image:not(.lazy-load) {
  opacity: 1;
}

.goods-image.lazy-load[data-src] {
  min-height: 200px;
}
</style>

