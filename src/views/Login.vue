<template>
  <div class="login-page">
    <!-- 系统加载动画 -->
    <Transition name="loading-fade">
      <div v-if="isLoading" class="loading-overlay">
        <div class="loading-content">
          <div class="loading-spinner">
            <div class="spinner-ring"></div>
            <div class="spinner-ring delay-1"></div>
            <div class="spinner-ring delay-2"></div>
          </div>
          <div class="loading-text">系统初始化中...</div>
          <div class="loading-progress">
            <div class="progress-bar" :style="{ width: loadingProgress + '%' }"></div>
          </div>
        </div>
      </div>
    </Transition>

    <!-- 主内容区 -->
    <div class="main-content">
      <!-- 欢迎页 -->
      <div v-if="showWelcome && !isLoading" key="welcome" class="welcome-screen">
        <div class="welcome-bg">
          <div class="bg-grid"></div>
          <div class="bg-glow glow-1"></div>
          <div class="bg-glow glow-2"></div>
        </div>

        <div class="welcome-content">
          <div class="brand">
            <div class="logo-wrap">
              <svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
                <rect width="48" height="48" rx="14" fill="url(#logoGrad)"/>
                <path d="M16 30V18l8-6 8 6v12H28v-7a2 2 0 00-4 0v7h-8z" fill="#fff"/>
                <defs>
                  <linearGradient id="logoGrad" x1="0" y1="0" x2="48" y2="48">
                    <stop stop-color="#3b82f6"/>
                    <stop offset="1" stop-color="#6366f1"/>
                  </linearGradient>
                </defs>
              </svg>
            </div>
            <h1 class="brand-title">企协 OfficeHub</h1>
            <p class="brand-subtitle">OfficeHub · Smart Collaboration</p>
          </div>

          <div class="features">
            <span class="feature-tag"><i class="dot dot-blue"></i>智能工单流转</span>
            <span class="feature-tag"><i class="dot dot-purple"></i>多角色权限管理</span>
            <span class="feature-tag"><i class="dot dot-cyan"></i>实时数据统计</span>
          </div>

          <button class="enter-btn" @click="goToLogin">
            <span>进入系统</span>
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none">
              <path d="M4 10h12m0 0l-4-4m4 4l-4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </button>

          <p class="footer-text">Version 2.0.0</p>
        </div>
      </div>

      <!-- 登录表单页 -->
      <div v-else-if="!showWelcome && !isLoading" key="login" class="login-screen">
        <div class="login-bg">
          <div class="bg-grid"></div>
          <div class="bg-glow glow-1"></div>
        </div>

        <div class="login-content">
          <button class="back-btn" @click="goToWelcome">
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none">
              <path d="M16 10H4m0 0l4 4m-4-4l4-4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
            <span>返回</span>
          </button>

          <div class="login-header">
            <h2 class="login-title">账号登录</h2>
            <p class="login-desc">请输入您的账号信息以继续</p>
          </div>

          <el-form ref="loginFormRef" :model="loginForm" :rules="formRules" class="login-form">
            <el-form-item prop="username">
              <el-input
                v-model="loginForm.username"
                placeholder="请输入用户名或邮箱"
                size="large"
                :prefix-icon="User"
                @keyup.enter="handleLogin"
              />
            </el-form-item>

            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                show-password
                :prefix-icon="Lock"
                @keyup.enter="handleLogin"
              />
            </el-form-item>

            <el-form-item prop="captchaCode">
              <div class="captcha-row">
                <el-input
                  v-model="loginForm.captchaCode"
                  placeholder="请输入验证码"
                  size="large"
                  class="captcha-input"
                  maxlength="4"
                  @keyup.enter="handleLogin"
                />
                <div class="captcha-img-wrap" @click="fetchCaptcha" :class="{ loading: captchaLoading }">
                  <img
                    v-if="captchaImage"
                    :src="captchaImage"
                    alt="验证码"
                    class="captcha-img"
                  />
                  <span v-else class="captcha-placeholder">点击加载</span>
                  <div class="captcha-tip">点击刷新</div>
                </div>
              </div>
            </el-form-item>

            <div class="form-options">
              <el-checkbox v-model="loginForm.remember">记住登录状态</el-checkbox>
            </div>

            <el-button
              type="primary"
              size="large"
              class="submit-btn"
              @click="handleLogin"
              :loading="loginLoading"
            >
              {{ loginLoading ? '登录中...' : '登 录' }}
            </el-button>
          </el-form>

          <p class="version-text">Version 2.0.0</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { User, Lock } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { login, getCaptcha } from '@/api/user'

const router = useRouter()
const userStore = useUserStore()

const isLoading = ref(true)
const showWelcome = ref(true)
const loginLoading = ref(false)
const loadingProgress = ref(0)
const loadingInterval = ref(null)

const loginFormRef = ref(null)

const loginForm = reactive({
  username: '',
  password: '',
  captchaKey: '',
  captchaCode: '',
  remember: false
})

const captchaImage = ref('')
const captchaLoading = ref(false)

async function fetchCaptcha() {
  captchaLoading.value = true
  try {
    const data = await getCaptcha()
    if (data && data.captchaKey && data.captchaImage) {
      loginForm.captchaKey = data.captchaKey
      captchaImage.value = data.captchaImage
    }
  } catch {
    ElMessage.warning('验证码加载失败，请点击刷新重试')
  } finally {
    captchaLoading.value = false
  }
}

const formRules = {
  username: [
    { required: true, message: '请输入用户名或邮箱', trigger: 'blur' },
    { min: 3, max: 50, message: '长度在3到50个字符之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度在6到30个字符之间', trigger: 'blur' }
  ],
  captchaCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { min: 4, max: 4, message: '验证码为4位字符', trigger: 'blur' }
  ]
}

function simulateLoading() {
  loadingInterval.value = setInterval(() => {
    loadingProgress.value += Math.random() * 15
    if (loadingProgress.value >= 100) {
      loadingProgress.value = 100
      clearInterval(loadingInterval.value)
      setTimeout(() => {
        isLoading.value = false
      }, 300)
    }
  }, 150)
}

function goToLogin() {
  showWelcome.value = false
  fetchCaptcha()
}

function goToWelcome() {
  showWelcome.value = true
}

async function handleLogin() {
  if (!loginFormRef.value) return
  loginFormRef.value.validate(async (valid) => {
    if (!valid) return
    loginLoading.value = true
    try {
      const data = await login({
        account: loginForm.username,
        password: loginForm.password,
        captchaKey: loginForm.captchaKey,
        captchaCode: loginForm.captchaCode
      })
      if (data && data.token) {
        userStore.login(data)
        if (loginForm.remember) {
          localStorage.setItem('remember', 'true')
          localStorage.setItem('savedUsername', loginForm.username)
        } else {
          localStorage.removeItem('remember')
          localStorage.removeItem('savedUsername')
        }
        router.push('/')
        ElMessage.success('登录成功')
      } else {
        ElMessage.error('登录失败，返回数据异常')
      }
    } catch (error) {
      const errorMessage = error?.response?.data?.message || error?.message || error || '登录失败，请检查用户名或密码'
      ElMessage.error(errorMessage)
      // 登录失败后刷新验证码
      fetchCaptcha()
    } finally {
      loginLoading.value = false
    }
  })
}

onUnmounted(() => {
  if (loadingInterval.value) {
    clearInterval(loadingInterval.value)
  }
})

onMounted(() => {
  simulateLoading()
  const remember = localStorage.getItem('remember')
  const savedUsername = localStorage.getItem('savedUsername')
  if (remember === 'true' && savedUsername) {
    loginForm.username = savedUsername
    loginForm.remember = true
  }
})
</script>

<style scoped>
/* ====== 全局背景 ====== */
.login-page {
  min-height: 100vh;
  background: #0c1222;
  position: relative;
  overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

/* ====== 系统加载动画 ====== */
.loading-overlay {
  position: fixed;
  inset: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0c1222 0%, #1a1b35 100%);
}

.loading-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24px;
}

.loading-spinner {
  position: relative;
  width: 80px;
  height: 80px;
}

.spinner-ring {
  position: absolute;
  inset: 0;
  border: 3px solid transparent;
  border-top-color: #3b82f6;
  border-radius: 50%;
  animation: spin 1.5s linear infinite;
}

.spinner-ring.delay-1 {
  inset: 6px;
  animation-delay: 0.2s;
  border-top-color: #8b5cf6;
  border-width: 2.5px;
}

.spinner-ring.delay-2 {
  inset: 14px;
  animation-delay: 0.4s;
  border-top-color: #06b6d4;
  border-width: 2px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: 15px;
  color: #94a3b8;
  font-weight: 500;
  letter-spacing: 2px;
}

.loading-progress {
  width: 200px;
  height: 3px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 2px;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  width: 0%;
  background: linear-gradient(90deg, #3b82f6, #8b5cf6, #06b6d4);
  border-radius: 2px;
  transition: width 0.15s ease;
}

/* ====== 加载淡出 ====== */
.loading-fade-enter-active { transition: opacity 0.5s ease; }
.loading-fade-leave-active { transition: opacity 0.4s ease; }
.loading-fade-enter-from,
.loading-fade-leave-to { opacity: 0; }

/* ====== 主内容区 ====== */
.main-content {
  position: relative;
  z-index: 1;
  min-height: 100vh;
}

/* ====== 背景装饰 ====== */
.welcome-bg,
.login-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(59, 130, 246, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(59, 130, 246, 0.03) 1px, transparent 1px);
  background-size: 60px 60px;
}

.bg-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(120px);
  opacity: 0.5;
}

.glow-1 {
  width: 500px;
  height: 500px;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.25), transparent 70%);
  top: -150px;
  right: -100px;
}

.glow-2 {
  width: 400px;
  height: 400px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.2), transparent 70%);
  bottom: -100px;
  left: -80px;
}

/* ====== 欢迎页 ====== */
.welcome-screen {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
}

.welcome-content {
  text-align: center;
  padding: 40px;
  max-width: 520px;
  position: relative;
  z-index: 10;
}

.brand {
  margin-bottom: 56px;
}

.logo-wrap {
  width: 72px;
  height: 72px;
  margin: 0 auto 24px;
  animation: logoFloat 4s ease-in-out infinite;
}

@keyframes logoFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.brand-title {
  font-size: 32px;
  font-weight: 700;
  color: #f1f5f9;
  letter-spacing: 1px;
  margin: 0 0 10px;
}

.brand-subtitle {
  font-size: 15px;
  color: #64748b;
  margin: 0;
  letter-spacing: 2px;
  text-transform: uppercase;
}

.features {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
  margin-bottom: 56px;
}

.feature-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.06);
  color: #94a3b8;
  font-size: 13px;
  transition: all 0.25s ease;
}

.feature-tag:hover {
  background: rgba(59, 130, 246, 0.08);
  border-color: rgba(59, 130, 246, 0.2);
  color: #cbd5e1;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.dot-blue   { background: #3b82f6; }
.dot-purple  { background: #8b5cf6; }
.dot-cyan    { background: #06b6d4; }

.enter-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 16px 48px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: #fff;
  border: none;
  border-radius: 14px;
  font-size: 17px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 8px 32px rgba(59, 130, 246, 0.35);
}

.enter-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 40px rgba(59, 130, 246, 0.45);
}

.enter-btn:active {
  transform: translateY(-1px);
}

.footer-text {
  margin-top: 40px;
  font-size: 12px;
  color: #334155;
}

/* ====== 登录页 ====== */
.login-screen {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
}

.login-content {
  width: 100%;
  max-width: 400px;
  padding: 40px;
  position: relative;
  z-index: 10;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: transparent;
  border: 1px solid rgba(148, 163, 184, 0.15);
  border-radius: 10px;
  color: #94a3b8;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.25s ease;
  margin-bottom: 36px;
}

.back-btn:hover {
  color: #e2e8f0;
  border-color: rgba(148, 163, 184, 0.35);
  background: rgba(255, 255, 255, 0.03);
}

.login-header {
  margin-bottom: 36px;
  text-align: center;
}

.login-title {
  font-size: 26px;
  font-weight: 700;
  color: #f1f5f9;
  margin: 0 0 8px;
}

.login-desc {
  font-size: 14px;
  color: #64748b;
  margin: 0;
}

.login-form {
  margin-bottom: 8px;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
}

.submit-btn {
  width: 100%;
  height: 50px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  border: none;
  transition: all 0.3s ease;
}

.submit-btn:hover:not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 8px 28px rgba(59, 130, 246, 0.35);
}

.version-text {
  text-align: center;
  font-size: 11px;
  color: #334155;
  margin-top: 28px;
}

/* ====== Element Plus 覆盖 ====== */
:deep(.el-input__wrapper) {
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(71, 85, 105, 0.4);
  border-radius: 11px;
  box-shadow: none;
  padding: 4px 12px;
  transition: all 0.25s ease;
}

:deep(.el-input__wrapper:hover) {
  border-color: rgba(59, 130, 246, 0.4);
}

:deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

:deep(.el-input__inner) {
  color: #e2e8f0;
  height: 42px;
}

:deep(.el-input__inner::placeholder) {
  color: #64748b;
}

:deep(.el-input__inner:-webkit-autofill) {
  -webkit-box-shadow: 0 0 0 30px rgba(15, 23, 42, 0.8) inset !important;
  -webkit-text-fill-color: #e2e8f0 !important;
}

:deep(.el-checkbox__label) {
  color: #94a3b8;
  font-size: 13px;
}

:deep(.el-checkbox__inner) {
  background: transparent;
  border-color: rgba(71, 85, 105, 0.6);
  border-radius: 4px;
}

:deep(.el-checkbox.is-checked .el-checkbox__inner) {
  background: #3b82f6;
  border-color: #3b82f6;
}

:deep(.el-form-item) {
  margin-bottom: 22px;
}

:deep(.el-form-item__error) {
  padding-top: 4px;
  font-size: 12px;
}

/* ====== 验证码 ====== */
.captcha-row {
  display: flex;
  gap: 10px;
  align-items: stretch;
}

.captcha-input {
  flex: 1;
}

.captcha-img-wrap {
  width: 120px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 11px;
  overflow: hidden;
  cursor: pointer;
  position: relative;
  border: 1px solid rgba(71, 85, 105, 0.4);
  background: rgba(15, 23, 42, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.25s ease;
}

.captcha-img-wrap:hover {
  border-color: rgba(59, 130, 246, 0.5);
}

.captcha-img-wrap.loading {
  opacity: 0.6;
  pointer-events: none;
}

.captcha-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.captcha-placeholder {
  color: #64748b;
  font-size: 12px;
  user-select: none;
}

.captcha-tip {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.65);
  color: #e2e8f0;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.25s ease;
  pointer-events: none;
}

.captcha-img-wrap:hover .captcha-tip {
  opacity: 1;
}

/* ====== 响应式 ====== */
@media (max-width: 480px) {
  .brand-title { font-size: 26px; }
  .welcome-content { padding: 24px; }
  .login-content { padding: 24px; }
  .features { gap: 8px; }
  .feature-tag { font-size: 12px; padding: 6px 12px; }
  .enter-btn { padding: 14px 36px; font-size: 15px; }
}
</style>
