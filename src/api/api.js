import axios from 'axios'
import { useUserStore } from '@/store/user'
import router from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 30000
})

service.interceptors.request.use(
  config => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['Authorization'] = `Bearer ${userStore.token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

service.interceptors.response.use(
  response => {
    const res = response.data
    // #region debug-point H1:api-response
    console.log('[DEBUG-H1] API响应:', response.config.url, { code: res.code, dataKeys: res.data ? Object.keys(res.data) : 'null/undefined', fullRes: res })
    // #endregion
    if (res.code !== 200) {
      if (res.code === 401) {
        const userStore = useUserStore()
        userStore.logout()
        router.push('/login')
      }
      return Promise.reject(res.message || '请求失败')
    }
    return res.data
  },
  error => {
    // #region debug-point H4:api-error
    console.error('[DEBUG-H4] API请求失败:', error.message, error)
    // #endregion
    if (error.response) {
      const { status, data } = error.response
      if (status === 401) {
        const userStore = useUserStore()
        userStore.logout()
        router.push('/login')
        return Promise.reject(data?.message || '未登录或登录已过期')
      }
      // 提取后端返回的 message
      return Promise.reject(data?.message || error.message || '请求失败')
    }
    return Promise.reject(error.message || '请求失败')
  }
)

export default service