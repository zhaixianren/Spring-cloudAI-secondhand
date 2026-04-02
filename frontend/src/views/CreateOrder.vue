<template>
  <div class="create-order-page">
    <Header />
    <FloatingActions />
    <div class="container">
      <el-card v-if="goods" class="order-card">
        <template #header>
          <div class="card-header">
            <span>确认订单</span>
          </div>
        </template>

        <!-- 商品信息 -->
        <div class="goods-info-section">
          <h3>商品信息</h3>
          <div class="goods-item">
            <img :src="getGoodsImage()" :alt="goods.title" class="goods-image" />
            <div class="goods-details">
              <div class="goods-title">{{ goods.title }}</div>
              <div class="goods-price">¥{{ goods.price }}</div>
            </div>
          </div>
        </div>

        <!-- 收货信息 -->
        <AddressSelector v-model="orderForm" />

        <!-- 备注 -->
        <div class="remark-section">
          <h3>备注</h3>
          <el-input
            v-model="orderForm.remark"
            type="textarea"
            :rows="2"
            placeholder="选填，可填写特殊要求"
            class="login-input"
          />
        </div>

        <!-- 订单总价 -->
        <div class="order-total">
          <div class="total-item">
            <span>商品总价：</span>
            <span class="price">¥{{ goods.price }}</span>
          </div>
        </div>

        <!-- 操作按钮 -->
        <div class="order-actions">
          <el-button @click="goBack">返回</el-button>
          <el-button type="primary" @click="handleCreateOrder" :loading="loading" :disabled="loading" class="confirm-btn">
            确认购买
          </el-button>
        </div>
      </el-card>

      <el-empty v-else description="商品信息加载失败" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import AddressSelector from '@/components/AddressSelector.vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const goods = ref(null)
const loading = ref(false)
const orderForm = ref({
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  remark: ''
})

onMounted(async () => {
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal()
    return
  }
  await loadGoodsDetail()
})

async function loadGoodsDetail() {
  const goodsId = route.params.goodsId || route.query.goodsId
  if (!goodsId) {
    ElMessage.error('商品ID不存在')
    router.push('/')
    return
  }

  try {
    const res = await api.get(`/goods/${goodsId}`)
    if (res.data.code === 0 && res.data.data && res.data.data.goods) {
      goods.value = res.data.data.goods
      // 检查商品状态
      if (goods.value.status !== 1) {
        ElMessage.warning('商品不在售状态，无法购买')
        router.push(`/goods/${goodsId}`)
        return
      }
    } else {
      ElMessage.error('加载商品信息失败')
      router.push('/')
    }
  } catch (e) {
    console.error('加载商品详情失败:', e)
    ElMessage.error('加载商品信息失败')
    router.push('/')
  }
}

function getGoodsImage() {
  if (!goods.value) return ''
  // 如果有图片列表，使用第一张
  if (route.query.goodsImage) {
    return route.query.goodsImage
  }
  // 否则使用默认图片
  return '/placeholder.png'
}

function goBack() {
  router.back()
}

async function handleCreateOrder() {
  if (loading.value) return
  // 验证表单
  if (!orderForm.value.receiverName || !orderForm.value.receiverName.trim()) {
    ElMessage.warning('请输入收货人姓名')
    return
  }
  if (!orderForm.value.receiverPhone || !orderForm.value.receiverPhone.trim()) {
    ElMessage.warning('请输入收货人电话')
    return
  }
  if (!orderForm.value.receiverAddress || !orderForm.value.receiverAddress.trim()) {
    ElMessage.warning('请输入收货地址')
    return
  }

  loading.value = true
  try {
    // 创建订单
    const createRes = await api.post('/order/create', null, {
      params: {
        goodsId: goods.value.goodsId,
        receiverName: orderForm.value.receiverName.trim(),
        receiverPhone: orderForm.value.receiverPhone.trim(),
        receiverAddress: orderForm.value.receiverAddress.trim(),
        remark: orderForm.value.remark ? orderForm.value.remark.trim() : ''
      }
    })

    if (createRes.data.code === 0) {
      const orderId = createRes.data.data.orderId
      
      // 确认购买
      const confirmRes = await api.post('/order/confirm-purchase', null, {
        params: { orderId }
      })

      if (confirmRes.data.code === 0) {
        ElMessage.success('下单成功！')
        router.push(`/order/${orderId}`)
      } else {
        ElMessage.warning((confirmRes.data.message || '确认购买未完成') + '，已为您打开该订单，可在详情页继续操作。')
        router.push(`/order/${orderId}`)
      }
    } else {
      ElMessage.error(createRes.data.message || '创建订单失败')
    }
  } catch (e) {
    console.error('创建订单失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '创建订单失败')
    } else {
      ElMessage.error('网络错误，请检查后端服务是否启动')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.create-order-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 800px;
  margin: 20px auto;
  padding: 0 20px;
}

.order-card {
  border-radius: 12px;
}

.card-header {
  font-size: 18px;
  font-weight: 600;
}

.goods-info-section {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.goods-info-section h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 15px;
  color: #333;
}

.remark-section {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.remark-section h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 15px;
  color: #333;
}

.goods-item {
  display: flex;
  gap: 15px;
  padding: 15px;
  background: #fafafa;
  border-radius: 8px;
}

.goods-image {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 8px;
  flex-shrink: 0;
}

.goods-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.goods-title {
  font-size: 16px;
  font-weight: 500;
  color: #333;
  margin-bottom: 10px;
}

.goods-price {
  font-size: 20px;
  font-weight: 600;
  color: #ff5722;
}

.order-total {
  margin: 20px 0;
  padding: 15px;
  background: #fafafa;
  border-radius: 8px;
}

.total-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 16px;
}

.total-item .price {
  font-size: 20px;
  font-weight: 600;
  color: #ff5722;
}

.order-actions {
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

.confirm-btn {
  min-width: 120px;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .container {
    padding: 0 10px;
    margin: 10px auto;
  }

  .goods-item {
    flex-direction: column;
  }

  .goods-image {
    width: 100%;
    height: 200px;
  }

  .order-actions {
    flex-direction: column;
  }

  .order-actions .el-button {
    width: 100%;
  }
}
</style>

