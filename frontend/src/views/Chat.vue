<template>
  <div class="chat-page">
    <Header />
    <FloatingActions />
    <div class="chat-container">
      <!-- 左侧会话列表 -->
      <div class="session-list">
        <div class="session-header">
          <h2>消息</h2>
        </div>
        <div v-loading="sessionLoading" class="session-items">
          <!-- 通知中心入口 -->
          <div
            class="session-item notification-center"
            :class="{ active: showNotifications }"
            @click="showNotificationCenter"
          >
            <el-avatar :size="50" style="background: #ffd600;">
              <el-icon :size="24" style="color: #000;"><Bell /></el-icon>
            </el-avatar>
            <div class="session-info">
              <div class="session-name-row">
                <span class="session-name">通知中心</span>
                <span v-if="unreadNotificationCount > 0" class="unread-badge">{{ unreadNotificationCount }}</span>
              </div>
              <div class="session-last-message">系统通知</div>
            </div>
          </div>
          
          <div
            v-for="session in sessionList"
            :key="session.sessionId"
            class="session-item"
            :class="{ active: currentSessionId === session.sessionId && !showNotifications }"
            @click="selectSession(session)"
          >
            <el-avatar :src="getAvatarUrl(session.otherUser?.avatarUrl)" :size="50" />
            <div class="session-info">
              <div class="session-name-row">
                <span class="session-name">{{ displayOtherName(session) }}</span>
                <span v-if="session.unreadCount > 0" class="unread-badge">{{ session.unreadCount }}</span>
              </div>
              <div class="session-last-message">{{ session.lastMessage || '暂无消息' }}</div>
              <div class="session-time">{{ formatTime(session.lastMessageTime) }}</div>
            </div>
          </div>
          <el-empty v-if="!sessionLoading && sessionList.length === 0" description="暂无聊天记录" />
        </div>
      </div>

      <!-- 右侧聊天窗口 -->
      <div class="chat-window">
        <!-- 通知中心 -->
        <div v-if="showNotifications" class="notification-content">
          <div class="notification-header">
            <h2>通知中心</h2>
            <el-button text type="primary" @click="markAllNotificationsRead" :disabled="unreadNotificationCount === 0">
              全部标记已读
            </el-button>
          </div>
          <div v-loading="notificationsLoading" class="notifications-list">
            <div
              v-for="notification in notifications"
              :key="notification.notificationId"
              class="notification-item"
              :class="{ unread: !notification.isRead }"
              @click="handleNotificationClick(notification)"
            >
              <div class="notification-icon">
                <el-icon :size="24" style="color: #ffd600;"><Bell /></el-icon>
              </div>
              <div class="notification-content-wrapper">
                <div class="notification-title-row">
                  <span class="notification-title">{{ notification.title }}</span>
                  <el-tag v-if="!notification.isRead" type="warning" size="small">未读</el-tag>
                </div>
                <div class="notification-content-text">{{ notification.content }}</div>
                <div v-if="notification.actionUrl" class="notification-action-row" @click.stop>
                  <el-button link type="primary" @click="goNotificationOrder(notification)">
                    查看订单并发货 →
                  </el-button>
                </div>
                <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
              </div>
            </div>
            <el-empty v-if="!notificationsLoading && notifications.length === 0" description="暂无通知" />
          </div>
        </div>
        <!-- 聊天窗口 -->
        <div v-else-if="!currentSession" class="chat-placeholder">
          <el-empty description="请选择一个会话开始聊天" />
        </div>
        <div v-else class="chat-content">
          <!-- 聊天头部 -->
          <div class="chat-header">
            <div class="chat-header-info">
              <el-avatar :src="getAvatarUrl(currentSession.otherUser?.avatarUrl)" :size="44" />
              <div class="chat-header-text">
                <span class="chat-user-name">{{ displayOtherName(currentSession) }}</span>
                <span class="chat-user-sub">校园二手 · 私信</span>
              </div>
            </div>
          </div>

          <!-- 消息列表 -->
          <div class="messages-container" ref="messagesContainer">
            <div v-loading="messagesLoading" class="messages-list">
              <div
                v-for="msg in messages"
                :key="msg.messageId"
                class="message-row"
                :class="{
                  'from-me': msg.senderId === userId,
                  'from-peer': msg.senderId !== userId,
                  'message-pending-ai': msg._customerPending
                }"
              >
                <el-avatar
                  v-if="msg.senderId !== userId"
                  :src="getAvatarUrl(currentSession.otherUser?.avatarUrl)"
                  :size="40"
                  class="msg-avatar msg-avatar-peer"
                />
                <div class="message-bubble-col">
                  <div
                    class="message-bubble"
                    :class="{
                      'bubble-me': msg.senderId === userId,
                      'bubble-peer': msg.senderId !== userId,
                      'bubble-pending': msg._customerPending
                    }"
                  >
                    <template v-if="msg._customerPending">
                      <div class="customer-pending-inner">
                        <div class="pending-header">
                          <span class="pending-icon" aria-hidden="true">✦</span>
                          <span>智能助手</span>
                        </div>
                        <p class="pending-hint">正在理解你的问题并生成回复…</p>
                        <div class="pending-progress" aria-hidden="true">
                          <span class="pending-progress-bar" />
                        </div>
                        <div class="pending-dots" aria-hidden="true">
                          <span /><span /><span />
                        </div>
                      </div>
                    </template>
                    <template v-else>
                      <div class="message-text">
                        {{ msg.content }}
                      </div>
                      <div class="message-time">{{ formatMessageTime(msg.createTime) }}</div>
                    </template>
                  </div>
                </div>
                <el-avatar
                  v-if="msg.senderId === userId"
                  :src="getAvatarUrl(userStore.avatarUrl)"
                  :size="40"
                  class="msg-avatar msg-avatar-me"
                />
              </div>
              <el-empty v-if="!messagesLoading && messages.length === 0" description="暂无消息，开始聊天吧" />
            </div>
          </div>

          <!-- 输入区（闲鱼式：工具栏 + 输入 + 黄按钮） -->
          <div class="chat-input">
            <div class="chat-input-panel">
              <div class="chat-input-toolbar">
                <span
                  class="toolbar-icon-wrap"
                  title="发送图片"
                  role="button"
                  tabindex="0"
                  @click="onToolbarImageTip"
                  @keydown.enter.prevent="onToolbarImageTip"
                ><el-icon><Picture /></el-icon></span>
                <span
                  class="toolbar-icon-wrap"
                  title="发送文件"
                  role="button"
                  tabindex="0"
                  @click="onToolbarFileTip"
                  @keydown.enter.prevent="onToolbarFileTip"
                ><el-icon><Folder /></el-icon></span>
                <span class="toolbar-icon-wrap toolbar-icon-disabled" title="截图（未接入）" aria-hidden="true"><el-icon><Camera /></el-icon></span>
                <span class="toolbar-icon-wrap toolbar-icon-disabled" title="位置（未接入）" aria-hidden="true"><el-icon><Location /></el-icon></span>
                <span class="toolbar-icon-wrap toolbar-icon-disabled" title="表情（未接入）" aria-hidden="true"><el-icon><ChatDotRound /></el-icon></span>
              </div>
              <div class="chat-input-inner">
                <el-input
                  v-model="inputMessage"
                  class="chat-textarea-input"
                  type="textarea"
                  :rows="3"
                  :placeholder="chatInputPlaceholder"
                  @keydown="onChatInputKeydown"
                />
                <el-button
                  class="send-fab"
                  round
                  :disabled="!inputMessage.trim() || sending"
                  @click="sendMessage"
                >
                  发送
                </el-button>
              </div>
            </div>
            <p class="input-hint">按 Enter 发送或点击发送；Shift+Enter 换行</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, Picture, Folder, Camera, Location, ChatDotRound } from '@element-plus/icons-vue'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'
import websocketService from '@/utils/websocket'
import { useUserStore } from '@/stores/user'
import { CUSTOMER_SERVICE_USER_ID, CUSTOMER_SERVICE_DISPLAY_NAME } from '@/config/customerService'
import { resolveAvatarUrl } from '@/utils/avatarUrl'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const sessionList = ref([])
const sessionLoading = ref(false)
const currentSession = ref(null)
const currentSessionId = ref(null)
const messages = ref([])
const messagesLoading = ref(false)
const inputMessage = ref('')
const sending = ref(false)
const userId = ref(null)
const messagesContainer = ref(null)
const pollingTimer = ref(null)
const lastMessageTime = ref(null) // 记录最后一条消息的时间，用于轮询
const showNotifications = ref(false)
const notifications = ref([])
const notificationsLoading = ref(false)
const unreadNotificationCount = ref(0)
const notificationPollingTimer = ref(null)

const chatInputPlaceholder = computed(() => {
  if (currentSession.value && otherUserIdOf(currentSession.value) === CUSTOMER_SERVICE_USER_ID) {
    return '请输入消息，向智能客服提问…'
  }
  return '请输入消息。按 Enter 发送或点击发送按钮'
})

function onToolbarImageTip() {
  ElMessage.info({
    message:
      '发送图片需后端在聊天里支持消息类型与附件（如 messageType + 图片 URL），并增加上传接口；前端可再接图片选择与预览。当前仅支持文字。',
    duration: 5000,
    showClose: true
  })
}

function onToolbarFileTip() {
  ElMessage.info({
    message:
      '发送文件同理：需约定消息类型、文件存储与安全校验（类型/大小）。工作量中等，可与图片共用一套上传与消息结构。',
    duration: 5000,
    showClose: true
  })
}

function onChatInputKeydown(e) {
  if (e.key !== 'Enter') return
  if (e.shiftKey) return
  if (e.isComposing) return
  e.preventDefault()
  sendMessage()
}

function otherUserIdOf(session) {
  if (!session) return null
  return session.otherUserId ?? session.otherUser?.userId ?? null
}

/** 会话列表/顶栏：官方客服固定显示「闲人客服」，便于后续接 AI 时仍用同一入口 */
function displayOtherName(session) {
  if (!session) return ''
  const oid = otherUserIdOf(session)
  if (oid === CUSTOMER_SERVICE_USER_ID) {
    return CUSTOMER_SERVICE_DISPLAY_NAME
  }
  return session.otherUser?.nickname || (oid != null ? '用户' + oid : '用户')
}

function getAvatarUrl(url) {
  return resolveAvatarUrl(url)
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

function formatMessageTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

async function loadSessionList() {
  sessionLoading.value = true
  try {
    const res = await api.get('/chat/sessions')
    console.log('加载会话列表响应:', res.data)
    if (res.data.code === 0) {
      sessionList.value = res.data.data || []
    } else {
      // 如果是未登录错误，直接跳转，不显示错误
      if (res.data.code === 401) {
        userStore.openLoginModal('/chat')
        return
      }
      ElMessage.error(res.data.message || '加载会话列表失败')
    }
  } catch (e) {
    console.error('加载会话列表失败:', e)
    // 如果是未登录错误，直接跳转
    if (e.response?.status === 401) {
      userStore.openLoginModal('/chat')
      return
    }
    ElMessage.error('加载会话列表失败: ' + (e.response?.data?.message || e.message))
  } finally {
    sessionLoading.value = false
  }
}

async function loadMessages(sessionId) {
  if (!sessionId) return
  messagesLoading.value = true
  try {
    const res = await api.get('/chat/messages', {
      params: { sessionId, page: 1, size: 100 }
    })
    if (res.data.code === 0) {
      clearTypingTimers()
      messages.value = res.data.data.records || []
      sortMessagesChronological()
      // 滚动到底部
      await nextTick()
      scrollToBottom()
      // 标记为已读
      await api.post('/chat/read', null, { params: { sessionId } })
    }
  } catch (e) {
    console.error('加载消息失败:', e)
  } finally {
    messagesLoading.value = false
  }
}

function scrollToBottom() {
  if (messagesContainer.value) {
    const container = messagesContainer.value
    container.scrollTop = container.scrollHeight
  }
}

/** 按时间先后排序，避免乐观更新 messageId（过大）与库自增 id 混排导致 AI 回复跑到用户消息上面 */

/** 等待客服（AI）回复时的占位气泡超时清理 */
let customerPendingSafetyTimer = null

function clearCustomerPendingSafetyTimer() {
  if (customerPendingSafetyTimer != null) {
    clearTimeout(customerPendingSafetyTimer)
    customerPendingSafetyTimer = null
  }
}

function removeCustomerPendingPlaceholder() {
  clearCustomerPendingSafetyTimer()
  messages.value = messages.value.filter(
    (m) => !m._customerPending && !String(m.messageId).startsWith('customer-pending-')
  )
}

/** 用户向官方客服发消息后立刻展示「正在回复」占位，避免空白等待 */
function startCustomerPendingResponse(sessionId) {
  if (!currentSession.value || otherUserIdOf(currentSession.value) !== CUSTOMER_SERVICE_USER_ID) {
    return
  }
  removeCustomerPendingPlaceholder()
  messages.value.push({
    messageId: `customer-pending-${Date.now()}`,
    sessionId: sessionId ?? currentSessionId.value ?? null,
    senderId: CUSTOMER_SERVICE_USER_ID,
    receiverId: userId.value,
    content: '',
    _customerPending: true,
    createTime: new Date().toISOString()
  })
  sortMessagesChronological()
  nextTick(() => scrollToBottom())
  customerPendingSafetyTimer = setTimeout(() => {
    removeCustomerPendingPlaceholder()
    customerPendingSafetyTimer = null
  }, 90000)
}

function clearTypingTimers() {
  removeCustomerPendingPlaceholder()
}

function sortMessagesChronological() {
  messages.value.sort((a, b) => {
    const ta = new Date(a.createTime || 0).getTime()
    const tb = new Date(b.createTime || 0).getTime()
    if (ta !== tb) return ta - tb
    const na = typeof a.messageId === 'number' ? a.messageId : parseInt(String(a.messageId), 10)
    const nb = typeof b.messageId === 'number' ? b.messageId : parseInt(String(b.messageId), 10)
    if (!Number.isNaN(na) && !Number.isNaN(nb)) return na - nb
    return String(a.messageId).localeCompare(String(b.messageId))
  })
}

function selectSession(session) {
  showNotifications.value = false
  stopNotificationPolling()
  currentSession.value = session
  currentSessionId.value = session.sessionId
  loadMessages(session.sessionId)
  
  // 如果WebSocket未连接，确保轮询在运行
  if (!websocketService.isConnected() && !pollingTimer.value) {
    startPolling()
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !currentSession.value || sending.value) {
    return
  }

  try {
    const content = inputMessage.value.trim()
    const receiverId = currentSession.value?.otherUser?.userId || currentSession.value?.otherUserId
    const sessionId = currentSession.value?.sessionId

    if (!receiverId) {
      ElMessage.error('会话接收方信息缺失，请刷新页面后重试')
      return
    }

    sending.value = true
    // 检查WebSocket连接状态
    const wsConnected = websocketService.isConnected()
    
    if (wsConnected) {
      // 通过WebSocket发送消息
      const sent = websocketService.sendMessage(userId.value, receiverId, sessionId, content)
      
      if (sent) {
        // 立即添加到消息列表（乐观更新）
        const tempMessage = {
          messageId: `client-temp-${Date.now()}`,
          sessionId,
          senderId: userId.value,
          receiverId,
          content,
          messageType: 0,
          isRead: 0,
          createTime: new Date().toISOString()
        }
        messages.value.push(tempMessage)
        sortMessagesChronological()
        inputMessage.value = ''
        if (receiverId === CUSTOMER_SERVICE_USER_ID) {
          startCustomerPendingResponse(sessionId || currentSessionId.value)
        }
        
        await nextTick()
        scrollToBottom()
      } else {
        // WebSocket发送失败，改用HTTP API
        await sendMessageViaHttp(userId.value, receiverId, sessionId, content)
      }
    } else {
      // WebSocket未连接，使用HTTP API发送消息
      console.log('WebSocket未连接，使用HTTP API发送消息')
      await sendMessageViaHttp(userId.value, receiverId, sessionId, content)
    }
  } catch (e) {
    console.error('发送消息失败:', e)
    ElMessage.error('发送失败: ' + (e.response?.data?.message || e.message))
  } finally {
    sending.value = false
  }
}

// 通过HTTP API发送消息（备用方案）
async function sendMessageViaHttp(senderId, receiverId, sessionId, content) {
  try {
    // 使用后端API直接发送消息（使用URLSearchParams）
    const params = new URLSearchParams()
    params.append('receiverId', receiverId)
    if (sessionId) {
      params.append('sessionId', sessionId)
    }
    params.append('content', content)
    
    const res = await api.post('/chat/message', params, {
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded'
      }
    })
    
    if (res.data.code === 0) {
      // 从响应中获取sessionId（如果之前没有）
      const actualSessionId = res.data.data?.sessionId || sessionId
      
      // 更新当前会话的sessionId（如果之前没有）
      if (!currentSession.value.sessionId && actualSessionId) {
        currentSession.value.sessionId = actualSessionId
        currentSessionId.value = actualSessionId
      }
      
      // 添加消息到列表
      const message = {
        messageId: res.data.data?.messageId || Date.now(),
        sessionId: actualSessionId,
        senderId,
        receiverId,
        content,
        messageType: 0,
        isRead: 0,
        createTime: new Date().toISOString()
      }
      messages.value.push(message)
      sortMessagesChronological()
      inputMessage.value = ''
      if (receiverId === CUSTOMER_SERVICE_USER_ID) {
        startCustomerPendingResponse(actualSessionId)
      }
      
      await nextTick()
      scrollToBottom()
      
      // 重新加载会话列表以更新最后消息
      await loadSessionList()
    } else {
      throw new Error(res.data.message || '发送失败')
    }
  } catch (e) {
    console.error('HTTP发送消息失败:', e)
    throw e
  }
}

function handleWebSocketMessage(data) {
  console.log('收到WebSocket消息:', data)
  const sid = data.sessionId

  /** 智能客服流式：先占位再增量，最后替换为真实 messageId */
  if (data.type === 'ai_stream_start') {
    if (sid === currentSessionId.value && data.senderId === CUSTOMER_SERVICE_USER_ID) {
      removeCustomerPendingPlaceholder()
      messages.value.push({
        messageId: `stream-${data.streamId}`,
        streamId: data.streamId,
        sessionId: data.sessionId,
        senderId: data.senderId,
        receiverId: data.receiverId,
        content: '',
        _streaming: true,
        messageType: 0,
        isRead: 1,
        createTime: new Date(data.timestamp).toISOString()
      })
      sortMessagesChronological()
      nextTick(() => scrollToBottom())
    }
    return
  }

  if (data.type === 'ai_stream_delta') {
    if (sid === currentSessionId.value && data.senderId === CUSTOMER_SERVICE_USER_ID) {
      const idx = messages.value.findIndex(
        (m) => m.streamId === data.streamId || m.messageId === `stream-${data.streamId}`
      )
      if (idx >= 0) {
        messages.value[idx].content = data.content || ''
        nextTick(() => scrollToBottom())
      }
    }
    return
  }

  if (data.type === 'ai_stream_end') {
    if (sid === currentSessionId.value && data.senderId === CUSTOMER_SERVICE_USER_ID) {
      const idx = messages.value.findIndex(
        (m) => m.streamId === data.streamId || m.messageId === `stream-${data.streamId}`
      )
      const finalMsg = {
        messageId: data.messageId,
        sessionId: data.sessionId,
        senderId: data.senderId,
        receiverId: data.receiverId,
        content: data.content,
        messageType: 0,
        isRead: 1,
        createTime: new Date(data.timestamp).toISOString()
      }
      if (idx >= 0) {
        messages.value.splice(idx, 1, finalMsg)
      } else {
        removeCustomerPendingPlaceholder()
        if (!messages.value.some((m) => m.messageId === data.messageId)) {
          messages.value.push(finalMsg)
        }
      }
      sortMessagesChronological()
      nextTick(() => scrollToBottom())
    }
    loadSessionList()
    return
  }

  if (data.type === 'message') {
    // 如果是当前会话的消息，添加到消息列表
    if (data.sessionId === currentSessionId.value || 
        (currentSession.value && data.senderId === currentSession.value.otherUser?.userId)) {
      // 自己发出的消息回显：去掉对应的乐观占位，避免两条「你好」与 id 错乱
      if (
        userId.value != null &&
        data.senderId === userId.value &&
        data.sessionId === currentSessionId.value
      ) {
        messages.value = messages.value.filter(
          (m) =>
            !(
              String(m.messageId).startsWith('client-temp-') &&
              m.senderId === userId.value &&
              m.content === data.content
            )
        )
      }
      // 检查消息是否已存在（避免重复）
      const exists = messages.value.some(m => m.messageId === data.messageId)
      if (!exists) {
        if (
          data.senderId === CUSTOMER_SERVICE_USER_ID &&
          data.sessionId === currentSessionId.value
        ) {
          removeCustomerPendingPlaceholder()
        }
        const incoming = {
          messageId: data.messageId,
          sessionId: data.sessionId,
          senderId: data.senderId,
          receiverId: data.receiverId,
          content: data.content,
          messageType: 0,
          isRead: 1,
          createTime: new Date(data.timestamp).toISOString()
        }
        messages.value.push(incoming)
        sortMessagesChronological()
        nextTick(() => scrollToBottom())
      }
    }
    
    // 更新会话列表
    loadSessionList()
  }
}

onMounted(async () => {
  // 检查登录状态
  await userStore.checkSession()
  if (!userStore.isLoggedIn) {
    // 显示登录模态框
    userStore.openLoginModal('/chat')
    return
  }

  userId.value = userStore.userId
  
  // 加载会话列表
  await loadSessionList()
  
  // 加载未读通知数量
  await loadUnreadNotificationCount()
  
  // 如果路由中有userId参数，自动创建/选择会话
  const targetUserId = route.params.userId
  if (targetUserId) {
    const goodsId = route.query.goodsId ? parseInt(route.query.goodsId) : null
    await openChatWithUser(parseInt(targetUserId), goodsId)
  }
  
  // 连接WebSocket（持续尝试连接）
  console.log('🔌 开始连接WebSocket, userId:', userId.value)
  websocketService.connect(userId.value, handleWebSocketMessage, (error) => {
    console.error('❌ WebSocket连接错误:', error)
    // WebSocket连接失败，启动轮询，同时继续尝试重连
    startPolling()
  }).then(() => {
    console.log('✅ WebSocket连接成功!')
    console.log('连接状态:', websocketService.getConnectionStatus())
    // 连接成功后停止轮询
    stopPolling()
  }).catch((e) => {
    console.error('❌ WebSocket连接失败:', e)
    // 启动轮询作为备用方案，同时继续尝试重连（重连逻辑在websocket.js中）
    startPolling()
  })
  
  // 延迟检查，如果WebSocket未连接，启动轮询
  setTimeout(() => {
    const status = websocketService.getConnectionStatus()
    console.log('WebSocket连接状态检查:', status)
    if (!status.connected) {
      console.log('⚠️ WebSocket未连接，启动轮询机制（同时继续尝试重连）')
      startPolling()
    } else {
      console.log('✅ WebSocket已连接，无需轮询')
    }
  }, 2000)
})

// 启动轮询检查新消息
function startPolling() {
  if (pollingTimer.value) {
    return // 已经在轮询中
  }
  
  console.log('📡 启动轮询机制（WebSocket未连接时）')
  pollingTimer.value = setInterval(async () => {
    // 如果WebSocket已连接，停止轮询
    if (websocketService.isConnected()) {
      console.log('✅ WebSocket已连接，停止轮询')
      stopPolling()
      return
    }
    
    // 检查登录状态，如果未登录则停止轮询并跳转
    await userStore.checkSession()
    if (!userStore.isLoggedIn) {
      console.log('⚠️ 用户未登录，停止轮询并跳转')
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
    
    // 只检查新消息，不刷新整个页面
    if (currentSessionId.value) {
      await checkNewMessages()
    }
    
    // 更新会话列表（只更新数据，不刷新页面）
    try {
      const res = await api.get('/chat/sessions')
      if (res.data.code === 0) {
        // 只更新数据，不触发页面刷新
        sessionList.value = res.data.data || []
      } else if (res.data.code === 401) {
        // 未登录，停止轮询并跳转
        stopPolling()
        userStore.openLoginModal('/chat')
        return
      }
    } catch (e) {
      // 如果是401错误，停止轮询并跳转
      if (e.response?.status === 401) {
        stopPolling()
        userStore.openLoginModal('/chat')
        return
      }
      // 其他错误静默失败，不显示错误
      console.error('轮询更新会话列表失败:', e)
    }
  }, 5000) // 改为每5秒轮询一次，减少频率
}

// 停止轮询
function stopPolling() {
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value)
    pollingTimer.value = null
  }
}

// 检查新消息（只更新新消息，不刷新整个列表）
async function checkNewMessages() {
  if (!currentSessionId.value) return
  
  try {
    const res = await api.get('/chat/messages', {
      params: { sessionId: currentSessionId.value, page: 1, size: 100 }
    })
    
    if (res.data.code === 0) {
      const newMessages = res.data.data.records || []
      
      // 检查是否有新消息（通过比较messageId）
      const currentMessageIds = new Set(messages.value.map(m => m.messageId))
      
      // 只添加新消息，不替换整个列表
      let hasNewMessages = false
      newMessages.forEach(msg => {
        if (!currentMessageIds.has(msg.messageId)) {
          if (
            msg.senderId === CUSTOMER_SERVICE_USER_ID &&
            msg.sessionId === currentSessionId.value
          ) {
            removeCustomerPendingPlaceholder()
          }
          messages.value.push(msg)
          hasNewMessages = true
        }
      })
      if (hasNewMessages) {
        sortMessagesChronological()
      }
      
      // 如果有新消息，滚动到底部
      if (hasNewMessages) {
        await nextTick()
        scrollToBottom()
        console.log('📨 收到新消息（轮询）')
      }
    } else if (res.data.code === 401) {
      // 未登录，停止轮询并跳转
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
  } catch (e) {
    // 如果是401错误，停止轮询并跳转
    if (e.response?.status === 401) {
      stopPolling()
      userStore.openLoginModal('/chat')
      return
    }
    console.error('检查新消息失败:', e)
  }
}

async function openChatWithUser(otherUserId, goodsId) {
  try {
    console.log('打开聊天: otherUserId=', otherUserId, 'goodsId=', goodsId)
    // 创建或获取会话
    const res = await api.post('/chat/session', null, {
      params: { otherUserId, goodsId }
    })
    
    console.log('创建会话响应:', res.data)
    if (res.data.code === 0) {
      const sessionId = res.data.data.sessionId
      // 重新加载会话列表
      await loadSessionList()
      // 找到对应的会话并选中
      const session = sessionList.value.find(s => s.sessionId === sessionId)
      if (session) {
        selectSession(session)
      } else {
        ElMessage.warning('会话创建成功，但未找到会话信息')
      }
    } else {
      ElMessage.error(res.data.message || '创建会话失败')
    }
  } catch (e) {
    console.error('打开聊天失败:', e)
    ElMessage.error('打开聊天失败: ' + (e.response?.data?.message || e.message))
  }
}

watch(
  () => route.params.userId,
  async (newId, oldId) => {
    if (!userStore.isLoggedIn) return
    if (!newId) return
    if (newId === oldId) return
    const goodsId = route.query.goodsId ? parseInt(route.query.goodsId, 10) : null
    await openChatWithUser(parseInt(String(newId), 10), Number.isNaN(goodsId) ? null : goodsId)
  }
)

// 通知中心相关函数
async function showNotificationCenter() {
  showNotifications.value = true
  currentSession.value = null
  currentSessionId.value = null
  await loadNotifications()
  startNotificationPolling()
}

async function loadNotifications() {
  notificationsLoading.value = true
  try {
    const res = await api.get('/notification/list', {
      params: { page: 1, size: 50 }
    })
    if (res.data.code === 0) {
      notifications.value = res.data.data.notifications || []
      unreadNotificationCount.value = res.data.data.unreadCount || 0
    }
  } catch (e) {
    console.error('加载通知列表失败:', e)
  } finally {
    notificationsLoading.value = false
  }
}

async function loadUnreadNotificationCount() {
  try {
    const res = await api.get('/notification/unread-count')
    if (res.data.code === 0) {
      unreadNotificationCount.value = res.data.data || 0
    }
  } catch (e) {
    console.error('加载未读通知数量失败:', e)
  }
}

function handleNotificationClick(notification) {
  // 标记为已读
  if (!notification.isRead) {
    api.post('/notification/read', null, {
      params: { notificationId: notification.notificationId }
    }).then(() => {
      notification.isRead = true
      if (unreadNotificationCount.value > 0) {
        unreadNotificationCount.value--
      }
    }).catch(e => {
      console.error('标记通知已读失败:', e)
    })
  }
  
  // 根据通知类型跳转
  if (notification.actionUrl) {
    router.push(notification.actionUrl)
  } else if (notification.relatedType === 'order' && notification.relatedId) {
    // 如果是订单相关通知，跳转到订单详情页
    router.push(`/order/${notification.relatedId}`)
  }
}

/** 显式「去发货」链接：标记已读并跳转订单详情（卖家可点「确认发货」） */
async function goNotificationOrder(notification) {
  let url = notification.actionUrl
  if (!url && notification.relatedType === 'order' && notification.relatedId) {
    url = `/order/${notification.relatedId}`
  }
  if (!url) return
  if (!notification.isRead) {
    try {
      await api.post('/notification/read', null, {
        params: { notificationId: notification.notificationId }
      })
      notification.isRead = true
      if (unreadNotificationCount.value > 0) unreadNotificationCount.value--
    } catch (e) {
      console.error('标记通知已读失败:', e)
    }
  }
  showNotifications.value = false
  router.push(url)
}

async function markAllNotificationsRead() {
  try {
    const res = await api.post('/notification/read-all')
    if (res.data.code === 0) {
      ElMessage.success('全部标记已读成功')
      await loadNotifications()
      unreadNotificationCount.value = 0
    }
  } catch (e) {
    console.error('标记全部已读失败:', e)
    ElMessage.error('操作失败')
  }
}

function startNotificationPolling() {
  // 每10秒轮询一次未读通知数量
  if (notificationPollingTimer.value) {
    clearInterval(notificationPollingTimer.value)
  }
  notificationPollingTimer.value = setInterval(async () => {
    if (showNotifications.value) {
      await loadNotifications()
    } else {
      await loadUnreadNotificationCount()
    }
  }, 10000)
}

function stopNotificationPolling() {
  if (notificationPollingTimer.value) {
    clearInterval(notificationPollingTimer.value)
    notificationPollingTimer.value = null
  }
}

onUnmounted(() => {
  clearTypingTimers()
  stopPolling()
  stopNotificationPolling()
  websocketService.disconnect()
})

watch(() => userStore.userId, (newUserId) => {
  if (newUserId) {
    userId.value = newUserId
  }
})
</script>

<style scoped>
.chat-page {
  min-height: 100vh;
  background: #e8e8e8;
  box-sizing: border-box;
  /* 右侧留给悬浮按钮列（发闲置 / 消息 / 客服 / 抢券），避免与主窗重叠 */
  padding: 16px 100px 20px 20px;
}

@media (max-width: 900px) {
  .chat-page {
    padding-right: 16px;
  }
}

.chat-container {
  display: flex;
  width: 100%;
  max-width: min(1680px, calc(100vw - 40px - 88px));
  margin: 0 auto;
  height: calc(100vh - 92px);
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 28px rgba(0, 0, 0, 0.12);
}

.session-list {
  flex: 0 0 26%;
  width: 26%;
  min-width: 260px;
  max-width: 340px;
  border-right: 1px solid #eee;
  display: flex;
  flex-direction: column;
  background: #fafafa;
}

.session-header {
  padding: 16px 18px;
  border-bottom: 1px solid #eee;
  background: #fff;
}

.session-header h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: #333;
}

.session-items {
  flex: 1;
  overflow-y: auto;
}

.session-item {
  display: flex;
  padding: 14px 16px;
  cursor: pointer;
  border-bottom: 1px solid rgba(15, 23, 42, 0.04);
  transition: background 0.2s, box-shadow 0.2s;
}

.session-item:hover {
  background: rgba(255, 255, 255, 0.85);
}

.session-item.active {
  background: #f7f7f7;
  box-shadow: inset 3px 0 0 #ffd600;
}

.notification-center.active {
  background: #fffef0;
  border-left: 3px solid #ffd600;
}

.session-info {
  flex: 1;
  margin-left: 12px;
  overflow: hidden;
}

.session-name-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.session-name {
  font-weight: bold;
  font-size: 14px;
  color: #333;
}

.unread-badge {
  background: #ff4d4f;
  color: #fff;
  border-radius: 10px;
  padding: 2px 8px;
  font-size: 12px;
  min-width: 20px;
  text-align: center;
}

.session-last-message {
  font-size: 12px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 4px;
}

.session-time {
  font-size: 11px;
  color: #999;
}

.chat-window {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-placeholder {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; /* 确保flex子元素可以正确收缩 */
  overflow: hidden; /* 防止内容溢出 */
}

.chat-header {
  padding: 14px 18px;
  border-bottom: 1px solid #eee;
  display: flex;
  align-items: center;
  background: #fff;
}

.chat-header-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.chat-header-info :deep(.el-avatar) {
  border: 1px solid #eee;
}

.chat-header-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.chat-user-name {
  font-weight: 600;
  font-size: 16px;
  color: #333;
  line-height: 1.3;
}

.chat-user-sub {
  font-size: 12px;
  color: #999;
  font-weight: normal;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 16px 16px 12px;
  background: #f5f5f5;
  min-height: 0;
}

.messages-list {
  min-height: 100%;
  max-width: 100%;
  margin: 0;
}

.message-row {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  margin-bottom: 18px;
  width: 100%;
}

/* 己方：气泡在左、头像在最右侧（DOM 顺序为 气泡 → 头像，整行靠右） */
.message-row.from-me {
  justify-content: flex-end;
}

.msg-avatar {
  flex-shrink: 0;
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
}

.msg-avatar-me {
  border: 2px solid #fff;
}

.chat-input-toolbar .toolbar-icon-wrap[role='button'] {
  cursor: pointer;
}

.chat-input-toolbar .toolbar-icon-wrap[role='button']:hover {
  opacity: 0.85;
}

.toolbar-icon-disabled {
  opacity: 0.45;
  pointer-events: none;
}

.message-bubble-col {
  max-width: min(75%, 520px);
  min-width: 0;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 16px;
  word-wrap: break-word;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.06);
}

.message-bubble.bubble-me {
  background: #ffd600;
  color: #333;
  border-bottom-right-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06);
}

.message-bubble.bubble-me .message-time {
  color: rgba(0, 0, 0, 0.45);
}

.message-bubble.bubble-peer {
  background: #fff;
  color: #333;
  border: 1px solid #eee;
  border-bottom-left-radius: 4px;
}

.message-bubble.bubble-pending,
.message-row.message-pending-ai .bubble-pending {
  background: linear-gradient(135deg, #ffffff 0%, #f8fafc 100%);
  border: 1px solid rgba(148, 163, 184, 0.35);
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.07);
  animation: pending-bubble-in 0.35s ease-out;
}

@keyframes pending-bubble-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.customer-pending-inner {
  padding: 2px 0 4px;
  min-width: 200px;
}

.pending-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}

.pending-icon {
  color: #f59e0b;
  font-size: 14px;
  animation: pending-icon-pulse 1.2s ease-in-out infinite;
}

@keyframes pending-icon-pulse {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.65;
    transform: scale(1.08);
  }
}

.pending-hint {
  margin: 0 0 12px;
  font-size: 13px;
  line-height: 1.45;
  color: #64748b;
}

.pending-progress {
  height: 3px;
  border-radius: 8px;
  background: #e2e8f0;
  overflow: hidden;
  margin-bottom: 10px;
}

.pending-progress-bar {
  display: block;
  height: 100%;
  width: 35%;
  border-radius: 8px;
  background: linear-gradient(90deg, #38bdf8, #818cf8, #c084fc);
  animation: pending-progress-slide 1.6s ease-in-out infinite;
}

@keyframes pending-progress-slide {
  0% {
    transform: translateX(-100%);
    opacity: 0.65;
  }
  50% {
    opacity: 1;
  }
  100% {
    transform: translateX(280%);
    opacity: 0.65;
  }
}

.pending-dots {
  display: flex;
  gap: 6px;
  justify-content: center;
}

.pending-dots span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #94a3b8;
  animation: pending-dot-bounce 1.1s ease-in-out infinite;
}

.pending-dots span:nth-child(2) {
  animation-delay: 0.15s;
}

.pending-dots span:nth-child(3) {
  animation-delay: 0.3s;
}

@keyframes pending-dot-bounce {
  0%,
  100% {
    transform: translateY(0);
    opacity: 0.45;
  }
  50% {
    transform: translateY(-5px);
    opacity: 1;
  }
}

.message-text {
  font-size: 14px;
  line-height: 1.65;
  letter-spacing: 0.01em;
}

.message-time {
  font-size: 11px;
  margin-top: 8px;
  opacity: 0.75;
  letter-spacing: 0.02em;
}

.bubble-peer .message-time {
  color: #999;
}

.chat-input {
  padding: 0;
  border-top: 1px solid #eee;
  background: #fafafa;
  position: relative;
  z-index: 10;
  flex-shrink: 0;
}

.chat-input-panel {
  background: #fff;
  border-top: 1px solid #eee;
}

.chat-input-toolbar {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 8px 12px;
  border-bottom: 1px solid #f0f0f0;
  user-select: none;
  pointer-events: none;
  opacity: 0.85;
}

.toolbar-icon-wrap {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  color: #999;
  font-size: 18px;
}

.chat-input-inner {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 10px 12px 12px;
  background: #fff;
}

.chat-textarea-input {
  flex: 1;
  min-width: 0;
}

.chat-input :deep(.chat-textarea-input .el-textarea__inner) {
  resize: none;
  min-height: 72px !important;
  padding: 8px 4px;
  font-size: 14px;
  line-height: 1.55;
  border: none;
  box-shadow: none;
  background: transparent;
  color: #333;
}

.chat-input :deep(.chat-textarea-input .el-textarea__inner:focus) {
  box-shadow: none;
}

.chat-input :deep(.send-fab) {
  flex-shrink: 0;
  height: 38px;
  padding: 0 22px;
  font-weight: 600;
  font-size: 14px;
  color: #333 !important;
  background: #ffd600 !important;
  border: 1px solid #e6c200 !important;
  box-shadow: none;
}

.chat-input :deep(.send-fab:hover:not(:disabled)) {
  background: #f5d000 !important;
  border-color: #d4b000 !important;
}

.chat-input :deep(.send-fab:disabled) {
  opacity: 0.45;
  background: #eee !important;
  border-color: #ddd !important;
  color: #999 !important;
}

.input-hint {
  margin: 0;
  padding: 6px 14px 10px;
  font-size: 12px;
  color: #bbb;
  background: #fafafa;
  border-top: 1px solid #f0f0f0;
}

/* 通知中心样式 */
.notification-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.notification-header {
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notification-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.notifications-list {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.notification-item {
  padding: 15px;
  margin-bottom: 12px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  gap: 15px;
  background: #fff;
}

.notification-item:hover {
  border-color: #ffd600;
  box-shadow: 0 2px 8px rgba(255, 214, 0, 0.2);
}

.notification-item.unread {
  background: #fffef0;
  border-color: #ffd600;
}

.notification-icon {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fffef0;
  border-radius: 50%;
}

.notification-content-wrapper {
  flex: 1;
  min-width: 0;
}

.notification-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.notification-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.notification-action-row {
  margin-top: 8px;
}

.notification-action-row .el-button {
  padding: 0;
  font-weight: 600;
}

.notification-content-text {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin-bottom: 8px;
}

.notification-time {
  font-size: 12px;
  color: #999;
}
</style>

