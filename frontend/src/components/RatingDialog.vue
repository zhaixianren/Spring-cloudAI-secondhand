<template>
  <el-dialog
    v-model="visible"
    title="商品评价"
    width="500px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
    :center="true"
    class="rating-dialog"
  >
    <div class="rating-content">
      <div class="rating-title">请为本次交易进行评价</div>
      
      <div class="rating-stars">
        <el-rate
          v-model="rating"
          :max="5"
          :colors="['#99A9BF', '#F7BA2A', '#FF9900']"
          show-score
          score-template="{value} 星"
          size="large"
        />
      </div>
      
      <div class="rating-comment">
        <el-input
          v-model="comment"
          type="textarea"
          :rows="4"
          placeholder="选填，说说你的使用体验..."
          maxlength="500"
          show-word-limit
          class="login-input"
        />
      </div>
    </div>
    
    <template #footer>
      <el-button @click="handleSubmit" type="primary" :loading="submitting" class="submit-btn">
        提交评价
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  orderId: {
    type: Number,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'rated'])

const visible = ref(false)
const rating = ref(5)
const comment = ref('')
const submitting = ref(false)

watch(() => props.modelValue, (newVal) => {
  visible.value = newVal
  if (newVal) {
    // 重置表单
    rating.value = 5
    comment.value = ''
  }
})

watch(visible, (newVal) => {
  emit('update:modelValue', newVal)
})

async function handleSubmit() {
  if (!props.orderId) {
    ElMessage.error('订单ID不存在')
    return
  }
  
  if (rating.value < 1 || rating.value > 5) {
    ElMessage.warning('请选择评分')
    return
  }
  
  submitting.value = true
  try {
    const res = await api.post('/rating/create', null, {
      params: {
        orderId: props.orderId,
        rating: rating.value,
        comment: comment.value ? comment.value.trim() : ''
      }
    })
    
    if (res.data.code === 0) {
      ElMessage.success('评价成功！')
      emit('rated')
      visible.value = false
    } else {
      ElMessage.error(res.data.message || '评价失败')
    }
  } catch (e) {
    console.error('提交评价失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '评价失败')
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.rating-dialog :deep(.el-dialog) {
  border-radius: 20px;
}

.rating-dialog :deep(.el-dialog__header) {
  padding: 24px 24px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: linear-gradient(to bottom, #fff, #fafafa);
  border-radius: 20px 20px 0 0;
}

.rating-dialog :deep(.el-dialog__title) {
  font-size: 20px;
  font-weight: 600;
  color: #333;
}

.rating-dialog :deep(.el-dialog__body) {
  padding: 24px 32px;
}

.rating-content {
  padding: 10px 0;
}

.rating-title {
  font-size: 16px;
  font-weight: 500;
  color: #333;
  margin-bottom: 20px;
  text-align: center;
}

.rating-stars {
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
  padding: 20px 0;
}

.rating-comment {
  margin-bottom: 10px;
}

.submit-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 12px;
  background: #ffd600;
  border-color: #ffd600;
  color: #000;
}

.submit-btn:hover {
  background: #ffed4e;
  border-color: #ffed4e;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .rating-dialog :deep(.el-dialog) {
    width: 90% !important;
    margin: 5vh auto !important;
  }
  
  .rating-dialog :deep(.el-dialog__body) {
    padding: 20px;
  }
}
</style>

