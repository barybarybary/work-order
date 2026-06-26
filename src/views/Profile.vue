<template>
  <div class="profile-page">
    <el-card class="profile-card">
      <div class="profile-header">
        <div class="avatar-wrapper">
          <div v-if="!form.avatar" class="avatar" :style="{ background: getAvatarColor(userStore.user?.username) }">
            {{ getInitial(userStore.user?.username) }}
          </div>
          <img v-else class="avatar avatar-img" :src="getAvatarUrl(form.avatar)" alt="头像" />
          <el-upload
            class="avatar-upload"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            accept="image/*"
          >
            <div class="upload-btn"><i class="el-icon-camera"></i></div>
          </el-upload>
        </div>
        <div class="user-info">
          <h2>{{ userStore.user?.name || userStore.user?.username }}</h2>
          <p class="role-text">{{ roleLabel }}</p>
          <p v-if="userStore.user?.username" class="account-text">账号：{{ userStore.user.username }}</p>
        </div>
      </div>
    </el-card>

    <el-card class="info-card">
      <template #header>
        <span>基本信息</span>
      </template>
      <el-form ref="infoFormRef" :model="form" :rules="infoRules" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="登录账号">
              <el-input v-model="form.account" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="用户角色">
              <el-input v-model="roleLabel" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱地址" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属部门" prop="department">
              <el-select v-model="form.department" placeholder="请选择所属部门" style="width: 100%">
                <el-option v-for="dept in departmentOptions" :key="dept.value" :label="dept.label" :value="dept.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div class="form-actions">
        <el-button @click="openPasswordDialog">修改密码</el-button>
        <el-button type="primary" @click="saveInfo" :loading="saving">保存修改</el-button>
      </div>
    </el-card>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="passwordDialogVisible" title="修改密码" width="440px" :close-on-click-modal="false">
      <!-- 邮箱验证步骤（非管理员） -->
      <div v-if="!isAdmin && !emailVerified">
        <p class="pwd-dialog-tip">为保障账户安全，请先验证您的邮箱</p>
        <el-form ref="verifyFormRef" :model="verifyForm" :rules="verifyRules" label-width="80px">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="verifyForm.email" placeholder="请输入绑定的邮箱地址" />
          </el-form-item>
        </el-form>
        <div class="pwd-dialog-footer">
          <el-button type="primary" @click="verifyEmail">验证邮箱</el-button>
        </div>
      </div>

      <!-- 修改密码步骤 -->
      <div v-if="isAdmin || emailVerified">
        <p v-if="!isAdmin && emailVerified" class="pwd-dialog-tip success">邮箱验证通过，请设置新密码</p>
        <p v-else-if="isAdmin" class="pwd-dialog-tip">管理员可直接修改密码</p>
        <el-form ref="passwordFormRef" :model="passwordFormData" :rules="passwordRules" label-width="90px">
          <el-form-item prop="oldPassword" label="旧密码">
            <el-input v-model="passwordFormData.oldPassword" type="password" placeholder="请输入旧密码" show-password />
          </el-form-item>
          <el-form-item prop="newPassword" label="新密码">
            <el-input v-model="passwordFormData.newPassword" type="password" placeholder="请输入新密码（至少6位）" show-password />
          </el-form-item>
          <el-form-item prop="confirmPassword" label="确认密码">
            <el-input v-model="passwordFormData.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
          </el-form-item>
        </el-form>
        <div class="pwd-dialog-footer">
          <el-button @click="closePasswordDialog">取消</el-button>
          <el-button type="primary" @click="handleChangePassword">确认修改</el-button>
        </div>
      </div>
    </el-dialog>
    
    <el-card class="theme-card">
      <template #header>
        <span>主题设置</span>
      </template>
      <div class="theme-section">
        <p class="theme-desc">选择您喜欢的颜色主题，刷新页面后会保持您的选择</p>
        <div class="theme-grid">
          <div
            v-for="theme in themeStore.themes"
            :key="theme.id"
            class="theme-item"
            :class="{ active: themeStore.currentThemeId === theme.id }"
            @click="selectTheme(theme.id)"
          >
            <div class="theme-preview" :style="{ background: theme.bgGradient }">
              <div class="preview-dots">
                <div class="dot" :style="{ background: theme.primary }"></div>
                <div class="dot" :style="{ background: theme.secondary }"></div>
                <div class="dot" :style="{ background: theme.accent }"></div>
              </div>
            </div>
            <div class="theme-name">{{ theme.name }}</div>
            <div v-if="themeStore.currentThemeId === theme.id" class="check-icon">
              <i class="el-icon-check"></i>
            </div>
          </div>
        </div>
        <div class="current-theme-info">
          <span class="label">当前主题：</span>
          <span class="value">{{ themeStore.currentTheme.name }}</span>
          <div class="theme-colors">
            <span class="color-dot" :style="{ background: themeStore.currentTheme.primary }" title="主色"></span>
            <span class="color-dot" :style="{ background: themeStore.currentTheme.secondary }" title="次色"></span>
            <span class="color-dot" :style="{ background: themeStore.currentTheme.accent }" title="强调色"></span>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { useThemeStore } from '@/store/theme'
import { changePassword as apiChangePassword, updateCurrentUser as apiUpdateCurrentUser } from '@/api/user'
import service from '@/api/api'
import { ALL_DEPARTMENTS } from '@/utils/dict'

const userStore = useUserStore()
const themeStore = useThemeStore()

const infoFormRef = ref(null)
const passwordFormRef = ref(null)
const verifyFormRef = ref(null)

// 是否管理者
const isAdmin = computed(() => userStore.user?.role === 'ADMIN')

// 保存中状态
const saving = ref(false)

// 修改密码弹窗
const passwordDialogVisible = ref(false)
const emailVerified = ref(false)

// 邮箱验证表单
const verifyForm = reactive({ email: '' })
const verifyRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

// 密码表单
const passwordFormData = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入旧密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordFormData.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      }, trigger: 'blur'
    }
  ]
}

// 基本信息校验规则
const infoRules = {
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的11位手机号', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

// 部门选项
const departmentOptions = ALL_DEPARTMENTS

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

const API_BASE = 'http://localhost:8081'

function getAvatarUrl(avatar) {
  if (!avatar) return ''
  if (avatar.startsWith('http') || avatar.startsWith('data:')) return avatar
  return API_BASE + avatar
}

// 头像上传前处理（两步上传：先上传文件获取URL）
function beforeAvatarUpload(file) {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过2MB')
    return false
  }

  // 上传文件到服务器获取 URL
  const formData = new FormData()
  formData.append('file', file)
  service.post('/upload', formData, {
    params: { dir: 'avatar' },
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(res => {
    let url = ''
    if (typeof res === 'string') {
      url = res
    } else if (res && typeof res === 'object') {
      url = res.url || res.data || res.filePath || ''
    }
    if (url) {
      form.avatar = url
      ElMessage.success('头像已选择，保存后生效')
    } else {
      ElMessage.error('头像上传未返回有效地址')
    }
  }).catch(() => {
    ElMessage.error('头像上传失败')
  })

  return false // 阻止 el-upload 默认行为
}

const form = reactive({
  account: '',
  phone: '',
  email: '',
  department: '',
  avatar: ''
})

const roleLabel = computed(() => {
  const role = userStore.user?.role
  // 角色显示（与后端一致：ADMIN/ENGINEER/USER）
  const map = {
    'ADMIN': '管理员',
    'ENGINEER': '工程师',
    'USER': '员工'
  }
  return map[role] || role || ''
})

function initForm() {
  const user = userStore.user
  if (user) {
    form.account = user.username || ''
    form.phone = user.phone || ''
    form.email = user.email || ''
    form.department = user.department || ''
    form.avatar = user.avatar || ''
  }
}

async function saveInfo() {
  if (!infoFormRef.value) return

  infoFormRef.value.validate(async (valid) => {
    if (!valid) return

    saving.value = true
    try {
      const { account, ...updateData } = form // 排除不可修改的账号字段
      await apiUpdateCurrentUser(updateData)
      userStore.updateUserInfo({
        phone: form.phone,
        email: form.email,
        department: form.department,
        avatar: form.avatar
      })
      ElMessage.success('个人信息修改成功')
    } catch (error) {
      ElMessage.error(error || '修改失败')
    } finally {
      saving.value = false
    }
  })
}

// 修改密码弹窗
function openPasswordDialog() {
  emailVerified.value = false
  verifyForm.email = ''
  passwordFormData.oldPassword = ''
  passwordFormData.newPassword = ''
  passwordFormData.confirmPassword = ''
  passwordDialogVisible.value = true
}

function closePasswordDialog() {
  passwordDialogVisible.value = false
  emailVerified.value = false
}

async function verifyEmail() {
  if (!verifyFormRef.value) return
  verifyFormRef.value.validate(async (valid) => {
    if (!valid) return
    // 与用户绑定邮箱比对
    if (verifyForm.email !== userStore.user?.email) {
      ElMessage.error('邮箱与绑定邮箱不一致，请重新输入')
      return
    }
    ElMessage.success('邮箱验证通过')
    emailVerified.value = true
  })
}

function selectTheme(themeId) {
  themeStore.setTheme(themeId)
  ElMessage.success(`已切换到${themeStore.currentTheme.name}`)
}

async function handleChangePassword() {
  if (!passwordFormRef.value) return

  passwordFormRef.value.validate(async (valid) => {
    if (!valid) return

    try {
      await apiChangePassword({ oldPassword: passwordFormData.oldPassword, newPassword: passwordFormData.newPassword })
      ElMessage.success('密码修改成功')
      closePasswordDialog()
    } catch (error) {
      ElMessage.error(error || '修改失败')
    }
  })
}

onMounted(() => {
  initForm()
})
</script>

<style scoped>
.profile-page {
  max-width: 860px;
  margin: 0 auto;
  padding: 0 16px;
}

.profile-card {
  margin-bottom: 24px;
  border-radius: 12px;
  overflow: hidden;
}

.profile-header {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 8px 0;
}

.avatar-wrapper {
  position: relative;
}

.avatar {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 34px;
  font-weight: 600;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.avatar-img {
  object-fit: cover;
}

.avatar-upload {
  position: absolute;
  bottom: 0;
  right: 0;
}

.upload-btn {
  position: absolute;
  bottom: 0;
  right: 0;
  background: #1890ff;
  border-radius: 50%;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  cursor: pointer;
  transition: background 0.2s;
}

.upload-btn:hover {
  background: #40a9ff;
}

.upload-btn i {
  color: #fff;
  font-size: 14px;
}

.user-info h2 {
  margin: 0 0 8px;
  font-size: 22px;
  color: #1a1a1a;
}

.user-info .role-text {
  margin: 0;
  color: #1677ff;
  font-size: 14px;
  font-weight: 500;
}

.user-info .account-text {
  margin: 6px 0 0;
  color: #999;
  font-size: 13px;
}

.info-card,
.theme-card {
  margin-bottom: 24px;
  border-radius: 12px;
}

.info-card :deep(.el-form-item__label) {
  font-weight: 500;
  color: #555;
}

.pwd-dialog-tip {
  margin: 0 0 20px;
  padding: 12px 16px;
  font-size: 13px;
  color: #666;
  background: #fafafa;
  border-radius: 8px;
  border-left: 3px solid #faad14;
}

.pwd-dialog-tip.success {
  color: #28a745;
  border-left-color: #28a745;
  background: #f0fff0;
}

.pwd-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 12px;
}

.form-actions {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.theme-section {
  padding-top: 8px;
}

.theme-desc {
  color: #999;
  font-size: 14px;
  margin-bottom: 24px;
}

.theme-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.theme-item {
  position: relative;
  cursor: pointer;
  border-radius: 12px;
  padding: 14px;
  background: #fafafa;
  transition: all 0.25s ease;
  border: 2px solid transparent;
}

.theme-item:hover {
  background: #f0f0f0;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.theme-item.active {
  border-color: #1677ff;
  background: rgba(22, 119, 255, 0.04);
}

.theme-preview {
  height: 64px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}

.preview-dots {
  display: flex;
  gap: 8px;
}

.dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.15);
}

.theme-name {
  text-align: center;
  font-size: 13px;
  color: #555;
  font-weight: 500;
}

.check-icon {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 24px;
  height: 24px;
  background: #1677ff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 12px;
}

.current-theme-info {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  background: #fafafa;
  border-radius: 10px;
}

.current-theme-info .label {
  color: #666;
  font-size: 14px;
}

.current-theme-info .value {
  font-weight: 600;
  color: #1a1a1a;
}

.theme-colors {
  display: flex;
  gap: 6px;
  margin-left: auto;
}

.color-dot {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.15);
  cursor: pointer;
  transition: transform 0.2s;
}

.color-dot:hover {
  transform: scale(1.2);
}
</style>