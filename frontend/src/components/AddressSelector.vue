<template>
  <div class="address-selector">
    <div class="address-header">
      <h3>收货信息</h3>
      <el-button type="primary" size="small" @click="showAddDialog = true">
        <el-icon><Plus /></el-icon>
        添加新地址
      </el-button>
    </div>

    <!-- 地址列表 -->
    <div v-if="addresses.length > 0" class="address-list">
      <div
        v-for="address in addresses"
        :key="address.addressId"
        class="address-item"
        :class="{ active: selectedAddressId === address.addressId }"
        @click="selectAddress(address)"
      >
        <div class="address-content">
          <div class="address-info">
            <div class="receiver-name">
              {{ address.receiverName }}
              <el-tag v-if="address.isDefault" type="warning" size="small" style="margin-left: 8px;">默认</el-tag>
            </div>
            <div class="receiver-phone">{{ address.receiverPhone }}</div>
            <div class="receiver-address">{{ address.receiverAddress }}</div>
          </div>
          <div class="address-actions">
            <el-button
              text
              type="primary"
              size="small"
              @click.stop="editAddress(address)"
            >
              编辑
            </el-button>
            <el-button
              text
              type="danger"
              size="small"
              @click.stop="deleteAddress(address.addressId)"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 无地址提示 -->
    <el-empty v-else description="暂无收货地址，请添加" :image-size="100" />

    <!-- 手动填写表单（当没有选择地址时显示） -->
    <div v-if="addresses.length === 0 || useManualInput" class="manual-form">
      <el-form :model="manualForm" label-width="100px">
        <el-form-item label="收货人姓名" required>
          <el-input v-model="manualForm.receiverName" placeholder="请输入收货人姓名" class="login-input" />
        </el-form-item>
        <el-form-item label="收货人电话" required>
          <el-input v-model="manualForm.receiverPhone" placeholder="请输入收货人电话" class="login-input" />
        </el-form-item>
        <el-form-item label="收货地址" required>
          <el-input
            v-model="manualForm.receiverAddress"
            type="textarea"
            :rows="3"
            placeholder="请输入详细收货地址"
            class="login-input"
          />
        </el-form-item>
      </el-form>
    </div>

    <!-- 添加/编辑地址对话框 -->
    <el-dialog
      v-model="showAddDialog"
      :title="editingAddress ? '编辑地址' : '添加地址'"
      width="500px"
      @close="resetDialog"
    >
      <el-form :model="addressForm" label-width="100px">
        <el-form-item label="收货人姓名" required>
          <el-input v-model="addressForm.receiverName" placeholder="请输入收货人姓名" />
        </el-form-item>
        <el-form-item label="收货人电话" required>
          <el-input v-model="addressForm.receiverPhone" placeholder="请输入收货人电话" />
        </el-form-item>
        <el-form-item label="收货地址" required>
          <el-input
            v-model="addressForm.receiverAddress"
            type="textarea"
            :rows="3"
            placeholder="请输入详细收货地址"
          />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="addressForm.isDefault">设为默认地址</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="saveAddress" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '@/utils/api'

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({})
  }
})

const emit = defineEmits(['update:modelValue'])

const addresses = ref([])
const selectedAddressId = ref(null)
const useManualInput = ref(false)
const showAddDialog = ref(false)
const editingAddress = ref(null)
const saving = ref(false)

const addressForm = ref({
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  isDefault: false
})

const manualForm = ref({
  receiverName: '',
  receiverPhone: '',
  receiverAddress: ''
})

// 监听手动输入表单变化，同步到父组件
watch(manualForm, (newVal) => {
  if (useManualInput.value) {
    emit('update:modelValue', { ...newVal })
  }
}, { deep: true })

onMounted(async () => {
  await loadAddresses()
})

async function loadAddresses() {
  try {
    const res = await api.get('/address/list')
    if (res.data.code === 0) {
      addresses.value = res.data.data || []
      // 如果有默认地址，自动选择
      const defaultAddress = addresses.value.find(addr => addr.isDefault)
      if (defaultAddress) {
        selectAddress(defaultAddress)
      } else if (addresses.value.length > 0) {
        selectAddress(addresses.value[0])
      } else {
        useManualInput.value = true
      }
    }
  } catch (e) {
    console.error('加载地址列表失败:', e)
  }
}

function selectAddress(address) {
  selectedAddressId.value = address.addressId
  useManualInput.value = false
  emit('update:modelValue', {
    receiverName: address.receiverName,
    receiverPhone: address.receiverPhone,
    receiverAddress: address.receiverAddress
  })
}

function editAddress(address) {
  editingAddress.value = address
  addressForm.value = {
    receiverName: address.receiverName,
    receiverPhone: address.receiverPhone,
    receiverAddress: address.receiverAddress,
    isDefault: address.isDefault
  }
  showAddDialog.value = true
}

async function saveAddress() {
  if (!addressForm.value.receiverName || !addressForm.value.receiverName.trim()) {
    ElMessage.warning('请输入收货人姓名')
    return
  }
  if (!addressForm.value.receiverPhone || !addressForm.value.receiverPhone.trim()) {
    ElMessage.warning('请输入收货人电话')
    return
  }
  if (!addressForm.value.receiverAddress || !addressForm.value.receiverAddress.trim()) {
    ElMessage.warning('请输入收货地址')
    return
  }

  saving.value = true
  try {
    if (editingAddress.value) {
      // 更新地址
      const res = await api.post('/address/update', null, {
        params: {
          addressId: editingAddress.value.addressId,
          receiverName: addressForm.value.receiverName.trim(),
          receiverPhone: addressForm.value.receiverPhone.trim(),
          receiverAddress: addressForm.value.receiverAddress.trim(),
          isDefault: addressForm.value.isDefault
        }
      })
      if (res.data.code === 0) {
        ElMessage.success('更新地址成功')
        showAddDialog.value = false
        await loadAddresses()
      } else {
        ElMessage.error(res.data.message || '更新地址失败')
      }
    } else {
      // 添加地址
      const res = await api.post('/address/add', null, {
        params: {
          receiverName: addressForm.value.receiverName.trim(),
          receiverPhone: addressForm.value.receiverPhone.trim(),
          receiverAddress: addressForm.value.receiverAddress.trim(),
          isDefault: addressForm.value.isDefault
        }
      })
      if (res.data.code === 0) {
        ElMessage.success('添加地址成功')
        showAddDialog.value = false
        await loadAddresses()
        // 自动选择新添加的地址
        if (res.data.data && res.data.data.addressId) {
          const newAddress = addresses.value.find(addr => addr.addressId === res.data.data.addressId)
          if (newAddress) {
            selectAddress(newAddress)
          }
        }
      } else {
        ElMessage.error(res.data.message || '添加地址失败')
      }
    }
  } catch (e) {
    console.error('保存地址失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '保存地址失败')
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    saving.value = false
  }
}

async function deleteAddress(addressId) {
  try {
    await ElMessageBox.confirm('确定要删除这个地址吗？', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await api.post('/address/delete', null, {
      params: { addressId }
    })

    if (res.data.code === 0) {
      ElMessage.success('删除地址成功')
      await loadAddresses()
      // 如果删除的是当前选中的地址，清空选择
      if (selectedAddressId.value === addressId) {
        selectedAddressId.value = null
        useManualInput.value = true
        emit('update:modelValue', {
          receiverName: '',
          receiverPhone: '',
          receiverAddress: ''
        })
      }
    } else {
      ElMessage.error(res.data.message || '删除地址失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除地址失败:', e)
      if (e.response) {
        ElMessage.error(e.response.data?.message || '删除地址失败')
      } else {
        ElMessage.error('网络错误')
      }
    }
  }
}

function resetDialog() {
  editingAddress.value = null
  addressForm.value = {
    receiverName: '',
    receiverPhone: '',
    receiverAddress: '',
    isDefault: false
  }
}
</script>

<style scoped>
.address-selector {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.address-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.address-header h3 {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.address-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.address-item {
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  padding: 15px;
  cursor: pointer;
  transition: all 0.3s;
  background: #fff;
}

.address-item:hover {
  border-color: #ffd600;
  box-shadow: 0 2px 8px rgba(255, 214, 0, 0.2);
}

.address-item.active {
  border-color: #ffd600;
  background: #fffef0;
  box-shadow: 0 2px 8px rgba(255, 214, 0, 0.3);
}

.address-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.address-info {
  flex: 1;
}

.receiver-name {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
}

.receiver-phone {
  font-size: 14px;
  color: #666;
  margin-bottom: 6px;
}

.receiver-address {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
}

.address-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.manual-form {
  margin-top: 20px;
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .address-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .address-content {
    flex-direction: column;
    gap: 10px;
  }

  .address-actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>

