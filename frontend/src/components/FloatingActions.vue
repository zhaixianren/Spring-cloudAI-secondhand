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
    <div class="action-item" @click="handleFeedback">
      <el-icon><QuestionFilled /></el-icon>
      <span class="action-label">反馈</span>
    </div>
  </div>

  <!-- 联系客服对话框 -->
  <el-dialog v-model="serviceDialogVisible" title="联系客服" width="500px">
    <div class="service-content">
      <div class="service-item">
        <el-icon><Phone /></el-icon>
        <div>
          <div class="service-title">客服电话</div>
          <div class="service-value">400-123-4567</div>
        </div>
        <el-button type="primary" @click="callService">拨打</el-button>
      </div>
      <el-divider />
      <div class="service-item">
        <el-icon><Message /></el-icon>
        <div>
          <div class="service-title">在线客服</div>
          <div class="service-value">工作时间：9:00-18:00</div>
        </div>
        <el-button type="primary" @click="openOnlineService">联系</el-button>
      </div>
      <el-divider />
      <div class="service-item">
        <el-icon><ChatLineRound /></el-icon>
        <div>
          <div class="service-title">客服QQ</div>
          <div class="service-value">123456789</div>
        </div>
        <el-button type="primary" @click="copyQQ">复制</el-button>
      </div>
    </div>
  </el-dialog>

  <!-- 消息对话框 -->
  <el-dialog v-model="messagesDialogVisible" title="消息中心" width="600px">
    <div class="messages-content">
      <el-empty v-if="messages.length === 0" description="暂无消息" />
      <div v-else class="messages-list">
        <div v-for="msg in messages" :key="msg.id" class="message-item">
          <div class="message-header">
            <span class="message-title">{{ msg.title }}</span>
            <span class="message-time">{{ formatTime(msg.time) }}</span>
          </div>
          <div class="message-content">{{ msg.content }}</div>
        </div>
      </div>
    </div>
  </el-dialog>

  <!-- 反馈对话框 -->
  <el-dialog v-model="feedbackDialogVisible" title="意见反馈" width="500px">
    <el-form :model="feedbackForm" label-width="80px">
      <el-form-item label="反馈类型">
        <el-select v-model="feedbackForm.type" placeholder="请选择反馈类型">
          <el-option label="功能建议" value="suggestion" />
          <el-option label="问题反馈" value="bug" />
          <el-option label="其他" value="other" />
        </el-select>
      </el-form-item>
      <el-form-item label="联系方式">
        <el-input v-model="feedbackForm.contact" placeholder="手机号或邮箱（可选）" />
      </el-form-item>
      <el-form-item label="反馈内容">
        <el-input
          v-model="feedbackForm.content"
          type="textarea"
          :rows="6"
          placeholder="请详细描述您的反馈内容..."
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="feedbackDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitFeedback" :loading="submitting">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, onActivated } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Plus, Message, Headset, QuestionFilled, Phone, ChatLineRound } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const unreadCount = ref(0)
const serviceDialogVisible = ref(false)
const messagesDialogVisible = ref(false)
const feedbackDialogVisible = ref(false)
const submitting = ref(false)
const pollingTimer = ref(null)

const messages = ref([
  {
    id: 1,
    title: '系统通知',
    content: '欢迎使用闲人二手平台！',
    time: new Date(),
    read: false
  }
])

const feedbackForm = ref({
  type: '',
  contact: '',
  content: ''
})

onMounted(async () => {
  // 检查登录状态
  await userStore.checkSession()
  // 加载未读消息数
  await loadUnreadCount()
  // 开始轮询更新未读数量
  startPolling()
})

onUnmounted(() => {
  stopPolling()
})

// 监听登录状态变化
watch(() => userStore.isLoggedIn, async (isLoggedIn) => {
  if (isLoggedIn) {
    await loadUnreadCount()
    startPolling()
  } else {
    unreadCount.value = 0
    stopPolling()
  }
})

// 监听路由变化，从消息页面返回时更新未读数量
watch(() => route.path, async (newPath, oldPath) => {
  // 如果从聊天/消息页面返回到其他页面，更新未读数量
  if (oldPath && (oldPath.startsWith('/chat') || oldPath.startsWith('/order')) && 
      !newPath.startsWith('/chat') && !newPath.startsWith('/order')) {
    if (userStore.isLoggedIn) {
      await loadUnreadCount()
    }
  }
})

// 组件激活时（从其他页面返回时）更新未读数量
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
    // 获取聊天未读消息数
    let chatUnreadCount = 0
    try {
      const chatRes = await api.get('/chat/unread-count')
      if (chatRes.data.code === 0 && chatRes.data.data) {
        chatUnreadCount = Number(chatRes.data.data.count) || 0
      }
    } catch (e) {
      // 静默失败，不输出错误日志（避免刷屏）
    }
    
    // 获取通知未读数
    let notificationUnreadCount = 0
    try {
      const notificationRes = await api.get('/notification/unread-count')
      if (notificationRes.data.code === 0 && notificationRes.data.data !== null && notificationRes.data.data !== undefined) {
        notificationUnreadCount = Number(notificationRes.data.data) || 0
      }
    } catch (e) {
      // 静默失败，不输出错误日志（避免刷屏）
    }
    
    // 总未读数 = 聊天未读数 + 通知未读数
    const total = chatUnreadCount + notificationUnreadCount
    if (unreadCount.value !== total) {
      unreadCount.value = total
      console.log('未读消息数更新:', { chatUnreadCount, notificationUnreadCount, total })
    }
  } catch (e) {
    console.error('加载未读消息失败:', e)
  }
}

function startPolling() {
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value)
  }
  // 每3秒轮询一次未读数量，确保及时更新
  pollingTimer.value = setInterval(() => {
    if (userStore.isLoggedIn) {
      loadUnreadCount()
    }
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
  // 跳转到聊天页面
  router.push('/chat')
}

function handleCustomerService() {
  serviceDialogVisible.value = true
}

function handleFeedback() {
  feedbackDialogVisible.value = true
}

function callService() {
  window.location.href = 'tel:400-123-4567'
}

function openOnlineService() {
  ElMessage.info('在线客服功能开发中，敬请期待')
  // 这里可以打开在线客服聊天窗口
}

function copyQQ() {
  const qq = '123456789'
  if (navigator.clipboard) {
    navigator.clipboard.writeText(qq).then(() => {
      ElMessage.success('QQ号已复制到剪贴板')
    })
  } else {
    // 降级方案
    const textArea = document.createElement('textarea')
    textArea.value = qq
    textArea.style.position = 'fixed'
    textArea.style.opacity = '0'
    document.body.appendChild(textArea)
    textArea.select()
    try {
      document.execCommand('copy')
      ElMessage.success('QQ号已复制到剪贴板')
    } catch (e) {
      ElMessage.error('复制失败，请手动复制：' + qq)
    }
    document.body.removeChild(textArea)
  }
}

function formatTime(date) {
  if (!date) return ''
  const now = new Date()
  const time = new Date(date)
  const diff = now - time
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  
  return time.toLocaleDateString('zh-CN')
}

async function submitFeedback() {
  if (!feedbackForm.value.type) {
    ElMessage.warning('请选择反馈类型')
    return
  }
  if (!feedbackForm.value.content || !feedbackForm.value.content.trim()) {
    ElMessage.warning('请输入反馈内容')
    return
  }
  
  submitting.value = true
  try {
    // 这里可以调用后端API提交反馈
    // await api.post('/feedback', feedbackForm.value)
    
    // 模拟提交
    await new Promise(resolve => setTimeout(resolve, 1000))
    
    ElMessage.success('反馈提交成功，感谢您的建议！')
    feedbackDialogVisible.value = false
    feedbackForm.value = {
      type: '',
      contact: '',
      content: ''
    }
  } catch (e) {
    console.error('提交反馈失败:', e)
    ElMessage.error('提交失败，请稍后重试')
  } finally {
    submitting.value = false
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

/* 移动端浮动按钮调整 */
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

/* 移动端浮动按钮尺寸调整 */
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

/* 移动端图标和文字调整 */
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

/* 移动端标签字体调整 */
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

.service-content {
  padding: 10px 0;
}

.service-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px 0;
}

.service-item .el-icon {
  font-size: 32px;
  color: #ffd600;
}

.service-title {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 5px;
}

.service-value {
  font-size: 14px;
  color: #666;
}

.messages-content {
  max-height: 500px;
  overflow-y: auto;
}

.messages-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.message-item {
  padding: 15px;
  background: #f5f5f5;
  border-radius: 8px;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.message-title {
  font-weight: bold;
  font-size: 14px;
}

.message-time {
  font-size: 12px;
  color: #999;
}

.message-content {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
}
</style>

