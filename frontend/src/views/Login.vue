<template>
  <div class="login-page">
    <el-card class="login-card">
      <template #header>
        <div class="card-header">
          <span>登录 / 注册</span>
        </div>
      </template>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="登录" name="login">
          <el-radio-group v-model="loginType" style="margin-bottom: 20px;">
            <el-radio label="password">密码登录</el-radio>
            <el-radio label="code">验证码登录</el-radio>
          </el-radio-group>
          <el-form :model="loginForm" @submit.prevent="handleLogin">
            <el-form-item label="手机号">
              <el-input v-model="loginForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item label="密码" v-if="loginType === 'password'">
              <el-input 
                v-model="loginForm.password" 
                :type="showPassword ? 'text' : 'password'" 
                placeholder="请输入密码"
              >
                <template #suffix>
                  <el-icon @click="showPassword = !showPassword" style="cursor: pointer;">
                    <component :is="showPassword ? 'View' : 'Hide'" />
                  </el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="验证码" v-if="loginType === 'code'">
              <div style="display: flex; gap: 10px;">
                <el-input v-model="loginForm.code" placeholder="请输入验证码" style="flex: 1;" />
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
          <el-form :model="registerForm">
            <el-form-item label="手机号">
              <div style="display: flex; gap: 10px;">
                <el-input v-model="registerForm.phone" placeholder="请输入手机号" style="flex: 1;" />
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
              <el-input v-model="registerForm.verificationCode" placeholder="请输入验证码" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input 
                v-model="registerForm.password" 
                :type="showRegisterPassword ? 'text' : 'password'" 
                placeholder="请输入密码"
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
              >
                <template #suffix>
                  <el-icon @click="showRegisterPasswordConfirm = !showRegisterPasswordConfirm" style="cursor: pointer;">
                    <component :is="showRegisterPasswordConfirm ? 'View' : 'Hide'" />
                  </el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="昵称">
              <el-input v-model="registerForm.nickname" placeholder="请输入昵称（可选，不填将自动生成）" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleRegister" :loading="loading" style="width: 100%">注册</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, Hide } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import api from '@/utils/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const activeTab = ref('login')
const loading = ref(false)
const loginType = ref('password') // 'password' 或 'code'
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

async function handleLogin() {
  console.log('========== 开始登录 ==========')
  console.log('登录方式:', loginType.value)
  console.log('手机号:', loginForm.value.phone)
  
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
    
    console.log('发送登录请求:', url, params.toString())
    
    const res = await api.post(url, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    })
    
    console.log('========== 收到响应 ==========')
    console.log('完整响应:', JSON.stringify(res.data, null, 2))
    
    if (res.data.code === 0) {
      console.log('登录成功，用户数据:', res.data.data)
      userStore.login(res.data.data)
      ElMessage.success('登录成功')
      const redirect = route.query.redirect || '/'
      router.push(redirect)
    } else {
      console.error('登录失败:', res.data.message)
      ElMessage.error(res.data.message || '登录失败')
    }
  } catch (e) {
    console.error('========== 登录错误 ==========')
    console.error('错误对象:', e)
    if (e.response) {
      console.error('响应状态:', e.response.status)
      console.error('响应数据:', e.response.data)
      ElMessage.error(e.response.data?.message || '登录失败')
    } else if (e.request) {
      console.error('请求已发送但无响应')
      ElMessage.error('无法连接到服务器，请确认后端服务已启动')
    } else {
      console.error('请求配置错误:', e.message)
      ElMessage.error('请求错误: ' + e.message)
    }
  } finally {
    loading.value = false
    console.log('========== 登录完成 ==========')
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
      // 开始倒计时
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
      // 清空注册表单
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
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f5f5;
}

.login-card {
  width: 400px;
}
</style>

