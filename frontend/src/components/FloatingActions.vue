<template>
  <div class="floating-actions">
    <div class="action-item" @click="handlePublish">
      <el-icon><Plus /></el-icon>
      <span class="action-label">发闲置</span>
    </div>
    <div class="action-item" @click="handleMessages">
      <el-icon><Message /></el-icon>
      <span class="action-label">消息</span>
      <el-badge :value="unreadCount" :hidden="unreadCount === 0 || !userStore.isLoggedIn" class="action-badge" />
    </div>
    <div class="action-item" @click="handleCustomerService">
      <el-icon><Headset /></el-icon>
      <span class="action-label">客服</span>
    </div>
    <div class="action-item" @click="handleCoupon">
      <el-icon><Discount /></el-icon>
      <span class="action-label">抢券</span>
    </div>
  </div>

  <el-dialog v-model="couponDialogVisible" title="周末优惠券" width="420px" class="coupon-dialog">
    <div class="coupon-panel">
      <div class="coupon-stock">剩余 {{ couponState.stock }} / 100</div>
      <button class="coupon-grab-btn" :disabled="claiming || couponState.claimed" @click="claimCoupon">
        <span class="coupon-grab-text">{{ claiming ? '抢券中' : (couponState.claimed ? '已领取' : '抢') }}</span>
      </button>
      <p class="coupon-status">状态：{{ couponStatusText }}</p>
      <p class="coupon-tip">每人限领 1 张，下单自动享受 9 折（仅可使用一次）</p>
    </div>
    <template #footer>
      <el-button @click="couponDialogVisible = false">关闭</el-button>
      <el-button type="primary" :disabled="couponState.claimed" @click="claimCoupon">再试一次</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted, watch, onActivated } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Plus, Message, Headset, Discount } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'
import { CUSTOMER_SERVICE_USER_ID } from '@/config/customerService'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const unreadCount = ref(0)
const pollingTimer = ref(null)
const couponDialogVisible = ref(false)
const claiming = ref(false)
const couponState = ref({
  stock: 0,
  claimed: false,
  used: false
})

const couponStatusText = computed(() => {
  if (couponState.value.used) return '已使用'
  if (couponState.value.claimed) return '已领取，待使用'
  return '未领取'
})

onMounted(async () => {
  await userStore.checkSession()
  await loadUnreadCount()
  startPolling()
})

onUnmounted(() => {
  stopPolling()
})

watch(() => userStore.isLoggedIn, async (isLoggedIn) => {
  if (isLoggedIn) {
    await loadUnreadCount()
    startPolling()
  } else {
    unreadCount.value = 0
    stopPolling()
  }
})

watch(() => route.path, async (newPath, oldPath) => {
  if (oldPath && (oldPath.startsWith('/chat') || oldPath.startsWith('/order')) &&
      !newPath.startsWith('/chat') && !newPath.startsWith('/order')) {
    if (userStore.isLoggedIn) {
      await loadUnreadCount()
    }
  }
})

onActivated(() => {
  if (userStore.isLoggedIn) {
    loadUnreadCount()
  }
})

async function loadUnreadCount() {
  if (!userStore.isLoggedIn) {
    unreadCount.value = 0
    return
  }
  try {
    let chatUnreadCount = 0
    try {
      const chatRes = await api.get('/chat/unread-count')
      if (chatRes.data.code === 0 && chatRes.data.data) {
        chatUnreadCount = Number(chatRes.data.data.count) || 0
      }
    } catch {}

    let notificationUnreadCount = 0
    try {
      const notificationRes = await api.get('/notification/unread-count')
      if (notificationRes.data.code === 0 && notificationRes.data.data !== null && notificationRes.data.data !== undefined) {
        notificationUnreadCount = Number(notificationRes.data.data) || 0
      }
    } catch {}

    unreadCount.value = chatUnreadCount + notificationUnreadCount
  } catch (e) {
    console.error('加载未读消息失败:', e)
  }
}

function startPolling() {
  if (pollingTimer.value) clearInterval(pollingTimer.value)
  pollingTimer.value = setInterval(() => {
    if (userStore.isLoggedIn) loadUnreadCount()
  }, 3000)
}

function stopPolling() {
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value)
    pollingTimer.value = null
  }
}

function handlePublish() {
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal('/publish')
    return
  }
  router.push('/publish')
}

function handleMessages() {
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal('/chat')
    return
  }
  router.push('/chat')
}

function handleCustomerService() {
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal(`/chat/${CUSTOMER_SERVICE_USER_ID}`)
    return
  }
  router.push({ name: 'ChatWithUser', params: { userId: String(CUSTOMER_SERVICE_USER_ID) } })
}

async function handleCoupon() {
  if (!userStore.isLoggedIn) {
    userStore.openLoginModal()
    return
  }
  couponDialogVisible.value = true
  await loadCouponState()
}

async function loadCouponState() {
  try {
    const res = await api.get('/order/coupon/me')
    if (res.data.code === 0 && res.data.data) {
      couponState.value = {
        stock: Number(res.data.data.stock) || 0,
        claimed: Boolean(res.data.data.claimed),
        used: Boolean(res.data.data.used)
      }
    }
  } catch (e) {
    console.error('加载优惠券状态失败:', e)
  }
}

async function claimCoupon() {
  claiming.value = true
  try {
    const res = await api.post('/order/coupon/claim')
    if (res.data.code === 0) {
      ElMessage.success('抢券成功！下单将自动使用 9 折券')
    } else {
      ElMessage.warning(res.data.message || '抢券失败')
    }
    if (res.data.data) {
      couponState.value = {
        stock: Number(res.data.data.stock) || 0,
        claimed: Boolean(res.data.data.claimed),
        used: Boolean(res.data.data.used)
      }
    } else {
      await loadCouponState()
    }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '抢券失败，请稍后重试')
  } finally {
    claiming.value = false
  }
}
</script>

<style scoped>
.floating-actions {
  position: fixed;
  right: 20px;
  top: 50%;
  transform: translateY(-50%);
  z-index: 1000;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

@media (max-width: 768px) {
  .floating-actions {
    right: 15px;
    gap: 12px;
  }
}

.action-item {
  width: 60px;
  height: 60px;
  background: #fff;
  border: 2px solid #ffd600;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  transition: all 0.3s;
  position: relative;
}

@media (max-width: 768px) {
  .action-item {
    width: 50px;
    height: 50px;
    border-width: 2px;
  }
}

.action-item:hover {
  background: #ffd600;
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}

.action-item .el-icon {
  font-size: 24px;
  color: #000;
  margin-bottom: 2px;
}

@media (max-width: 768px) {
  .action-item .el-icon {
    font-size: 20px;
    margin-bottom: 1px;
  }
}

.action-label {
  font-size: 12px;
  color: #000;
  margin-top: 2px;
}

@media (max-width: 768px) {
  .action-label {
    font-size: 10px;
    margin-top: 1px;
  }
}

.action-badge {
  position: absolute;
  top: -5px;
  right: -5px;
}

.coupon-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  line-height: 1.9;
  color: #333;
  padding: 8px 0 12px;
}

.coupon-stock {
  font-size: 14px;
  color: #666;
  margin-bottom: 14px;
}

.coupon-grab-btn {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  border: none;
  background: radial-gradient(circle at 35% 30%, #ffe88a 0%, #ffd600 55%, #f0b000 100%);
  color: #222;
  cursor: pointer;
  box-shadow: 0 10px 24px rgba(255, 193, 7, 0.45);
  transition: transform .15s ease, box-shadow .15s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.coupon-grab-btn:hover:not(:disabled) {
  transform: translateY(-2px) scale(1.03);
  box-shadow: 0 14px 28px rgba(255, 193, 7, 0.52);
}

.coupon-grab-btn:disabled {
  cursor: not-allowed;
  opacity: .72;
}

.coupon-grab-text {
  font-size: 42px;
  font-weight: 700;
  letter-spacing: 2px;
}

.coupon-status {
  margin-top: 16px;
  font-size: 14px;
  color: #444;
}

.coupon-tip {
  color: #999;
  font-size: 13px;
  margin-top: 4px;
  text-align: center;
}
</style>

