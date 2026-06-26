<template>
  <div class="work-order-type-management">
    <el-card class="filter-card">
      <el-input v-model="keyword" placeholder="搜索类型名称/描述" clearable style="width: 280px" @keyup.enter="loadTypes" @clear="loadTypes">
        <template #append><el-button icon="el-icon-search" @click="loadTypes" /></template>
      </el-input>
      <el-button type="success" style="margin-left: auto" @click="openAddModal">新增类型</el-button>
    </el-card>

    <el-card>
      <template #header>
        <span>工单类型管理</span>
      </template>
      
      <el-table :data="types" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="类型名称" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="visibleDept" label="可见部门" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-switch :model-value="scope.row.status === 'ENABLED'" @change="toggleStatus(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="scope">
            <el-button type="text" @click="editType(scope.row)">编辑</el-button>
            <el-button type="text" style="color: #ff4d4f" @click="deleteType(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="loadTypes"
          @current-change="loadTypes"
        />
      </div>
    </el-card>
    
    <el-dialog :title="editForm.id ? '编辑类型' : '新增类型'" v-model="showAddModal">
      <el-form ref="typeForm" :model="editForm" :rules="typeRules" label-width="100px">
        <el-form-item label="类型名称" prop="name">
          <el-input v-model="editForm.name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" placeholder="类型描述" />
        </el-form-item>
        <el-form-item label="可见部门" prop="visibleDept">
          <el-input v-model="editForm.visibleDept" placeholder="请输入可见部门" />
        </el-form-item>
        <el-form-item label="工程师部门" prop="engineerDept">
          <el-input v-model="editForm.engineerDept" placeholder="请输入工程师部门" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="editForm.sortOrder" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddModal = false">取消</el-button>
        <el-button type="primary" @click="saveType">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getWorkOrderTypes, createWorkOrderType, updateWorkOrderType, deleteWorkOrderType, toggleWorkOrderTypeStatus } from '@/api/workOrderType'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage, ElMessageBox } from 'element-plus'

const types = ref([])
const showAddModal = ref(false)
const typeForm = ref(null)
const keyword = ref('')

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const editForm = reactive({
  id: '',
  name: '',
  description: '',
  visibleDept: '',
  engineerDept: '',
  sortOrder: 0,
  status: true
})

const typeRules = {
  name: [{ required: true, message: '请输入类型名称', trigger: 'blur' }]
}

async function loadTypes() {
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }
    if (keyword.value) params.keyword = keyword.value

    const result = await getWorkOrderTypes(params)
    // 兼容后端返回纯数组或分页对象
    types.value = Array.isArray(result) ? result : extractList(result)
    pagination.total = Array.isArray(result) ? result.length : extractTotal(result)
  } catch (error) {
    console.error('Failed to load types:', error)
    ElMessage.error('加载工单类型失败')
  }
}

function openAddModal() {
  resetForm()
  showAddModal.value = true
}

function editType(type) {
  editForm.id = type.id
  editForm.name = type.name
  editForm.description = type.description
  editForm.visibleDept = type.visibleDept || ''
  editForm.engineerDept = type.engineerDept || ''
  editForm.sortOrder = type.sortOrder ?? 0
  editForm.status = type.status === 'ENABLED'
  showAddModal.value = true
}

function resetForm() {
  editForm.id = ''
  editForm.name = ''
  editForm.description = ''
  editForm.visibleDept = ''
  editForm.engineerDept = ''
  editForm.sortOrder = 0
  editForm.status = true
}

async function saveType() {
  if (!typeForm.value) return

  typeForm.value.validate(async (valid) => {
    if (!valid) return

    try {
      const payload = {
        name: editForm.name,
        description: editForm.description,
        visibleDept: editForm.visibleDept,
        engineerDept: editForm.engineerDept,
        sortOrder: editForm.sortOrder,
      }

      if (editForm.id) {
        await updateWorkOrderType(editForm.id, payload)
        ElMessage.success('类型更新成功')
      } else {
        await createWorkOrderType(payload)
        ElMessage.success('类型新增成功')
      }
      showAddModal.value = false
      resetForm()
      pagination.page = 1
      loadTypes()
    } catch (error) {
      ElMessage.error(error || '操作失败')
    }
  })
}

async function toggleStatus(type) {
  try {
    await toggleWorkOrderTypeStatus(type.id)
    ElMessage.success(type.status === 'ENABLED' ? '已禁用' : '已启用')
    loadTypes()
  } catch (error) {
    ElMessage.error(error || '操作失败')
  }
}

async function deleteType(id) {
  ElMessageBox.confirm('确定要删除该类型吗？', '提示', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      await deleteWorkOrderType(id)
      ElMessage.success('删除成功')
      loadTypes()
    } catch (error) {
      ElMessage.error(error || '删除失败')
    }
  })
}

onMounted(() => {
  loadTypes()
})
</script>

<style scoped>
.work-order-type-management {
  padding-bottom: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
  display: flex;
  align-items: center;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.work-order-type-management :deep(.el-table) {
  border-radius: 8px;
}

.work-order-type-management :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.work-order-type-management :deep(.el-dialog) {
  border-radius: 12px;
}

.work-order-type-management :deep(.el-dialog__header) {
  border-bottom: 1px solid #f0f0f0;
  padding-bottom: 12px;
}
</style>