<template>
  <div class="main-layout">
    <aside class="sidebar" :class="{ 'collapsed': sidebarCollapsed }">
      <div class="sidebar-header">
        <div class="logo" v-if="!sidebarCollapsed">
          <i class="el-icon-headset"></i>
          <span>企协 OfficeHub</span>
        </div>
        <i class="el-icon-headset logo-icon" v-else></i>
      </div>
      
      <div class="menu-container">
        <el-menu 
          :default-active="activeMenu" 
          mode="vertical" 
          class="sidebar-menu"
          background-color="transparent"
          text-color="rgba(255,255,255,0.85)"
          active-text-color="#fff"
        >
          <el-menu-item
            v-for="menu in menus"
            :key="menu.path"
            :index="menu.path"
            @click="handleMenuClick(menu.path)"
          >
            <i :class="['el-icon', `el-icon-${menu.icon}`]"></i>
            <span>{{ menu.name }}</span>
            <el-badge
              v-if="menu.badge === 'pendingCount' && userStore.pendingCount > 0"
              :value="userStore.pendingCount"
              :max="99"
              class="menu-badge"
            />
          </el-menu-item>
        </el-menu>
      </div>
      
      <div class="collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
        <i :class="['el-icon', sidebarCollapsed ? 'el-icon-s-fold' : 'el-icon-s-unfold']"></i>
      </div>
    </aside>
    
    <main class="main-content">
      <header class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item v-for="item in breadcrumbs" :key="item.path">
              <a v-if="item.path" href="#" @click.prevent="handleBreadcrumbClick(item.path)">{{ item.name }}</a>
              <span v-else>{{ item.name }}</span>
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        
        <div class="header-right">
          <div class="guide-btn" @click="openGuide" title="新手指引">
            <el-icon :size="18"><QuestionFilled /></el-icon>
          </div>

          <div class="settings-btn" @click="toggleSettingsMenu">
            设置
          </div>
          
          <div v-if="settingsMenuVisible" class="settings-menu" @click.stop>
            <div class="settings-section">
              <div class="section-title">
                <span>计时器设置</span>
              </div>
              <div class="timer-options">
                <button 
                  v-for="timer in timerOptions" 
                  :key="timer.value"
                  class="timer-btn"
                  :class="{ active: currentTimer === timer.value }"
                  @click="selectTimer(timer.value)"
                >
                  {{ timer.label }}
                </button>
              </div>
            </div>
            
            <div class="settings-section">
              <div class="section-title">
                <span>主题颜色</span>
              </div>
              <div class="theme-options">
                <button 
                  v-for="theme in themeStore.themes" 
                  :key="theme.id"
                  class="theme-btn"
                  :class="{ active: themeStore.currentThemeId === theme.id }"
                  :style="{ '--theme-color': theme.primary }"
                  @click="selectTheme(theme.id)"
                  :title="theme.name"
                >
                  <span class="theme-color" :style="{ background: theme.primary }"></span>
                </button>
              </div>
            </div>
          </div>
          
          <div class="user-info" @click="toggleUserMenu">
            <div class="avatar" :style="{ background: getAvatarColor(userStore.user?.username) }">
              {{ getInitial(userStore.user?.username) }}
            </div>
            <span>{{ userStore.user?.name || userStore.user?.username }}</span>
            <i :class="['el-icon', userMenuVisible ? 'el-icon-arrow-up' : 'el-icon-arrow-down']"></i>
          </div>
          
          <div v-if="userMenuVisible" class="user-menu" @click.stop>
            <div class="menu-item" @click="navigate('/profile')">
              <i class="el-icon-user"></i> 个人中心
            </div>
            <div class="menu-item" @click="handleLogout">
              <i class="el-icon-switch-button"></i> 退出登录
            </div>
          </div>
        </div>
      </header>
      
      <div class="content-wrapper">
        <router-view />
      </div>
    </main>

    <!-- 新手指引 -->
    <Teleport to="body">
      <Transition name="guide-fade">
        <div v-if="guideVisible" class="guide-overlay" @click.self="closeGuide">
          <!-- 高亮遮罩 -->
          <div
            v-for="(step, index) in guideSteps"
            :key="index"
            v-show="currentStep === index"
            class="guide-highlight-wrapper"
          >
            <div class="guide-highlight" :style="getHighlightStyle(step.target)"></div>
            <div class="guide-popover" :style="getPopoverStyle(step.position)">
              <div class="guide-popover-header">
                <span class="guide-step-badge">{{ currentStep + 1 }} / {{ guideSteps.length }}</span>
                <button class="guide-close-btn" @click="closeGuide">
                  <el-icon :size="14"><Close /></el-icon>
                </button>
              </div>
              <h3 class="guide-title">{{ step.title }}</h3>
              <p class="guide-desc">{{ step.desc }}</p>
              <div class="guide-actions">
                <button v-if="currentStep > 0" class="guide-btn-guide guide-btn-prev" @click="prevStep">
                  上一步
                </button>
                <button class="guide-btn-guide guide-btn-skip" @click="skipGuide">
                  跳过指引
                </button>
                <button
                  v-if="currentStep < guideSteps.length - 1"
                  class="guide-btn-guide guide-btn-next"
                  @click="nextStep"
                >
                  下一步
                </button>
                <button
                  v-else
                  class="guide-btn-guide guide-btn-done"
                  @click="finishGuide"
                >
                  开始使用
                </button>
              </div>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
  <AiChatWidget />
  </template>

<script setup>
import { ref, computed, onMounted, watch, onUnmounted, provide } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useThemeStore } from '@/store/theme'
import { QuestionFilled, Close } from '@element-plus/icons-vue'
import { logout } from '@/api/user'
import AiChatWidget from '@/components/AiChatWidget.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const themeStore = useThemeStore()

const sidebarCollapsed = ref(false)
const userMenuVisible = ref(false)
const settingsMenuVisible = ref(false)
const guideVisible = ref(false)
const currentStep = ref(0)

// 新手指引步骤配置
const guideSteps = [
  {
    target: '.sidebar',
    position: 'right',
    title: '功能导航',
    desc: '左侧导航栏包含所有功能模块，点击可快速切换页面。不同角色可见的菜单项不同。'
  },
  {
    target: '.header-left',
    position: 'bottom',
    title: '面包屑导航',
    desc: '顶部面包屑显示当前所在位置，支持点击返回上级页面。'
  },
  {
    target: '.settings-btn',
    position: 'bottom-left',
    title: '系统设置',
    desc: '点击设置按钮可以调整计时器间隔和切换主题颜色。'
  },
  {
    target: '.guide-btn',
    position: 'bottom-left',
    title: '新手指引',
    desc: '随时点击此按钮重新查看新手指引。'
  },
  {
    target: '.user-info',
    position: 'bottom-left',
    title: '用户中心',
    desc: '这里显示当前登录用户信息，点击可进入个人中心或退出登录。'
  }
]

const timerOptions = [
  { label: '1分钟', value: 60 },
  { label: '5分钟', value: 300 },
  { label: '10分钟', value: 600 },
  { label: '30分钟', value: 1800 }
]

const currentTimer = ref(parseInt(localStorage.getItem('timerInterval') || '600'))

// 自动刷新轮询
const refreshKey = ref(0)
let refreshTimer = null

provide('refreshKey', refreshKey)

function startRefreshTimer() {
  stopRefreshTimer()
  const interval = currentTimer.value * 1000
  refreshTimer = setInterval(() => {
    refreshKey.value++
  }, interval)
}

function stopRefreshTimer() {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
}

const avatarColors = [
  '#3b82f6', '#8b5cf6', '#ec4899', '#06b6d4', '#10b981', 
  '#f59e0b', '#ef4444', '#6366f1', '#14b8a6', '#f97316'
]

function getInitial(name) {
  if (!name) return '?'
  const firstChar = name.charAt(0)
  return firstChar.toUpperCase()
}

function getAvatarColor(name) {
  if (!name) return '#6b7280'
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash)
  }
  return avatarColors[Math.abs(hash) % avatarColors.length]
}

const menus = computed(() => userStore.menus)

const activeMenu = computed(() => {
  return route.path
})

// 导航历史记录
const navHistory = ref([])

// 菜单名称映射（用于面包屑显示）
const menuNameMap = computed(() => {
  const map = {}
  menus.value.forEach(menu => {
    map[menu.path] = menu.name
  })
  // 补充非侧边栏页面
  map['/profile'] = '个人中心'
  map['/'] = '首页'
  map['/work-order/detail'] = '工单详情'
  map['/work-order/accept'] = '验收评价'
  map['/work-order/process'] = '工单处理'
  map['/service/rating'] = '服务评价'
  map['/notifications'] = '消息通知'
  map['/knowledge'] = '知识库'
  map['/approval/detail'] = '审批详情'
  map['/approval/workbench'] = '审批工作台'
  map['/leave'] = '请假管理'
  map['/expense'] = '报销管理'
  map['/travel'] = '出差管理'
  map['/overtime'] = '加班管理'
  map['/purchase'] = '采购管理'
  map['/seal'] = '用章管理'
  map['/announcements'] = '公告'
  return map
})

// 面包屑：首页 + 导航历史（去重）
const breadcrumbs = computed(() => {
  const list = [{ name: '首页', path: '/' }]
  navHistory.value.forEach(item => {
    list.push({ name: item.name, path: item.path })
  })
  return list
})

function handleMenuClick(path) {
  // 添加到导航历史（去重：如果已存在则移除旧位置，追加到末尾）
  const name = menuNameMap.value[path] || path
  const existingIndex = navHistory.value.findIndex(item => item.path === path)
  if (existingIndex !== -1) {
    navHistory.value.splice(existingIndex, 1)
  }
  navHistory.value.push({ path, name })
  router.push(path)
}

function handleBreadcrumbClick(path) {
  if (path === '/') {
    // 点击首页：清空历史
    navHistory.value = []
    router.push('/')
    return
  }
  // 点击历史中的某一项：截断到该项（移除它之后的所有记录）
  const index = navHistory.value.findIndex(item => item.path === path)
  if (index !== -1) {
    navHistory.value = navHistory.value.slice(0, index + 1)
  }
  router.push(path)
}

function navigate(path) {
  // 非侧边栏导航也加入历史
  const name = menuNameMap.value[path] || path
  const existingIndex = navHistory.value.findIndex(item => item.path === path)
  if (existingIndex !== -1) {
    navHistory.value.splice(existingIndex, 1)
  }
  navHistory.value.push({ path, name })
  router.push(path)
  userMenuVisible.value = false
}

async function handleLogout() {
  try {
    await logout()
  } catch (error) {
    console.error('Logout failed:', error)
  } finally {
    userStore.logout()
    router.push('/login')
  }
}

function toggleUserMenu() {
  userMenuVisible.value = !userMenuVisible.value
  settingsMenuVisible.value = false
}

function toggleSettingsMenu() {
  settingsMenuVisible.value = !settingsMenuVisible.value
  userMenuVisible.value = false
}

function selectTimer(value) {
  currentTimer.value = value
  localStorage.setItem('timerInterval', value.toString())
  settingsMenuVisible.value = false
  startRefreshTimer()
  ElMessage.success(`计时器已设置为${timerOptions.find(t => t.value === value)?.label}`)
}

function selectTheme(themeId) {
  themeStore.setTheme(themeId)
  settingsMenuVisible.value = false
  ElMessage.success(`已切换到${themeStore.currentTheme.name}`)
}

// 新手指引
function openGuide() {
  currentStep.value = 0
  guideVisible.value = true
  settingsMenuVisible.value = false
  userMenuVisible.value = false
}

function closeGuide() {
  guideVisible.value = false
}

function nextStep() {
  if (currentStep.value < guideSteps.length - 1) {
    currentStep.value++
  }
}

function prevStep() {
  if (currentStep.value > 0) {
    currentStep.value--
  }
}

function skipGuide() {
  guideVisible.value = false
  localStorage.setItem('guideSkipped', 'true')
  ElMessage.info('已跳过新手指引，可随时点击指引按钮重新查看')
}

function finishGuide() {
  guideVisible.value = false
  localStorage.setItem('guideCompleted', 'true')
  ElMessage.success('欢迎使用企协 OfficeHub！')
}

function getHighlightStyle(selector) {
  const el = document.querySelector(selector)
  if (!el) return { display: 'none' }
  const rect = el.getBoundingClientRect()
  return {
    top: rect.top - 8 + 'px',
    left: rect.left - 8 + 'px',
    width: rect.width + 16 + 'px',
    height: rect.height + 16 + 'px'
  }
}

function getPopoverStyle(position) {
  const el = document.querySelector(guideSteps[currentStep.value]?.target)
  if (!el) return {}
  const rect = el.getBoundingClientRect()
  const base = { position: 'fixed', zIndex: 9999 }
  // 弹窗尺寸
  const popoverW = 320
  const popoverH = 220
  const gap = 16

  switch (position) {
    case 'right': {
      let top = rect.top
      let left = rect.right + gap
      // 右侧空间不足则放到左边
      if (left + popoverW > window.innerWidth - 20) {
        left = rect.left - popoverW - gap
      }
      return { ...base, top: top + 'px', left: left + 'px' }
    }
    case 'bottom': {
      let top = rect.bottom + gap
      let left = rect.left
      // 底部空间不足则翻到上方
      if (top + popoverH > window.innerHeight - 20) {
        top = rect.top - popoverH - gap
      }
      return { ...base, top: top + 'px', left: left + 'px' }
    }
    case 'left': {
      let top = rect.top
      let right = window.innerWidth - rect.left + gap
      return { ...base, top: top + 'px', right: right + 'px' }
    }
    case 'bottom-left': {
      // 弹窗右边缘对齐目标元素右边缘，向左展开
      let top = rect.bottom + gap
      let left = rect.right - popoverW
      // 底部空间不足则翻到上方
      if (top + popoverH > window.innerHeight - 20) {
        top = rect.top - popoverH - gap
      }
      // 左侧超出屏幕则右移
      if (left < 10) {
        left = 10
      }
      return { ...base, top: top + 'px', left: left + 'px' }
    }
    default:
      return { ...base, top: rect.bottom + gap + 'px', left: rect.left + 'px' }
  }
}

function handleClickOutside(event) {
  const target = event.target
  if (!target.closest('.header-right')) {
    userMenuVisible.value = false
    settingsMenuVisible.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  startRefreshTimer()
  userStore.fetchPendingCount()
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  stopRefreshTimer()
})

// 监听路由变化，处理页面内跳转（如工单详情等子页面）自动加入面包屑
watch(() => route.path, (newPath) => {
  // 首页不处理
  if (newPath === '/') {
    return
  }
  // 如果当前路径不在历史中（页面内跳转场景），自动追加
  const exists = navHistory.value.some(item => item.path === newPath)
  if (!exists) {
    const name = menuNameMap.value[newPath] || newPath
    // 避免重复添加首页
    navHistory.value.push({ path: newPath, name })
  }
})
</script>

<style scoped>
.main-layout {
  display: flex;
  height: 100%;
  background: #f0f2f5;
}

.sidebar {
  width: 220px;
  background: var(--theme-sidebar-bg, linear-gradient(180deg, #1a1a2e 0%, #16213e 100%));
  color: #fff;
  display: flex;
  flex-direction: column;
  transition: width 0.3s ease, box-shadow 0.3s ease;
  box-shadow: 2px 0 10px rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 100;
}

.sidebar.collapsed {
  width: 64px;
}

.sidebar-header {
  padding: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(0, 0, 0, 0.2);
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  transition: opacity 0.3s;
}

.logo:hover {
  opacity: 0.9;
}

.logo i {
  font-size: 28px;
  color: #4dabf7;
}

.logo-icon {
  font-size: 28px;
  color: #4dabf7;
}

.menu-container {
  flex: 1;
  padding: 12px 0;
  overflow-y: auto;
}

.menu-container::-webkit-scrollbar {
  width: 4px;
}

.menu-container::-webkit-scrollbar-track {
  background: transparent;
}

.menu-container::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
  border-radius: 2px;
}

.sidebar-menu {
  border-right: none;
  background: transparent;
}

.sidebar-menu .el-menu-item {
  color: rgba(255, 255, 255, 0.75);
  height: 48px;
  line-height: 48px;
  margin: 4px 8px;
  border-radius: 8px;
  transition: all 0.2s ease;
}

.sidebar-menu .el-menu-item:hover {
  background: rgba(77, 171, 247, 0.15);
  color: #fff;
}

.sidebar-menu .el-menu-item.is-active {
  background: linear-gradient(135deg, var(--theme-primary, #4dabf7), #3b82f6) !important;
  color: #fff;
  box-shadow: 0 4px 12px rgba(77, 171, 247, 0.25);
}

.sidebar-menu .el-menu-item i {
  margin-right: 12px;
  font-size: 16px;
}

.collapse-btn {
  padding: 16px;
  text-align: center;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  cursor: pointer;
  color: rgba(255, 255, 255, 0.6);
  transition: all 0.2s ease;
  background: rgba(0, 0, 0, 0.1);
}

.collapse-btn:hover {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.collapse-btn i {
  font-size: 18px;
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.header {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.header-left {
  flex: 1;
}

.header-left .el-breadcrumb__item:last-child .el-breadcrumb__inner {
  font-weight: 600;
  color: #303133;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
  position: relative;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 8px 14px;
  border-radius: 24px;
  transition: all 0.2s ease;
  background: #f5f7fa;
}

.user-info:hover {
  background: #e8eaed;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
}

.user-info span {
  font-size: 14px;
  color: #303133;
  font-weight: 500;
}

.user-info i {
  font-size: 12px;
  color: #909399;
}

.user-menu {
  position: absolute;
  right: 0;
  top: 60px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
  padding: 8px 0;
  min-width: 160px;
  z-index: 200;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  font-size: 14px;
  color: #606266;
  cursor: pointer;
  transition: background 0.2s;
}

.menu-item:hover {
  background: #f5f7fa;
  color: #409eff;
}

.menu-item i {
  font-size: 14px;
}

.settings-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  border-radius: 6px;
  background: #f5f7fa;
  cursor: pointer;
  transition: all 0.2s ease;
  color: #606266;
  font-size: 14px;
}

.settings-btn:hover {
  background: #e8eaed;
  color: #409eff;
}

.settings-menu {
  position: absolute;
  right: 60px;
  top: 60px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.15);
  padding: 16px;
  min-width: 280px;
  z-index: 200;
}

.settings-section {
  margin-bottom: 20px;
}

.settings-section:last-child {
  margin-bottom: 0;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f0f0;
}

.section-title i {
  color: #409eff;
}

.timer-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.timer-btn {
  padding: 8px 16px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  background: #fff;
  color: #606266;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.timer-btn:hover {
  border-color: #409eff;
  color: #409eff;
}

.timer-btn.active {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}

.theme-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.theme-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 2px solid transparent;
  background: transparent;
  cursor: pointer;
  transition: all 0.2s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.theme-btn:hover {
  transform: scale(1.1);
}

.theme-btn.active {
  border-color: #409eff;
  box-shadow: 0 0 0 3px rgba(64, 158, 255, 0.1);
}

.theme-color {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.15);
}

.content-wrapper {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f0f2f5;
}

.content-wrapper::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.content-wrapper::-webkit-scrollbar-track {
  background: #f0f2f5;
}

.content-wrapper::-webkit-scrollbar-thumb {
  background: #d9d9d9;
  border-radius: 3px;
}

.content-wrapper::-webkit-scrollbar-thumb:hover {
  background: #bfbfbf;
}

/* 指引按钮 */
.guide-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #f5f7fa;
  cursor: pointer;
  transition: all 0.2s ease;
  color: #606266;
}

.guide-btn:hover {
  background: #409eff;
  color: #fff;
}

/* 新手指引遮罩 */
.guide-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.55);
  z-index: 9998;
}

/* 高亮区域 */
.guide-highlight-wrapper {
  position: relative;
}

.guide-highlight {
  position: fixed;
  border: 3px solid #409eff;
  border-radius: 12px;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.55), 0 4px 20px rgba(64, 158, 255, 0.3);
  pointer-events: none;
  z-index: 9999;
  transition: all 0.3s ease;
}

/* 引导弹窗 */
.guide-popover {
  position: fixed;
  width: 320px;
  padding: 20px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
  animation: guidePopIn 0.3s ease;
}

@keyframes guidePopIn {
  from { opacity: 0; transform: translateY(10px) scale(0.95); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

.guide-popover-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.guide-step-badge {
  font-size: 12px;
  color: #909399;
  font-weight: 500;
}

.guide-close-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border: none;
  background: transparent;
  color: #c0c4cc;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.guide-close-btn:hover {
  background: #f5f7fa;
  color: #606266;
}

.guide-title {
  margin: 0 0 8px;
  font-size: 17px;
  font-weight: 600;
  color: #303133;
}

.guide-desc {
  margin: 0 0 16px;
  font-size: 13px;
  line-height: 1.6;
  color: #606266;
}

.guide-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.guide-btn-guide {
  padding: 6px 16px;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.guide-btn-prev {
  background: #f5f7fa;
  color: #606266;
}

.guide-btn-prev:hover {
  background: #e8eaed;
}

.guide-btn-skip {
  background: transparent;
  color: #909399;
}

.guide-btn-skip:hover {
  color: #606266;
}

.guide-btn-next,
.guide-btn-done {
  background: linear-gradient(135deg, #409eff, #337ecc);
  color: #fff;
}

.guide-btn-next:hover,
.guide-btn-done:hover {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.35);
}

/* 过渡动画 */
.guide-fade-enter-active,
.guide-fade-leave-active {
  transition: opacity 0.25s ease;
}

.guide-fade-enter-from,
.guide-fade-leave-to {
  opacity: 0;
}

/* 菜单红点 */
.menu-badge {
  margin-left: auto;
  position: relative;
  top: -2px;
}
.menu-badge :deep(.el-badge__content) {
  font-size: 10px;
  height: 16px;
  line-height: 16px;
  padding: 0 5px;
}
</style>