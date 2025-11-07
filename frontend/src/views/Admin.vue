<template>
  <div class="admin-page">
    <Header />
    <div class="container">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="待审核商品" name="pending">
          <el-table :data="pendingGoods" v-loading="loading">
            <el-table-column prop="goodsId" label="ID" width="80" />
            <el-table-column prop="title" label="标题" />
            <el-table-column prop="price" label="价格" />
            <el-table-column prop="createTime" label="发布时间" />
            <el-table-column label="操作" width="200">
              <template #default="{ row }">
                <el-button size="small" type="success" @click="approve(row.goodsId)">通过</el-button>
                <el-button size="small" type="danger" @click="reject(row.goodsId)">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="商品管理" name="goods">
          <el-table :data="allGoods" v-loading="goodsLoading">
            <el-table-column prop="goodsId" label="ID" width="80" />
            <el-table-column prop="title" label="标题" />
            <el-table-column prop="price" label="价格" width="100" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发布时间" width="180" />
            <el-table-column label="操作" width="250">
              <template #default="{ row }">
                <el-button size="small" @click="viewDetail(row.goodsId)">查看</el-button>
                <el-button size="small" type="primary" @click="editGoods(row)">编辑</el-button>
                <el-button size="small" type="danger" v-if="row.status === 1" @click="offShelf(row.goodsId)">下架</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination
            v-model:current-page="goodsPage"
            :page-size="goodsSize"
            :total="goodsTotal"
            layout="prev, pager, next"
            @current-change="loadAllGoods"
            style="margin-top: 20px; text-align: center;"
          />
        </el-tab-pane>
        <el-tab-pane label="用户管理" name="users">
          <el-table :data="users" v-loading="userLoading">
            <el-table-column prop="userId" label="ID" />
            <el-table-column prop="phone" label="手机号" />
            <el-table-column prop="nickname" label="昵称" />
            <el-table-column prop="status" label="状态">
              <template #default="{ row }">
                {{ row.status === 1 ? '正常' : '禁用' }}
              </template>
            </el-table-column>
            <el-table-column label="操作">
              <template #default="{ row }">
                <el-button size="small" type="danger" v-if="row.status === 1" @click="disableUser(row.userId)">禁用</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="数据统计" name="stats">
          <el-form :inline="true">
            <el-form-item label="开始日期">
              <el-date-picker v-model="startDate" type="date" />
            </el-form-item>
            <el-form-item label="结束日期">
              <el-date-picker v-model="endDate" type="date" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="loadStats">查询</el-button>
            </el-form-item>
          </el-form>
          <div v-if="stats" class="stats">
            <el-card>
              <div>完成交易数：{{ stats.completedTrades }}</div>
              <div>商品总数：{{ stats.goodsTotal }}</div>
              <div>用户总数：{{ stats.usersTotal }}</div>
            </el-card>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 编辑商品对话框 -->
    <el-dialog v-model="editDialogVisible" title="编辑商品" width="600px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="商品标题" required>
          <el-input v-model="editForm.title" placeholder="请输入商品标题" />
        </el-form-item>
        <el-form-item label="商品分类" required>
          <el-select v-model="editForm.categoryId" placeholder="请选择分类">
            <el-option label="书籍教材" :value="1" />
            <el-option label="电子产品" :value="2" />
            <el-option label="生活用品" :value="3" />
            <el-option label="美妆护肤" :value="4" />
            <el-option label="运动器材" :value="5" />
            <el-option label="其他物品" :value="6" />
          </el-select>
        </el-form-item>
        <el-form-item label="商品描述" required>
          <el-input v-model="editForm.description" type="textarea" :rows="5" placeholder="请输入商品描述" />
        </el-form-item>
        <el-form-item label="价格" required>
          <el-input-number v-model="editForm.price" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="原价（可选）">
          <el-input-number v-model="editForm.originalPrice" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="商品图片">
          <div style="margin-bottom: 10px;">
            <div v-if="editImages.length > 0" style="display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 10px;">
              <div v-for="img in editImages" :key="img.imageId" style="position: relative; width: 100px; height: 100px;">
                <el-image
                  :src="getImageUrl(img.imageUrl)"
                  fit="cover"
                  style="width: 100%; height: 100%; border-radius: 4px;"
                />
                <el-button
                  type="danger"
                  size="small"
                  :icon="Delete"
                  circle
                  style="position: absolute; top: -5px; right: -5px;"
                  @click="deleteImage(img.imageId)"
                />
              </div>
            </div>
            <el-upload
              v-model:file-list="editFileList"
              action="#"
              list-type="picture-card"
              :auto-upload="false"
              :limit="10"
              :on-exceed="handleExceed"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="closeEditDialog">取消</el-button>
        <el-button type="primary" @click="saveGoods" :loading="imageUploading">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import Header from '@/components/Header.vue'
import api from '@/utils/api'

const activeTab = ref('pending')
const loading = ref(false)
const userLoading = ref(false)
const goodsLoading = ref(false)
const pendingGoods = ref([])
const allGoods = ref([])
const users = ref([])
const stats = ref(null)
const startDate = ref(new Date(Date.now() - 30 * 24 * 60 * 60 * 1000))
const endDate = ref(new Date())
const goodsPage = ref(1)
const goodsSize = ref(10)
const goodsTotal = ref(0)

// 编辑商品对话框
const editDialogVisible = ref(false)
const editForm = ref({
  goodsId: null,
  title: '',
  description: '',
  price: 0,
  originalPrice: null,
  categoryId: null
})
const editImages = ref([]) // 编辑时的商品图片列表
const editFileList = ref([]) // 新上传的图片文件列表
const imageUploading = ref(false)

const categoryMap = {
  1: '书籍教材',
  2: '电子产品',
  3: '生活用品',
  4: '美妆护肤',
  5: '运动器材',
  6: '其他物品'
}

function getStatusText(status) {
  const statusMap = {
    0: '待审核',
    1: '在售',
    2: '已下架',
    3: '已下架',
    4: '已驳回'
  }
  return statusMap[status] || '未知'
}

function getStatusType(status) {
  const typeMap = {
    0: 'warning',
    1: 'success',
    2: 'info',
    3: 'info',
    4: 'danger'
  }
  return typeMap[status] || ''
}

async function loadPendingGoods() {
  loading.value = true
  try {
    console.log('========== 加载待审核商品 ==========')
    const res = await api.get('/admin/goods/pending', { params: { page: 1, size: 100 } })
    console.log('响应数据:', JSON.stringify(res.data, null, 2))
    if (res.data.code === 0) {
      pendingGoods.value = res.data.data.records || []
      console.log('待审核商品数量:', pendingGoods.value.length)
      if (pendingGoods.value.length === 0) {
        console.log('当前没有待审核的商品')
      }
    } else {
      console.error('获取待审核商品失败:', res.data.message)
      // 403错误由路由守卫处理，不需要重复提示
      if (res.data.code !== 403) {
        ElMessage.error(res.data.message || '获取待审核商品失败')
      }
    }
  } catch (e) {
    console.error('加载待审核商品错误:', e)
    if (e.response) {
      console.error('响应状态:', e.response.status)
      console.error('响应数据:', e.response.data)
      // 403错误由路由守卫处理，不需要重复提示
      if (e.response.status !== 403) {
        ElMessage.error(e.response.data?.message || '加载失败')
      }
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    loading.value = false
  }
}

async function approve(id) {
  try {
    const res = await api.post(`/admin/goods/${id}/approve`)
    if (res.data.code === 0) {
      ElMessage.success('审核通过')
      loadPendingGoods()
    }
  } catch (e) {
    console.error(e)
  }
}

async function reject(id) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回商品')
    if (value) {
      const res = await api.post(`/admin/goods/${id}/reject?reason=${encodeURIComponent(value)}`)
      if (res.data.code === 0) {
        ElMessage.success('已驳回')
        loadPendingGoods()
      } else {
        ElMessage.error(res.data.message || '驳回失败')
      }
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error(e)
      ElMessage.error('驳回失败')
    }
  }
}

async function loadUsers() {
  userLoading.value = true
  try {
    const res = await api.get('/admin/users', { params: { page: 1, size: 100 } })
    if (res.data.code === 0) {
      users.value = res.data.data.records || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    userLoading.value = false
  }
}

async function disableUser(id) {
  try {
    await ElMessageBox.confirm('确定要禁用该用户吗？', '提示', { type: 'warning' })
    const res = await api.post(`/admin/users/${id}/disable`)
    if (res.data.code === 0) {
      ElMessage.success('已禁用')
      loadUsers()
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

async function loadStats() {
  try {
    const res = await api.get('/admin/stats', {
      params: {
        start: startDate.value.toISOString().split('T')[0],
        end: endDate.value.toISOString().split('T')[0]
      }
    })
    if (res.data.code === 0) {
      stats.value = res.data.data
    }
  } catch (e) {
    console.error(e)
  }
}

async function loadAllGoods() {
  goodsLoading.value = true
  try {
    console.log('========== 加载所有商品 ==========')
    console.log('页码:', goodsPage.value, '每页数量:', goodsSize.value)
    const res = await api.get('/admin/goods/all', { params: { page: goodsPage.value, size: goodsSize.value } })
    console.log('响应数据:', JSON.stringify(res.data, null, 2))
    if (res.data.code === 0) {
      allGoods.value = res.data.data.records || []
      goodsTotal.value = res.data.data.total || 0
      console.log('商品数量:', allGoods.value.length, '总数:', goodsTotal.value)
      if (allGoods.value.length === 0) {
        console.log('当前没有商品数据')
      }
    } else {
      console.error('获取商品列表失败:', res.data.message)
      ElMessage.error(res.data.message || '获取商品列表失败')
    }
  } catch (e) {
    console.error('加载商品列表错误:', e)
    if (e.response) {
      console.error('响应状态:', e.response.status)
      console.error('响应数据:', e.response.data)
      ElMessage.error(e.response.data?.message || '加载失败')
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    goodsLoading.value = false
    console.log('========== 加载完成 ==========')
  }
}

function viewDetail(goodsId) {
  window.open(`/goods/${goodsId}`, '_blank')
}

async function editGoods(row) {
  editForm.value = {
    goodsId: row.goodsId,
    title: row.title,
    description: row.description,
    price: row.price,
    originalPrice: row.originalPrice || null,
    categoryId: row.categoryId
  }
  editFileList.value = []
  // 加载商品图片
  await loadGoodsImages(row.goodsId)
  editDialogVisible.value = true
}

async function loadGoodsImages(goodsId) {
  try {
    const res = await api.get(`/goods/${goodsId}`)
    if (res.data.code === 0) {
      editImages.value = res.data.data.images || []
    }
  } catch (e) {
    console.error('加载商品图片失败:', e)
  }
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

function handleExceed() {
  ElMessage.warning('最多上传10张图片')
}

function closeEditDialog() {
  editDialogVisible.value = false
  editFileList.value = []
  editImages.value = []
}

async function deleteImage(imageId) {
  try {
    await ElMessageBox.confirm('确定要删除这张图片吗？', '提示', { type: 'warning' })
    const res = await api.delete(`/admin/goods/images/${imageId}`)
    if (res.data.code === 0) {
      ElMessage.success('删除成功')
      // 从列表中移除
      editImages.value = editImages.value.filter(img => img.imageId !== imageId)
    } else {
      ElMessage.error(res.data.message || '删除失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error(e)
      if (e.response) {
        ElMessage.error(e.response.data?.message || '删除失败')
      } else {
        ElMessage.error('网络错误')
      }
    }
  }
}

async function saveGoods() {
  if (!editForm.value.title || !editForm.value.description || !editForm.value.price || !editForm.value.categoryId) {
    ElMessage.warning('请填写完整信息')
    return
  }
  try {
    // 先保存商品基本信息
    const params = new URLSearchParams()
    params.append('title', editForm.value.title)
    params.append('description', editForm.value.description)
    params.append('price', editForm.value.price)
    if (editForm.value.originalPrice) {
      params.append('originalPrice', editForm.value.originalPrice)
    }
    params.append('categoryId', editForm.value.categoryId)
    
    const res = await api.put(`/admin/goods/${editForm.value.goodsId}`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    if (res.data.code === 0) {
      // 如果有新上传的图片，上传图片
      if (editFileList.value.length > 0) {
        imageUploading.value = true
        try {
          const imgFormData = new FormData()
          imgFormData.append('goodsId', editForm.value.goodsId)
          
          let validFileCount = 0
          for (let index = 0; index < editFileList.value.length; index++) {
            const file = editFileList.value[index]
            let fileObj = null
            if (file && file.raw instanceof File) {
              fileObj = file.raw
            } else if (file && file.rawFile instanceof File) {
              fileObj = file.rawFile
            } else if (file instanceof File) {
              fileObj = file
            }
            
            if (fileObj instanceof File) {
              imgFormData.append('files', fileObj)
              validFileCount++
            }
          }
          
          if (validFileCount > 0) {
            const uploadRes = await api.post('/goods/upload-images', imgFormData, {
              headers: { 'Content-Type': 'multipart/form-data' }
            })
            if (uploadRes.data.code === 0) {
              console.log('图片上传成功')
            } else {
              ElMessage.warning('商品信息已保存，但图片上传失败: ' + (uploadRes.data.message || '未知错误'))
            }
          }
        } catch (uploadError) {
          console.error('图片上传失败:', uploadError)
          ElMessage.warning('商品信息已保存，但图片上传失败')
        } finally {
          imageUploading.value = false
        }
      }
      
      ElMessage.success('修改成功')
      closeEditDialog()
      loadAllGoods()
      loadPendingGoods()
    } else {
      ElMessage.error(res.data.message || '修改失败')
    }
  } catch (e) {
    console.error(e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '修改失败')
    } else {
      ElMessage.error('网络错误')
    }
  }
}

async function offShelf(id) {
  try {
    await ElMessageBox.confirm('确定要下架该商品吗？', '提示', { type: 'warning' })
    const { value } = await ElMessageBox.prompt('请输入下架原因（可选）', '下架商品', { 
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputType: 'textarea'
    }).catch(() => ({ value: '' }))
    
    const reason = value || ''
    const res = await api.post(`/admin/goods/${id}/offshelf${reason ? '?reason=' + encodeURIComponent(reason) : ''}`)
    if (res.data.code === 0) {
      ElMessage.success('已下架')
      loadAllGoods()
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error(e)
    }
  }
}

function handleTabChange(tabName) {
  if (tabName === 'goods') {
    // 切换到商品管理标签页时加载数据
    loadAllGoods()
  } else if (tabName === 'pending') {
    // 切换到待审核商品标签页时加载数据
    loadPendingGoods()
  } else if (tabName === 'users') {
    // 切换到用户管理标签页时加载数据
    loadUsers()
  }
}

onMounted(() => {
  loadPendingGoods()
  loadUsers()
  loadStats()
})
</script>

<style scoped>
.admin-page {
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

.stats {
  margin-top: 20px;
}
</style>

