<template>
  <el-dialog
    v-model="visible"
    title="登录 / 注册"
    width="520px"
    :close-on-click-modal="true"
    :close-on-press-escape="true"
    :show-close="true"
    :center="true"
    class="login-modal"
    @close="handleClose"
  >
    <el-tabs v-model="activeTab">
      <el-tab-pane label="登录" name="login">
        <el-radio-group v-model="loginType" style="margin-bottom: 20px;">
          <el-radio label="password">密码登录</el-radio>
          <el-radio label="code">验证码登录</el-radio>
        </el-radio-group>
        <el-form :model="loginForm" @submit.prevent="handleLogin" class="login-form">
          <el-form-item label="手机号">
            <el-input v-model="loginForm.phone" placeholder="请输入手机号" class="login-input" />
          </el-form-item>
          <el-form-item label="密码" v-if="loginType === 'password'">
            <el-input 
              v-model="loginForm.password" 
              :type="showPassword ? 'text' : 'password'" 
              placeholder="请输入密码"
              class="login-input"
            >
              <template #suffix>
                <el-icon @click="showPassword = !showPassword" style="cursor: pointer;">
                  <component :is="showPassword ? 'View' : 'Hide'" />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="验证码" v-if="loginType === 'code'">
            <div style="display: flex; gap: 10px; width: 100%;">
              <el-input v-model="loginForm.code" placeholder="请输入验证码" class="login-input" style="flex: 1;" />
              <el-button 
                @click="sendLoginCode" 
                :disabled="codeCountdown > 0"
                :loading="sendingCode"
              >
                {{ codeCountdown > 0 ? `${codeCountdown}秒` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleLogin" :loading="loading" style="width: 100%">登录</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="注册" name="register">
        <el-form :model="registerForm" class="login-form">
          <el-form-item label="手机号">
            <div style="display: flex; gap: 10px; width: 100%;">
              <el-input v-model="registerForm.phone" placeholder="请输入手机号" class="login-input" style="flex: 1;" />
              <el-button 
                @click="sendRegisterCode" 
                :disabled="codeCountdown > 0"
                :loading="sendingCode"
              >
                {{ codeCountdown > 0 ? `${codeCountdown}秒` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>
          <el-form-item label="验证码">
            <el-input v-model="registerForm.verificationCode" placeholder="请输入验证码" class="login-input" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input 
              v-model="registerForm.password" 
              :type="showRegisterPassword ? 'text' : 'password'" 
              placeholder="请输入密码"
              class="login-input"
            >
              <template #suffix>
                <el-icon @click="showRegisterPassword = !showRegisterPassword" style="cursor: pointer;">
                  <component :is="showRegisterPassword ? 'View' : 'Hide'" />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="确认密码">
            <el-input 
              v-model="registerForm.passwordConfirm" 
              :type="showRegisterPasswordConfirm ? 'text' : 'password'" 
              placeholder="请再次输入密码"
              class="login-input"
            >
              <template #suffix>
                <el-icon @click="showRegisterPasswordConfirm = !showRegisterPasswordConfirm" style="cursor: pointer;">
                  <component :is="showRegisterPasswordConfirm ? 'View' : 'Hide'" />
                </el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="registerForm.nickname" placeholder="请输入昵称（可选，不填将自动生成）" class="login-input" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleRegister" :loading="loading" style="width: 100%">注册</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'close'])

const router = useRouter()
const userStore = useUserStore()
const activeTab = ref('login')
const loading = ref(false)
const loginType = ref('password')
const showPassword = ref(false)
const showRegisterPassword = ref(false)
const showRegisterPasswordConfirm = ref(false)
const codeCountdown = ref(0)
const sendingCode = ref(false)

const loginForm = ref({ phone: '', password: '', code: '' })
const registerForm = ref({ 
  phone: '', 
  password: '', 
  passwordConfirm: '',
  verificationCode: '',
  nickname: '' 
})

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

function handleClose() {
  emit('close')
}

async function handleLogin() {
  if (!loginForm.value.phone) {
    ElMessage.warning('请输入手机号')
    return
  }
  
  if (loginType.value === 'password') {
    if (!loginForm.value.password) {
      ElMessage.warning('请输入密码')
      return
    }
  } else {
    if (!loginForm.value.code) {
      ElMessage.warning('请输入验证码')
      return
    }
  }
  
  loading.value = true
  try {
    const params = new URLSearchParams()
    params.append('phone', loginForm.value.phone)
    
    let url = '/auth/login'
    if (loginType.value === 'code') {
      url = '/auth/login-by-code'
      params.append('verificationCode', loginForm.value.code)
    } else {
      params.append('password', loginForm.value.password)
    }
    
    const res = await api.post(url, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    
    if (res.data.code === 0) {
      userStore.login(res.data.data)
      ElMessage.success('登录成功')
      // 关闭模态框
      visible.value = false
      // 清空表单
      loginForm.value = { phone: '', password: '', code: '' }
      // 如果有重定向路径，执行跳转
      if (userStore.redirectPath) {
        const redirect = userStore.redirectPath
        userStore.redirectPath = null
        router.push(redirect)
      }
    } else {
      ElMessage.error(res.data.message || '登录失败')
    }
  } catch (e) {
    console.error('登录错误:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '登录失败')
    } else if (e.request) {
      ElMessage.error('无法连接到服务器，请确认后端服务已启动')
    } else {
      ElMessage.error('请求错误: ' + e.message)
    }
  } finally {
    loading.value = false
  }
}

async function sendLoginCode() {
  if (!loginForm.value.phone) {
    ElMessage.warning('请先输入手机号')
    return
  }
  await sendCode(loginForm.value.phone)
}

async function sendRegisterCode() {
  if (!registerForm.value.phone) {
    ElMessage.warning('请先输入手机号')
    return
  }
  await sendCode(registerForm.value.phone)
}

async function sendCode(phone) {
  sendingCode.value = true
  try {
    const params = new URLSearchParams()
    params.append('phone', phone)
    const res = await api.post('/auth/send-code', params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    if (res.data.code === 0) {
      ElMessage.success('验证码已发送，请查看后端控制台')
      codeCountdown.value = 60
      const timer = setInterval(() => {
        codeCountdown.value--
        if (codeCountdown.value <= 0) {
          clearInterval(timer)
        }
      }, 1000)
    } else {
      ElMessage.error(res.data.message || '发送验证码失败')
    }
  } catch (e) {
    console.error('发送验证码失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '发送验证码失败')
    } else {
      ElMessage.error('网络错误')
    }
  } finally {
    sendingCode.value = false
  }
}

async function handleRegister() {
  if (!registerForm.value.phone) {
    ElMessage.warning('请输入手机号')
    return
  }
  if (!registerForm.value.verificationCode) {
    ElMessage.warning('请输入验证码')
    return
  }
  if (!registerForm.value.password) {
    ElMessage.warning('请输入密码')
    return
  }
  if (!registerForm.value.passwordConfirm) {
    ElMessage.warning('请确认密码')
    return
  }
  if (registerForm.value.password !== registerForm.value.passwordConfirm) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  
  loading.value = true
  try {
    const params = new URLSearchParams()
    params.append('phone', registerForm.value.phone)
    params.append('password', registerForm.value.password)
    params.append('passwordConfirm', registerForm.value.passwordConfirm)
    params.append('verificationCode', registerForm.value.verificationCode)
    if (registerForm.value.nickname && registerForm.value.nickname.trim()) {
      params.append('nickname', registerForm.value.nickname.trim())
    }
    
    const res = await api.post('/auth/register', params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    
    if (res.data.code === 0) {
      ElMessage.success('注册成功，请登录')
      activeTab.value = 'login'
      loginForm.value.phone = registerForm.value.phone
      registerForm.value = {
        phone: '',
        password: '',
        passwordConfirm: '',
        verificationCode: '',
        nickname: ''
      }
    } else {
      ElMessage.error(res.data.message || '注册失败')
    }
  } catch (e) {
    console.error('注册失败:', e)
    if (e.response) {
      ElMessage.error(e.response.data?.message || '注册失败')
    } else {
      ElMessage.error('网络错误，请检查后端服务是否启动')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* 遮罩层样式 */
.login-modal :deep(.el-overlay) {
  background-color: rgba(0, 0, 0, 0.5);
}

.login-modal :deep(.el-dialog) {
  border-radius: 20px;
  margin-top: 8vh !important;
  margin-bottom: 8vh;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
  display: flex;
  flex-direction: column;
}

.login-modal :deep(.el-dialog__body) {
  flex: 1;
  overflow: auto;
}

.login-modal :deep(.el-dialog__header) {
  padding: 24px 24px 16px;
  border-bottom: 1px solid #f0f0f0;
  background: linear-gradient(to bottom, #fff, #fafafa);
  border-radius: 20px 20px 0 0;
}

.login-modal :deep(.el-dialog__title) {
  font-size: 20px;
  font-weight: 600;
  color: #333;
}

.login-modal :deep(.el-dialog__headerbtn) {
  top: 20px;
  right: 20px;
  width: 32px;
  height: 32px;
}

.login-modal :deep(.el-dialog__close) {
  font-size: 20px;
  color: #666;
}

.login-modal :deep(.el-dialog__close:hover) {
  color: #333;
}

.login-modal :deep(.el-dialog__body) {
  padding: 24px 32px;
  background: #fff;
}

.login-modal :deep(.el-tabs) {
  border-radius: 8px;
}

.login-modal :deep(.el-tabs__header) {
  margin: 0 0 20px 0;
}

.login-modal :deep(.el-tabs__nav-wrap::after) {
  background-color: #f0f0f0;
}

.login-modal :deep(.el-tabs__item) {
  font-size: 16px;
  padding: 0 24px;
  height: 48px;
  line-height: 48px;
  color: #666;
  font-weight: 500;
}

.login-modal :deep(.el-tabs__item.is-active) {
  color: #ffd600;
  font-weight: 600;
}

.login-modal :deep(.el-tabs__active-bar) {
  background-color: #ffd600;
  height: 3px;
}

.login-modal :deep(.el-tabs__content) {
  padding-top: 10px;
}

.login-modal :deep(.el-radio-group) {
  width: 100%;
  display: flex;
  gap: 20px;
  justify-content: center;
  padding: 12px 0;
  background: #f8f8f8;
  border-radius: 8px;
  margin-bottom: 24px;
}

.login-modal :deep(.el-radio) {
  margin-right: 0;
}

.login-modal :deep(.el-radio__input.is-checked .el-radio__inner) {
  background-color: #ffd600;
  border-color: #ffd600;
}

.login-modal :deep(.el-radio__label) {
  color: #333;
  font-weight: 500;
}

.login-modal :deep(.login-form) {
  width: 100%;
}

.login-modal :deep(.login-form .el-form-item) {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
}

.login-modal :deep(.login-form .el-form-item__label) {
  font-weight: 500;
  color: #333;
  font-size: 14px;
  width: 80px !important;
  text-align: left;
  flex-shrink: 0;
  margin-right: 0;
  padding-right: 12px;
}

.login-modal :deep(.login-form .el-form-item__content) {
  flex: 1;
  margin-left: 0 !important;
  min-width: 0;
  width: 100%;
}

.login-modal :deep(.login-input) {
  width: 100% !important;
  display: block;
}

.login-modal :deep(.login-input .el-input) {
  width: 100% !important;
}

.login-modal :deep(.login-input .el-input__wrapper) {
  border-radius: 12px;
  box-shadow: 0 0 0 1px #e0e0e0 inset;
  transition: all 0.3s;
  height: 48px;
  padding-left: 16px;
  padding-right: 16px;
  width: 100% !important;
  max-width: 100% !important;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  position: relative;
}

.login-modal :deep(.login-input .el-input__inner) {
  width: 100% !important;
  height: 48px;
  line-height: 48px;
  font-size: 15px;
  flex: 1;
  min-width: 0;
  padding-right: 0;
}

.login-modal :deep(.login-input .el-input__suffix) {
  right: 16px;
  position: absolute;
  flex-shrink: 0;
  width: auto;
}

.login-modal :deep(.login-input .el-input__suffix-inner) {
  display: flex;
  align-items: center;
}

.login-modal :deep(.login-input .el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #ffd600 inset;
}

.login-modal :deep(.login-input.is-focus .el-input__wrapper) {
  box-shadow: 0 0 0 2px #ffd600 inset;
}

.login-modal :deep(.el-button--primary) {
  background: #ffd600;
  border-color: #ffd600;
  color: #000;
  font-weight: 600;
  font-size: 16px;
  height: 50px;
  border-radius: 12px;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(255, 214, 0, 0.3);
  width: 100%;
  margin-top: 8px;
}

.login-modal :deep(.el-button--primary:hover) {
  background: #ffed4e;
  border-color: #ffed4e;
  box-shadow: 0 4px 12px rgba(255, 214, 0, 0.4);
  transform: translateY(-1px);
}

.login-modal :deep(.el-button--primary:active) {
  transform: translateY(0);
  box-shadow: 0 2px 6px rgba(255, 214, 0, 0.3);
}

.login-modal :deep(.el-button:not(.el-button--primary)) {
  border-radius: 12px;
  transition: all 0.3s;
  height: 48px;
  padding: 0 20px;
}

.login-modal :deep(.el-button:not(.el-button--primary):hover) {
  border-color: #ffd600;
  color: #ffd600;
  background: rgba(255, 214, 0, 0.1);
}

/* 移动端适配 */
@media (max-width: 768px) {
  .login-modal :deep(.el-dialog) {
    width: 90% !important;
    margin: 5vh auto !important;
    border-radius: 12px;
  }
  
  .login-modal :deep(.el-dialog__header) {
    padding: 20px 20px 12px;
    border-radius: 12px 12px 0 0;
  }
  
  .login-modal :deep(.el-dialog__body) {
    padding: 20px;
  }
  
  .login-modal :deep(.el-tabs__item) {
    font-size: 14px;
    padding: 0 16px;
    height: 44px;
    line-height: 44px;
  }
  
  .login-modal :deep(.el-button--primary) {
    height: 44px;
    font-size: 15px;
  }
}
</style>

