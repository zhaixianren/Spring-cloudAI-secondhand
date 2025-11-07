<template>
  <div class="order-detail-page">
    <Header />
    <FloatingActions />
    <div class="container">
      <!-- 评价对话框 -->
      <RatingDialog 
        v-model="showRatingDialog" 
        :order-id="order?.orderId"
        @rated="handleRatingSubmitted"
      />
      <el-card v-if="order" class="order-card">
        <template #header>
          <div class="card-header">
            <span>订单详情</span>
            <el-tag :type="getStatusType(order.orderStatus)">
              {{ getStatusText(order.orderStatus) }}
            </el-tag>
          </div>
        </template>

        <div class="order-info">
          <div class="info-section">
            <h3>订单信息</h3>
            <div class="info-item">
              <span class="label">订单号：</span>
              <span class="value">{{ order.orderNo }}</span>
            </div>
            <div class="info-item">
              <span class="label">下单时间：</span>
              <span class="value">{{ formatTime(order.createTime) }}</span>
            </div>
            <div v-if="order.payTime" class="info-item">
              <span class="label">付款时间：</span>
              <span class="value">{{ formatTime(order.payTime) }}</span>
            </div>
            <div v-if="order.shipTime" class="info-item">
              <span class="label">发货时间：</span>
              <span class="value">{{ formatTime(order.shipTime) }}</span>
            </div>
            <div v-if="order.completeTime" class="info-item">
              <span class="label">完成时间：</span>
              <span class="value">{{ formatTime(order.completeTime) }}</span>
            </div>
          </div>

          <div class="info-section">
            <h3>商品信息</h3>
            <div class="goods-item">
              <img :src="order.goodsImage || '/placeholder.png'" :alt="order.goodsTitle" class="goods-image" />
              <div class="goods-details">
                <div class="goods-title">{{ order.goodsTitle }}</div>
                <div class="goods-price">¥{{ order.goodsPrice }}</div>
              </div>
            </div>
          </div>

          <div class="info-section">
            <h3>收货信息</h3>
            <div class="info-item">
              <span class="label">收货人：</span>
              <span class="value">{{ order.receiverName }}</span>
            </div>
            <div class="info-item">
              <span class="label">联系电话：</span>
              <span class="value">{{ order.receiverPhone }}</span>
            </div>
            <div class="info-item">
              <span class="label">收货地址：</span>
              <span class="value">{{ order.receiverAddress }}</span>
            </div>
          </div>

          <div v-if="order.remark" class="info-section">
            <h3>备注</h3>
            <div class="remark">{{ order.remark }}</div>
          </div>

          <div class="order-total">
            <div class="total-item">
              <span>商品总价：</span>
              <span class="price">¥{{ order.goodsPrice }}</span>
            </div>
          </div>
        </div>

        <div class="order-actions">
          <el-button @click="goBack">返回</el-button>
          <el-button v-if="isSeller && order.orderStatus === 1" 
                    type="primary" 
                    @click="handleShip">
            确认发货
          </el-button>
          <el-button v-if="isBuyer && order.orderStatus === 2" 
                    type="primary" 
                    @click="handleReceive">
            确认收货
          </el-button>
        </div>
      </el-card>

      <el-empty v-else description="订单不存在或加载失败" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import RatingDialog from '@/components/RatingDialog.vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const order = ref(null)
const loading = ref(false)
const showRatingDialog = ref(false)

const isBuyer = computed(() => {
  return order.value && order.value.buyerId === userStore.userId
})

const isSeller = computed(() => {
  return order.value && order.value.sellerId === userStore.userId
})

onMounted(async () => {
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal(`/order/${route.params.orderId}`)
    return
  }
  await loadOrderDetail()
})

async function loadOrderDetail() {
  const orderId = route.params.orderId
  if (!orderId) {
    ElMessage.error('订单ID不存在')
    router.push('/order')
    return
  }

  loading.value = true
  try {
    const res = await api.get(`/order/${orderId}`)
    if (res.data.code === 0) {
      order.value = res.data.data
    } else {
      ElMessage.error(res.data.message || '加载订单详情失败')
      router.push('/order')
    }
  } catch (e) {
    console.error('加载订单详情失败:', e)
    ElMessage.error('加载订单详情失败')
    router.push('/order')
  } finally {
    loading.value = false
  }
}

function getStatusText(status) {
  const statusMap = {
    0: '待付款',
    1: '待发货',
    2: '待收货',
    3: '已完成',
    4: '已取消'
  }
  return statusMap[status] || '未知'
}

function getStatusType(status) {
  const typeMap = {
    0: 'warning',
    1: 'info',
    2: 'primary',
    3: 'success',
    4: 'info'
  }
  return typeMap[status] || ''
}

function formatTime(time) {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

function goBack() {
  router.push('/order')
}

async function handleShip() {
  try {
    await ElMessageBox.confirm('确认发货后，商品将标记为售罄状态，是否继续？', '确认发货', {
      confirmButtonText: '确认发货',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await api.post('/order/confirm-ship', null, {
      params: { orderId: order.value.orderId }
    })

    if (res.data.code === 0) {
      ElMessage.success('发货成功！')
      await loadOrderDetail()
    } else {
      ElMessage.error(res.data.message || '发货失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('发货失败:', e)
      if (e.response) {
        ElMessage.error(e.response.data?.message || '发货失败')
      } else {
        ElMessage.error('网络错误')
      }
    }
  }
}

async function handleReceive() {
  try {
    await ElMessageBox.confirm('确认收货后，订单将完成，是否继续？', '确认收货', {
      confirmButtonText: '确认收货',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await api.post('/order/confirm-receive', null, {
      params: { orderId: order.value.orderId }
    })

    if (res.data.code === 0) {
      ElMessage.success('确认收货成功！')
      
      // 如果返回needsRating为true，弹出评价对话框
      if (res.data.data && res.data.data.needsRating) {
        // 延迟一下再弹出，让用户看到成功提示
        setTimeout(() => {
          showRatingDialog.value = true
        }, 500)
      }
      
      await loadOrderDetail()
    } else {
      ElMessage.error(res.data.message || '确认收货失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('确认收货失败:', e)
      if (e.response) {
        ElMessage.error(e.response.data?.message || '确认收货失败')
      } else {
        ElMessage.error('网络错误')
      }
    }
  }
}

function handleRatingSubmitted() {
  // 评价提交后，重新加载订单详情
  loadOrderDetail()
}
</script>

<style scoped>
.order-detail-page {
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
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.order-info {
  margin-bottom: 30px;
}

.info-section {
  margin-bottom: 25px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.info-section:last-of-type {
  border-bottom: none;
}

.info-section h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 15px;
  color: #333;
}

.info-item {
  display: flex;
  margin-bottom: 10px;
  font-size: 14px;
}

.info-item .label {
  width: 100px;
  color: #666;
  flex-shrink: 0;
}

.info-item .value {
  flex: 1;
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

.remark {
  padding: 15px;
  background: #fafafa;
  border-radius: 8px;
  color: #666;
  line-height: 1.6;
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

/* 移动端适配 */
@media (max-width: 768px) {
  .container {
    padding: 0 10px;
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

