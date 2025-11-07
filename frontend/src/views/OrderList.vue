<template>
  <div class="order-list-page">
    <Header />
    <FloatingActions />
    <div class="container">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>我的订单</span>
            <el-radio-group v-model="orderType" @change="loadOrders">
              <el-radio-button label="buyer">我买到的</el-radio-button>
              <el-radio-button label="seller">我卖出的</el-radio-button>
            </el-radio-group>
          </div>
        </template>

        <el-tabs v-model="activeStatus" @tab-change="loadOrders">
          <el-tab-pane label="全部" name="all"></el-tab-pane>
          <el-tab-pane label="待发货" name="1"></el-tab-pane>
          <el-tab-pane label="待收货" name="2"></el-tab-pane>
          <el-tab-pane label="已完成" name="3"></el-tab-pane>
        </el-tabs>

        <div v-loading="loading" class="order-list">
          <div v-if="orders.length === 0 && !loading" class="empty-state">
            <el-empty description="暂无订单" />
          </div>

          <div v-for="order in orders" :key="order.orderId" class="order-item" @click="goToDetail(order.orderId)">
            <div class="order-header">
              <span class="order-no">订单号：{{ order.orderNo }}</span>
              <el-tag :type="getStatusType(order.orderStatus)">
                {{ getStatusText(order.orderStatus) }}
              </el-tag>
            </div>
            <div class="order-content">
              <img :src="order.goodsImage || '/placeholder.png'" :alt="order.goodsTitle" class="goods-image" />
              <div class="goods-info">
                <div class="goods-title">{{ order.goodsTitle }}</div>
                <div class="goods-price">¥{{ order.goodsPrice }}</div>
              </div>
              <div class="order-actions">
                <el-button v-if="orderType === 'seller' && order.orderStatus === 1" 
                          type="primary" 
                          size="small"
                          @click.stop="handleShip(order.orderId)">
                  确认发货
                </el-button>
                <el-button v-if="orderType === 'buyer' && order.orderStatus === 2" 
                          type="primary" 
                          size="small"
                          @click.stop="handleReceive(order.orderId)">
                  确认收货
                </el-button>
                <el-button size="small" @click.stop="goToDetail(order.orderId)">
                  查看详情
                </el-button>
              </div>
            </div>
            <div class="order-footer">
              <span class="order-time">下单时间：{{ formatTime(order.createTime) }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const router = useRouter()
const userStore = useUserStore()

const orderType = ref('buyer')
const activeStatus = ref('all')
const loading = ref(false)
const orders = ref([])

onMounted(async () => {
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal('/order')
    return
  }
  await loadOrders()
})

async function loadOrders() {
  loading.value = true
  try {
    const endpoint = orderType.value === 'buyer' ? '/order/buyer/list' : '/order/seller/list'
    const res = await api.get(endpoint)
    
    if (res.data.code === 0) {
      let allOrders = res.data.data || []
      
      // 根据状态筛选
      if (activeStatus.value !== 'all') {
        const status = parseInt(activeStatus.value)
        allOrders = allOrders.filter(order => order.orderStatus === status)
      }
      
      orders.value = allOrders
    } else {
      ElMessage.error(res.data.message || '加载订单列表失败')
    }
  } catch (e) {
    console.error('加载订单列表失败:', e)
    ElMessage.error('加载订单列表失败')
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

function goToDetail(orderId) {
  router.push(`/order/${orderId}`)
}

async function handleShip(orderId) {
  try {
    await ElMessageBox.confirm('确认发货后，商品将标记为售罄状态，是否继续？', '确认发货', {
      confirmButtonText: '确认发货',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await api.post('/order/confirm-ship', null, {
      params: { orderId }
    })

    if (res.data.code === 0) {
      ElMessage.success('发货成功！')
      await loadOrders()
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

async function handleReceive(orderId) {
  try {
    await ElMessageBox.confirm('确认收货后，订单将完成，是否继续？', '确认收货', {
      confirmButtonText: '确认收货',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await api.post('/order/confirm-receive', null, {
      params: { orderId }
    })

    if (res.data.code === 0) {
      ElMessage.success('确认收货成功！')
      await loadOrders()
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
</script>

<style scoped>
.order-list-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 1200px;
  margin: 20px auto;
  padding: 0 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.order-list {
  margin-top: 20px;
}

.order-item {
  background: #fff;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  padding: 15px;
  margin-bottom: 15px;
  cursor: pointer;
  transition: all 0.3s;
}

.order-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px solid #f0f0f0;
}

.order-no {
  font-size: 14px;
  color: #666;
}

.order-content {
  display: flex;
  gap: 15px;
  align-items: center;
}

.goods-image {
  width: 100px;
  height: 100px;
  object-fit: cover;
  border-radius: 8px;
  flex-shrink: 0;
}

.goods-info {
  flex: 1;
}

.goods-title {
  font-size: 16px;
  font-weight: 500;
  color: #333;
  margin-bottom: 8px;
}

.goods-price {
  font-size: 18px;
  font-weight: 600;
  color: #ff5722;
}

.order-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.order-footer {
  margin-top: 15px;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
  font-size: 12px;
  color: #999;
}

.empty-state {
  padding: 40px 0;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .container {
    padding: 0 10px;
  }

  .card-header {
    flex-direction: column;
    gap: 15px;
    align-items: flex-start;
  }

  .order-content {
    flex-direction: column;
    align-items: flex-start;
  }

  .goods-image {
    width: 100%;
    height: 200px;
  }

  .order-actions {
    width: 100%;
    flex-direction: column;
  }

  .order-actions .el-button {
    width: 100%;
  }
}
</style>

