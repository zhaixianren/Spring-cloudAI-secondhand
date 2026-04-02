<template>
  <div class="profile-page">
    <Header />
    <div class="container">
      <el-card>
        <template #header>
          <span>个人中心</span>
        </template>
        <el-tabs v-model="activeTab" @tab-change="handleTabChange">
          <el-tab-pane label="基本信息" name="info">
            <el-form :model="profile" label-width="100px">
              <el-form-item label="手机号">
                <el-input v-model="profile.phone" disabled />
              </el-form-item>
              <el-form-item label="昵称">
                <el-input v-model="profile.nickname" />
              </el-form-item>
              <el-form-item label="头像">
                <div style="display: flex; align-items: center; gap: 20px;">
                  <el-avatar :src="getAvatarUrl(profile.avatarUrl)" :size="80" />
                  <div>
                    <el-upload
                      :action="'#'"
                      :auto-upload="true"
                      :http-request="uploadAvatar"
                      :show-file-list="false"
                      accept="image/jpeg,image/jpg,image/png,image/gif"
                    >
                      <el-button type="primary">上传头像</el-button>
                    </el-upload>
                    <div style="margin-top: 10px; color: #666; font-size: 12px;">
                      或输入头像URL：
                      <el-input v-model="profile.avatarUrl" size="small" style="width: 300px; margin-top: 5px;" placeholder="输入头像URL" />
                    </div>
                  </div>
                </div>
              </el-form-item>
              <el-form-item label="地址">
                <el-input v-model="profile.address" type="textarea" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleUpdate" :loading="loading">保存</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>
          <el-tab-pane label="我的收藏" name="collects">
            <el-table :data="collectList" v-loading="collectLoading">
              <el-table-column prop="goodsId" label="商品ID" width="100" />
              <el-table-column prop="title" label="商品标题" />
              <el-table-column prop="price" label="价格" width="120">
                <template #default="{ row }">¥{{ row.price }}</template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'info'">
                    {{ row.status === 1 ? '在售' : '已下架' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="collectTime" label="收藏时间" width="180">
                <template #default="{ row }">
                  {{ formatDate(row.collectTime) }}
                </template>
              </el-table-column>
              <el-table-column label="操作" width="150">
                <template #default="{ row }">
                  <el-button size="small" @click="goToGoodsDetail(row.goodsId)">查看</el-button>
                  <el-button size="small" type="danger" @click="removeCollect(row.collectId, row.goodsId)">取消收藏</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-model:current-page="collectPage"
              :page-size="collectSize"
              :total="collectTotal"
              @current-change="loadCollects"
              class="pagination"
            />
          </el-tab-pane>
          <el-tab-pane label="我的关注" name="following">
            <el-table :data="followingList" v-loading="followingLoading" :empty-text="followingList.length === 0 ? '暂无关注' : ''">
              <el-table-column prop="userId" label="用户ID" width="100" />
              <el-table-column label="头像" width="90">
                <template #default="{ row }">
                  <el-avatar :src="getAvatarUrl(row.avatarUrl)" :size="36" />
                </template>
              </el-table-column>
              <el-table-column prop="nickname" label="昵称" />
              <el-table-column prop="address" label="地址" />
              <el-table-column prop="followTime" label="关注时间" width="180">
                <template #default="{ row }">{{ formatDate(row.followTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="200">
                <template #default="{ row }">
                  <el-button size="small" @click="goToShop(row.userId)">进入店铺</el-button>
                  <el-button size="small" type="danger" @click="unfollowUser(row.userId)">取消关注</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-model:current-page="followingPage"
              :page-size="followingSize"
              :total="followingTotal"
              @current-change="loadMyFollowing"
              class="pagination"
            />
          </el-tab-pane>
          <el-tab-pane label="我的粉丝" name="followers">
            <el-table :data="followerList" v-loading="followerLoading" :empty-text="followerList.length === 0 ? '暂无粉丝' : ''">
              <el-table-column prop="userId" label="用户ID" width="100" />
              <el-table-column label="头像" width="90">
                <template #default="{ row }">
                  <el-avatar :src="getAvatarUrl(row.avatarUrl)" :size="36" />
                </template>
              </el-table-column>
              <el-table-column prop="nickname" label="昵称" />
              <el-table-column prop="address" label="地址" />
              <el-table-column prop="followTime" label="关注时间" width="180">
                <template #default="{ row }">{{ formatDate(row.followTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="180">
                <template #default="{ row }">
                  <el-button size="small" @click="goToShop(row.userId)">进入店铺</el-button>
                  <el-button
                    size="small"
                    type="primary"
                    :disabled="row.isFollowing"
                    @click="followUser(row.userId)"
                  >
                    {{ row.isFollowing ? '已关注' : '回关' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-model:current-page="followerPage"
              :page-size="followerSize"
              :total="followerTotal"
              @current-change="loadMyFollowers"
              class="pagination"
            />
          </el-tab-pane>
          <el-tab-pane label="我的订单" name="orders">
            <div style="margin-bottom: 15px;">
              <el-button @click="$router.push('/order')" type="primary">查看全部订单</el-button>
            </div>
            <el-empty description="点击上方按钮查看全部订单" />
          </el-tab-pane>
          <el-tab-pane label="交易记录" name="trades">
            <el-table :data="tradeList" v-loading="tradeLoading" :empty-text="tradeList.length === 0 ? '暂无交易记录' : ''">
              <el-table-column prop="orderNo" label="订单号" width="180" />
              <el-table-column prop="goodsTitle" label="商品名称" />
              <el-table-column prop="tradePrice" label="交易价格" width="120">
                <template #default="{ row }">¥{{ row.tradePrice }}</template>
              </el-table-column>
              <el-table-column prop="role" label="角色" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.role === 'buyer' ? 'success' : 'primary'" size="small">
                    {{ row.role === 'buyer' ? '买家' : '卖家' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="tradeStatus" label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="getOrderStatusType(row.tradeStatus)" size="small">
                    {{ getOrderStatusText(row.tradeStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createTime" label="创建时间" width="180">
                <template #default="{ row }">
                  {{ formatDate(row.createTime) }}
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120">
                <template #default="{ row }">
                  <el-button size="small" @click="goToOrderDetail(row.orderId)">查看详情</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-model:current-page="tradePage"
              :page-size="tradeSize"
              :total="tradeTotal"
              @current-change="loadTrades"
              class="pagination"
            />
          </el-tab-pane>
          <el-tab-pane label="信用分" name="credit">
            <div class="credit-info" v-if="credit">
              <div class="credit-header">
                <div class="credit-score">当前信用分：{{ credit.creditScore }}</div>
                <el-tag :type="getCreditTagType(credit.creditLevel)" size="large" class="credit-level-tag">
                  {{ credit.creditLevel || '好' }}
                </el-tag>
              </div>
              <div class="credit-stats">
                <div class="stat-item">
                  <span class="stat-label">完成率：</span>
                  <span class="stat-value">{{ formatNumber(credit.completionRate) }}%</span>
                </div>
                <div class="stat-item">
                  <span class="stat-label">纠纷率：</span>
                  <span class="stat-value">{{ formatNumber(credit.disputeRate) }}%</span>
                </div>
                <div class="stat-item" v-if="credit.averageRating !== null && credit.averageRating !== undefined">
                  <span class="stat-label">平均评分：</span>
                  <span class="stat-value">
                    <el-rate 
                      :model-value="credit.averageRating" 
                      disabled 
                      show-score 
                      :max="5"
                      score-template="{value} 星"
                      size="small"
                    />
                  </span>
                </div>
              </div>
            </div>
            <div class="credit-logs-section">
              <h3>信用分变动记录</h3>
              <el-table :data="creditLogs" v-loading="creditLoading" :empty-text="creditLogs.length === 0 ? '暂无记录' : ''">
                <el-table-column prop="reason" label="原因" />
                <el-table-column prop="scoreChange" label="变化" width="120">
                  <template #default="{ row }">
                    <span :style="{ color: row.scoreChange > 0 ? 'green' : 'red', fontWeight: 'bold' }">
                      {{ row.scoreChange > 0 ? '+' : '' }}{{ row.scoreChange }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column prop="createTime" label="时间" width="180">
                  <template #default="{ row }">
                    {{ formatDate(row.createTime) }}
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Header from '@/components/Header.vue'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatarUrl'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const activeTab = ref('info')
const loading = ref(false)
const tradeLoading = ref(false)
const creditLoading = ref(false)
const collectLoading = ref(false)
const profile = ref({})
const tradeList = ref([])
const tradePage = ref(1)
const tradeSize = ref(10)
const tradeTotal = ref(0)
const credit = ref(null)
const creditLogs = ref([])
const collectList = ref([])
const collectPage = ref(1)
const collectSize = ref(10)
const collectTotal = ref(0)
const followingLoading = ref(false)
const followingList = ref([])
const followingPage = ref(1)
const followingSize = ref(10)
const followingTotal = ref(0)
const followerLoading = ref(false)
const followerList = ref([])
const followerPage = ref(1)
const followerSize = ref(10)
const followerTotal = ref(0)

async function loadProfile() {
  try {
    const res = await api.get('/user/profile')
    if (res.data.code === 0) {
      profile.value = res.data.data
      const au = res.data.data?.avatarUrl
      if (au != null && au !== '') userStore.avatarUrl = au
    }
  } catch (e) {
    console.error(e)
  }
}

async function handleUpdate() {
  loading.value = true
  try {
    const params = new URLSearchParams()
    if (profile.value.nickname) params.append('nickname', profile.value.nickname)
    if (profile.value.avatarUrl) params.append('avatarUrl', profile.value.avatarUrl)
    if (profile.value.address) params.append('address', profile.value.address)
    const res = await api.post('/user/profile', params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    if (res.data.code === 0) {
      ElMessage.success('更新成功')
      if (profile.value.avatarUrl) userStore.avatarUrl = profile.value.avatarUrl
    }
  } catch (e) {
    console.error('更新失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '更新失败')
    } else {
      ElMessage.error('网络错误，请检查后端服务是否启动')
    }
  } finally {
    loading.value = false
  }
}

async function loadTrades() {
  tradeLoading.value = true
  try {
    const res = await api.get('/user/trades', {
      params: { page: tradePage.value, size: tradeSize.value }
    })
    if (res.data.code === 0) {
      tradeList.value = res.data.data.records || []
      tradeTotal.value = res.data.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    tradeLoading.value = false
  }
}

async function loadCredit() {
  creditLoading.value = true
  try {
    const res1 = await api.get('/credit/me')
    if (res1.data.code === 0) {
      credit.value = res1.data.data
    }
    const res2 = await api.get('/credit/me/logs', {
      params: { page: 1, size: 20 }
    })
    if (res2.data.code === 0) {
      creditLogs.value = res2.data.data.records || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    creditLoading.value = false
  }
}

const router = useRouter()

function getStatusText(status) {
  const map = { 0: '待付款', 1: '已付款', 2: '已发货', 3: '已收货', 4: '已完成', 5: '已取消' }
  return map[status] || '未知'
}

function getOrderStatusText(status) {
  const s = Number(status)
  const map = { 
    0: '待付款', 
    1: '待发货', 
    2: '待收货', 
    3: '已完成', 
    4: '已取消' 
  }
  return map[s] || '未知'
}

function getOrderStatusType(status) {
  const s = Number(status)
  const map = { 
    0: 'info', 
    1: 'warning', 
    2: 'primary', 
    3: 'success', 
    4: 'danger' 
  }
  return map[s] || 'info'
}

function getCreditTagType(level) {
  if (level === '极好') return 'success'
  if (level === '好') return 'primary'
  return 'info'
}

function formatNumber(value) {
  if (value === null || value === undefined) return '0'
  if (typeof value === 'number') {
    return value.toFixed(2)
  }
  return value
}

function goToOrderDetail(orderId) {
  router.push(`/order/${orderId}`)
}

function getAvatarUrl(url) {
  return resolveAvatarUrl(url)
}

async function uploadAvatar(options) {
  const formData = new FormData()
  formData.append('file', options.file)
  
  try {
    const res = await api.post('/user/avatar/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 0) {
      profile.value.avatarUrl = res.data.data
      userStore.avatarUrl = res.data.data
      ElMessage.success('头像上传成功')
      // 重新加载资料
      await loadProfile()
    } else {
      ElMessage.error(res.data.message || '上传失败')
    }
  } catch (e) {
    console.error('上传头像失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '上传失败')
    } else {
      ElMessage.error('网络错误')
    }
  }
}

async function loadCollects() {
  collectLoading.value = true
  try {
    const res = await api.get('/collect/my', { params: { page: collectPage.value, size: collectSize.value } })
    if (res.data.code === 0) {
      collectList.value = res.data.data.records || []
      collectTotal.value = res.data.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    collectLoading.value = false
  }
}

async function loadMyFollowing() {
  followingLoading.value = true
  try {
    const res = await api.get('/follow/my/following', {
      params: { page: followingPage.value, size: followingSize.value }
    })
    if (res.data.code === 0) {
      followingList.value = res.data.data.records || []
      followingTotal.value = res.data.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    followingLoading.value = false
  }
}

async function loadMyFollowers() {
  followerLoading.value = true
  try {
    const res = await api.get('/follow/my/followers', {
      params: { page: followerPage.value, size: followerSize.value }
    })
    if (res.data.code === 0) {
      const records = res.data.data.records || []
      const checks = await Promise.all(
        records.map(item => api.get(`/follow/user/${item.userId}/check`).catch(() => ({ data: { code: -1, data: false } })))
      )
      followerList.value = records.map((item, idx) => ({
        ...item,
        isFollowing: checks[idx]?.data?.code === 0 && Boolean(checks[idx]?.data?.data)
      }))
      followerTotal.value = res.data.data.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    followerLoading.value = false
  }
}

async function unfollowUser(userId) {
  try {
    const res = await api.delete(`/follow/user/${userId}`)
    if (res.data.code === 0 && res.data.data === true) {
      ElMessage.success('已取消关注')
      await loadMyFollowing()
      await loadMyFollowers()
    } else {
      ElMessage.error(res.data.message || '取消关注失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(e.response?.data?.message || '取消关注失败')
  }
}

async function followUser(userId) {
  try {
    const res = await api.post(`/follow/user/${userId}`)
    if (res.data.code === 0 && res.data.data === true) {
      ElMessage.success('回关成功')
      await loadMyFollowing()
      await loadMyFollowers()
    } else {
      ElMessage.error(res.data.message || '回关失败')
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(e.response?.data?.message || '回关失败')
  }
}

function goToShop(userId) {
  router.push(`/shop/${userId}`)
}

function goToGoodsDetail(goodsId) {
  router.push(`/goods/${goodsId}`)
}

async function removeCollect(collectId, goodsId) {
  try {
    const res = await api.delete(`/collect/goods/${goodsId}`)
    if (res.data.code === 0) {
      ElMessage.success('已取消收藏')
      loadCollects()
    } else {
      ElMessage.error(res.data.message || '取消收藏失败')
    }
  } catch (e) {
    console.error(e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '取消收藏失败')
    } else {
      ElMessage.error('网络错误')
    }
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

function handleTabChange(tabName) {
  if (tabName === 'collects') {
    loadCollects()
  } else if (tabName === 'following') {
    loadMyFollowing()
  } else if (tabName === 'followers') {
    loadMyFollowers()
  } else if (tabName === 'trades') {
    loadTrades()
  } else if (tabName === 'credit') {
    loadCredit()
  }
}

onMounted(() => {
  loadProfile()
  loadTrades()
  loadCredit()
})
</script>

<style scoped>
.profile-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 1000px;
  margin: 20px auto;
  padding: 20px;
}

.credit-info {
  margin-bottom: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.credit-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 2px solid #e0e0e0;
}

.credit-score {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
}

.credit-level-tag {
  font-size: 16px;
  padding: 8px 16px;
}

.credit-stats {
  display: flex;
  gap: 30px;
  flex-wrap: wrap;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

.stat-value {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.credit-logs-section {
  margin-top: 20px;
}

.credit-logs-section h3 {
  margin-bottom: 15px;
  font-size: 18px;
  color: #333;
}

.pagination {
  margin-top: 20px;
  text-align: center;
}
</style>

