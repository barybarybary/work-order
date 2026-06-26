import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'
import './style.css'
import { getCurrentUser } from './api/user'

globalThis.ElMessage = ElMessage
globalThis.ElConfirm = ElMessageBox.confirm

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

import { useUserStore } from './store/user'
import { useThemeStore } from './store/theme'
const userStore = useUserStore()
const themeStore = useThemeStore()
themeStore.initTheme()

async function initApp() {
    userStore.initFromStorage()

    if (userStore.token && !userStore.user) {
        try {
            const userData = await getCurrentUser()
            userStore.login({
                token: userStore.token,
                user: userData,
                menus: userStore.menus,
                permissions: userStore.permissions
            })
        } catch (error) {
            console.error('Failed to get current user:', error)
            userStore.logout()
        }
    }

    app.use(router)
    app.use(ElementPlus)

    for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
        app.component(key, component)
    }

    // 抑制 Element Plus ResizeObserver 警告（开发环境红色报错提示）
const resizeObserverErr = window.onerror
window.onerror = function (msg, ...args) {
  if (typeof msg === 'string' && msg.includes('ResizeObserver loop completed')) return true
  return resizeObserverErr?.call(window, msg, ...args)
}

app.mount('#app')
}

initApp()