<template>
  <div class="publish-page">
    <Header />
    <FloatingActions />
    <div class="container">
      <el-card>
        <template #header>
          <span>发布商品</span>
        </template>
        <el-form :model="form" label-width="100px">
          <el-form-item label="商品标题" required>
            <el-input v-model="form.title" placeholder="请输入商品标题" />
          </el-form-item>
          <el-form-item label="商品分类" required>
            <el-select v-model="form.categoryId" placeholder="请选择分类">
              <el-option label="书籍教材" :value="1" />
              <el-option label="电子产品" :value="2" />
              <el-option label="生活用品" :value="3" />
              <el-option label="美妆护肤" :value="4" />
              <el-option label="运动器材" :value="5" />
              <el-option label="其他物品" :value="6" />
            </el-select>
          </el-form-item>
          <el-form-item label="商品描述" required>
            <el-input v-model="form.description" type="textarea" :rows="5" placeholder="请输入商品描述" />
          </el-form-item>
          <el-form-item label="价格" required>
            <el-input-number v-model="form.price" :min="0" :precision="2" />
          </el-form-item>
          <el-form-item label="原价（可选）">
            <el-input-number v-model="form.originalPrice" :min="0" :precision="2" />
          </el-form-item>
          <el-form-item label="商品图片">
            <el-upload
              v-model:file-list="fileList"
              action="#"
              list-type="picture-card"
              :auto-upload="false"
              :limit="5"
              :on-exceed="handleExceed"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSubmit" :loading="loading">发布商品</el-button>
            <el-button @click="$router.push('/')">取消</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import Header from '@/components/Header.vue'
import FloatingActions from '@/components/FloatingActions.vue'
import api from '@/utils/api'

const router = useRouter()
const loading = ref(false)
const fileList = ref([])
const form = ref({
  title: '',
  categoryId: null,
  description: '',
  price: 0,
  originalPrice: null
})

function handleExceed() {
  ElMessage.warning('最多上传5张图片')
}

async function handleSubmit() {
  if (!form.value.title || !form.value.categoryId || !form.value.description || !form.value.price) {
    ElMessage.warning('请填写完整信息')
    return
  }
  loading.value = true
  try {
    // 后端为 @RequestBody PublishGoodsRequest，必须为 application/json（用表单会 415）
    const body = {
      title: form.value.title,
      categoryId: Number(form.value.categoryId),
      description: form.value.description,
      price: Number(form.value.price)
    }
    if (form.value.originalPrice != null && form.value.originalPrice !== '') {
      body.originalPrice = Number(form.value.originalPrice)
    }
    const res = await api.post('/goods/publish', body)
    console.log('发布商品响应:', res.data)
    if (res.data.code === 0) {
      const goodsId = res.data.data.goodsId
      console.log('========== 开始上传图片 ==========')
      console.log('商品ID:', goodsId)
      console.log('文件列表长度:', fileList.value.length)
      console.log('文件列表:', fileList.value)
      
      if (fileList.value.length > 0) {
        const imgFormData = new FormData()
        imgFormData.append('goodsId', goodsId)
        
        let validFileCount = 0
        // 遍历文件列表，尝试多种方式获取File对象
        for (let index = 0; index < fileList.value.length; index++) {
          const file = fileList.value[index]
          console.log(`文件 ${index + 1}:`, file)
          
          // 尝试多种方式获取File对象
          let fileObj = null
          
          // 方式1: 检查file.raw
          if (file && file.raw) {
            console.log(`  - file.raw存在:`, file.raw)
            if (file.raw instanceof File) {
              fileObj = file.raw
              console.log(`  使用 file.raw`)
            }
          }
          
          // 方式2: 检查file.rawFile
          if (!fileObj && file && file.rawFile) {
            console.log(`  - file.rawFile存在:`, file.rawFile)
            if (file.rawFile instanceof File) {
              fileObj = file.rawFile
              console.log(`  使用 file.rawFile`)
            }
          }
          
          // 方式3: 检查file本身
          if (!fileObj && file instanceof File) {
            fileObj = file
            console.log(`  使用 file 本身`)
          }
          
          // 方式4: 如果是UploadFile对象，尝试从其他属性获取
          if (!fileObj && file) {
            // 打印所有属性以便调试
            console.log(`  - file的所有属性:`, Object.keys(file))
            for (const key in file) {
              if (file[key] instanceof File) {
                fileObj = file[key]
                console.log(`  从属性 ${key} 找到File对象`)
                break
              }
            }
          }
          
          if (!fileObj) {
            console.error(`  文件 ${index + 1} 无法获取File对象`)
            console.error(`  文件对象类型:`, typeof file)
            console.error(`  文件对象构造函数:`, file?.constructor?.name)
            // 尝试打印对象结构（但File对象可能无法JSON化）
            try {
              console.error(`  文件对象结构:`, JSON.stringify(file, null, 2))
            } catch (e) {
              console.error(`  无法序列化文件对象:`, e.message)
            }
          }
          
          if (fileObj instanceof File) {
            console.log(`  文件名称: ${fileObj.name}, 大小: ${fileObj.size} bytes, 类型: ${fileObj.type}`)
            imgFormData.append('files', fileObj)
            validFileCount++
          } else {
            console.warn(`  文件 ${index + 1} 格式不正确，跳过`)
          }
        }
        
        console.log(`有效文件数量: ${validFileCount}`)
        
        if (validFileCount === 0) {
          console.error('没有有效的文件对象，无法上传')
          ElMessage.warning('图片上传失败：无法获取文件对象')
        } else {
          try {
            console.log('发送上传请求...')
            const uploadRes = await api.post('/goods/upload-images', imgFormData, {
              headers: { 'Content-Type': 'multipart/form-data' }
            })
            console.log('图片上传响应:', uploadRes.data)
            if (uploadRes.data.code === 0) {
              console.log('图片上传成功')
            } else {
              console.error('图片上传失败:', uploadRes.data.message)
              ElMessage.warning('图片上传失败: ' + (uploadRes.data.message || '未知错误'))
            }
          } catch (uploadError) {
            console.error('图片上传请求失败:', uploadError)
            ElMessage.error('图片上传失败: ' + (uploadError.response?.data?.message || uploadError.message || '网络错误'))
          }
        }
      } else {
        console.log('没有选择图片，跳过上传')
      }
      console.log('========== 图片上传完成 ==========')
      ElMessage.success('发布成功，等待审核')
      router.push('/')
    } else {
      ElMessage.error(res.data.message || '发布失败，请检查分类/登录状态')
    }
  } catch (e) {
    console.error('发布失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '发布失败')
    } else {
      ElMessage.error('网络错误，请检查后端服务是否启动')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.publish-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.container {
  max-width: 800px;
  margin: 20px auto;
  padding: 20px;
}
</style>

