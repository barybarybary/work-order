<template>
  <div class="user-management">
    <el-card class="filter-card">
      <el-form :model="filters" inline>
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="用户名/邮箱" clearable />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="filters.role" placeholder="全部角色" clearable>
            <el-option label="管理员" value="ADMIN" />
            <el-option label="普通用户" value="USER" />
            <el-option label="工程师" value="ENGINEER" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部状态" clearable>
            <el-option label="正常" value="ENABLED" />
            <el-option label="禁用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
          <el-button type="success" @click="openAddModal">新增用户</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <template #header>
        <span>用户列表</span>
      </template>

      <el-table :data="users" border stripe default-sort="{ prop: 'id', order: 'ascending' }">
        <el-table-column prop="id" label="ID" width="60" sortable />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="role" label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)" size="small">
              {{ ROLE_LABEL[row.role] || row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="department" label="部门" width="100" />
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.accountStatus === 'ENABLED' ? 'success' : 'danger'" size="small">
              {{ row.accountStatus === 'ENABLED' ? '正常' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" align="center">
          <template #default="{ row }">
            <div class="action-btns">
              <el-button link type="primary" @click="editUser(row)">编辑</el-button>
              <el-button link type="warning" @click="handleResetPassword(row.id)">重置密码</el-button>
              <el-button
                v-if="row.accountStatus === 'ENABLED'"
                link type="danger"
                @click="toggleStatus(row)"
              >禁用</el-button>
              <el-button
                v-else
                link type="success"
                @click="toggleStatus(row)"
              >启用</el-button>
              <el-popconfirm title="确定删除该用户？" @confirm="handleDelete(row.id)">
                <template #reference>
                  <el-button link type="danger">删除</el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pagination.page"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </el-card>

    <!-- 新增/编辑用户弹窗 -->
    <el-dialog :title="editUserForm.id ? '编辑用户' : '新增用户'" v-model="showAddModal" width="520px">
      <el-form ref="userFormRef" :model="editUserForm" :rules="userRules" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="editUserForm.username" placeholder="用于登录的用户名" :disabled="!!editUserForm.id" />
        </el-form-item>
        <el-form-item v-if="!editUserForm.id" label="密码" prop="password">
          <el-input v-model="editUserForm.password" type="password" placeholder="请设置初始密码（至少6位）" show-password />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="editUserForm.email" placeholder="请输入工作邮箱" />
        </el-form-item>
        <el-form-item label="部门" prop="department">
          <el-select v-model="editUserForm.department" placeholder="请选择所属部门" style="width: 100%">
            <el-option-group label="基层部门（业务人员）">
              <el-option v-for="d in DEPARTMENTS.STAFF_DEPTS" :key="d.value" :label="d.label" :value="d.value" />
            </el-option-group>
            <el-option-group label="中层部门（工程师）">
              <el-option v-for="d in DEPARTMENTS.TECHNICIAN_DEPTS" :key="d.value" :label="d.label" :value="d.value" />
            </el-option-group>
            <el-option-group label="高层部门（管理员）">
              <el-option v-for="d in DEPARTMENTS.MANAGER_DEPTS" :key="d.value" :label="d.label" :value="d.value" />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="editUserForm.role" placeholder="请选择角色" style="width: 100%">
            <el-option label="管理员（ADMIN）" value="ADMIN" />
            <el-option label="工程师（ENGINEER）" value="ENGINEER" />
            <el-option label="普通用户（USER）" value="USER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddModal = false">取消</el-button>
        <el-button type="primary" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码弹窗 -->
    <el-dialog title="重置密码" v-model="showResetModal" width="420px">
      <el-form ref="resetPwdFormRef" :model="resetPwdForm" :rules="resetPwdRules" label-width="100px">
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetPwdForm.newPassword" type="password" placeholder="请输入新密码" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="resetPwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showResetModal = false">取消</el-button>
        <el-button type="primary" @click="confirmResetPassword">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getUserList,
  createUser,
  updateUser,
  deleteUser,
  toggleUserStatus,
  resetUserPassword
} from '@/api/user'
import { DEPARTMENTS } from '@/utils/dict'
import { extractList, extractTotal } from '@/utils/format'

// 后端角色中文映射
const ROLE_LABEL = {
  ADMIN: '管理员',
  USER: '普通用户',
  ENGINEER: '工程师'
}

function roleTagType(role) {
  const map = { ADMIN: 'danger', USER: '', ENGINEER: 'warning' }
  return map[role] || 'info'
}

const users = ref([])
const filters = reactive({
  keyword: '',
  role: '',
  status: ''
})
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const showAddModal = ref(false)
const showResetModal = ref(false)
const userFormRef = ref(null)
const resetPwdFormRef = ref(null)

const editUserForm = reactive({
  id: '',
  username: '',
  password: '',
  email: '',
  department: '',
  role: 'USER'
})

const resetPwdForm = reactive({
  userId: '',
  newPassword: '',
  confirmPassword: ''
})

const userRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请设置初始密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度在6到30个字符之间', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  department: [{ required: true, message: '请选择部门', trigger: 'change' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const resetPwdRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== resetPwdForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

async function loadUsers() {
  try {
    const result = await getUserList({
      page: pagination.page - 1,
      size: pagination.pageSize,
      ...filters
    })
    users.value = extractList(result)
    pagination.total = extractTotal(result)
  } catch (error) {
    console.error('加载用户列表失败:', error)
    ElMessage.error('加载用户列表失败')
  }
}

function handlePageChange(page) {
  pagination.page = page
  loadUsers()
}

function handleSizeChange(size) {
  pagination.pageSize = size
  pagination.page = 1
  loadUsers()
}

function search() {
  pagination.page = 1
  loadUsers()
}

function resetFilters() {
  filters.keyword = ''
  filters.role = ''
  filters.status = ''
  pagination.page = 1
  loadUsers()
}

function openAddModal() {
  resetForm()
  showAddModal.value = true
}

function editUser(user) {
  editUserForm.id = user.id
  editUserForm.username = user.username
  editUserForm.email = user.email
  editUserForm.department = user.department || ''
  editUserForm.role = user.role
  editUserForm.password = ''
  showAddModal.value = true
}

function resetForm() {
  editUserForm.id = ''
  editUserForm.username = ''
  editUserForm.password = ''
  editUserForm.email = ''
  editUserForm.department = ''
  editUserForm.role = 'USER'
}

async function saveUser() {
  if (!userFormRef.value) return
  userFormRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      if (editUserForm.id) {
        await updateUser(editUserForm.id, {
          email: editUserForm.email,
          department: editUserForm.department,
          role: editUserForm.role
        })
        ElMessage.success('更新成功')
      } else {
        await createUser({
          username: editUserForm.username,
          password: editUserForm.password,
          email: editUserForm.email,
          department: editUserForm.department,
          role: editUserForm.role
        })
        ElMessage.success('创建成功')
      }
      showAddModal.value = false
      resetForm()
      loadUsers()
    } catch (error) {
      ElMessage.error(error || '操作失败')
    }
  })
}

function handleResetPassword(userId) {
  resetPwdForm.userId = userId
  resetPwdForm.newPassword = ''
  resetPwdForm.confirmPassword = ''
  showResetModal.value = true
}

async function confirmResetPassword() {
  if (!resetPwdFormRef.value) return
  resetPwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      await resetUserPassword(resetPwdForm.userId, resetPwdForm.newPassword)
      ElMessage.success('密码重置成功')
      showResetModal.value = false
    } catch (error) {
      ElMessage.error(error || '重置失败')
    }
  })
}

async function handleDelete(id) {
  try {
    await deleteUser(id)
    ElMessage.success('删除成功')
    loadUsers()
  } catch (error) {
    ElMessage.error(error || '删除失败')
  }
}

async function toggleStatus(user) {
  try {
    await toggleUserStatus(user.id)
    ElMessage.success(user.accountStatus === 'ENABLED' ? '已禁用' : '已启用')
    loadUsers()
  } catch (error) {
    ElMessage.error(error || '操作失败')
  }
}

onMounted(() => {
  loadUsers()
})
</script>

<style scoped>
.user-management {
  padding-bottom: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
}

.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}

.filter-card :deep(.el-button) {
  margin-left: 4px;
}

.user-management :deep(.el-table) {
  border-radius: 8px;
}

.user-management :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.user-management :deep(.action-btns) {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.user-management :deep(.action-btns .el-button) {
  font-size: 13px;
}

.user-management :deep(.el-pagination) {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
