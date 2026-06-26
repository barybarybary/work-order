<template>
  <div class="template-management">
    <el-card class="filter-card">
      <el-select v-model="filterCategory" placeholder="分类筛选" clearable style="width: 160px" @change="loadTemplates">
        <el-option label="人事审批" value="HR" />
        <el-option label="财务审批" value="FINANCE" />
        <el-option label="采购审批" value="PROCUREMENT" />
        <el-option label="行政审批" value="ADMIN" />
        <el-option label="其他" value="OTHER" />
      </el-select>
      <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width: 140px; margin-left: 12px" @change="loadTemplates">
        <el-option label="启用" value="ACTIVE" />
        <el-option label="停用" value="INACTIVE" />
      </el-select>
      <el-button type="success" style="margin-left: auto" @click="openAddModal">新建模板</el-button>
    </el-card>

    <el-card>
      <template #header><span>审批模板管理</span></template>

      <el-table :data="templates" border v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="模板名称" min-width="160" />
        <el-table-column prop="category" label="分类" width="120">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)" size="small">{{ categoryLabel(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="nodeCount" label="节点数" width="80" align="center" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
              {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="manageNodes(row)">节点管理</el-button>
            <el-button type="primary" link @click="editTemplate(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteTemplate(row.id)">删除</el-button>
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
          @size-change="loadTemplates"
          @current-change="loadTemplates"
        />
      </div>
    </el-card>

    <!-- 新建/编辑模板弹窗 -->
    <el-dialog :title="form.id ? '编辑模板' : '新建模板'" v-model="showModal" width="560px" destroy-on-close>
      <el-form ref="tplFormRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入模板名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
            <el-option label="人事审批" value="HR" />
            <el-option label="财务审批" value="FINANCE" />
            <el-option label="采购审批" value="PROCUREMENT" />
            <el-option label="行政审批" value="ADMIN" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="表单结构" prop="formSchema">
          <el-input
            v-model="form.formSchema"
            type="textarea"
            :rows="8"
            placeholder='请输入JSON格式的表单定义，例如：[{"label":"事由","field":"reason","type":"textarea","required":true}]'
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showModal = false">取消</el-button>
        <el-button type="primary" @click="saveTemplate" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 节点管理抽屉 -->
    <el-drawer v-model="showNodeDrawer" :title="`「${currentTemplateName}」节点管理`" size="480px" direction="rtl">
      <div class="node-drawer-content">
        <!-- 节点纵向步骤条 -->
        <div class="nodes-steps-area">
          <div v-if="!nodes.length" class="empty-nodes">
            <i class="el-icon-document-copy"></i>
            <p>暂无审批节点，请添加</p>
          </div>
          <div v-else class="vertical-steps">
            <div
              v-for="(node, index) in nodes"
              :key="node.id"
              class="step-node"
              :class="{ active: editingNodeId === node.id }"
              @click="startEditNode(node)"
            >
              <div class="step-line" v-if="index < nodes.length - 1"></div>
              <div class="step-dot">
                <span class="step-index">{{ index + 1 }}</span>
              </div>
              <div class="step-info">
                <div class="step-name">{{ node.nodeName }}</div>
                <div class="step-meta">
                  <el-tag size="small" :type="node.approverType === 'ROLE' ? '' : 'warning'">
                    {{ node.approverType === 'ROLE' ? '按角色' : '指定人' }}
                  </el-tag>
                  <el-tag size="small" :type="node.signType === 'AND' ? 'success' : 'danger'" style="margin-left: 6px">
                    {{ node.signType === 'AND' ? '会签' : '或签' }}
                  </el-tag>
                </div>
              </div>
              <div class="step-actions">
                <el-button type="danger" link size="small" @click.stop="removeNode(node.id)">
                  <i class="el-icon-delete"></i>
                </el-button>
              </div>
            </div>
          </div>
        </div>

        <!-- 节点编辑/新增 -->
        <div class="node-edit-area">
          <h4>{{ editingNodeId ? '编辑节点' : '新增节点' }}</h4>
          <el-form :model="nodeForm" :rules="nodeRules" ref="nodeFormRef" label-width="90px" size="default">
            <el-form-item label="节点名称" prop="nodeName">
              <el-input v-model="nodeForm.nodeName" placeholder="如：部门经理审批" />
            </el-form-item>
            <el-form-item label="排序序号" prop="sequenceOrder">
              <el-input-number v-model="nodeForm.sequenceOrder" :min="1" :max="99" style="width: 100%" />
            </el-form-item>
            <el-form-item label="审批人类型" prop="approverType">
              <el-radio-group v-model="nodeForm.approverType">
                <el-radio value="ROLE">按角色</el-radio>
                <el-radio value="USER">指定人</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="审批人" prop="approverValue">
              <el-input v-model="nodeForm.approverValue" :placeholder="nodeForm.approverType === 'ROLE' ? '如：MANAGER' : '用户ID，多个逗号分隔'" />
            </el-form-item>
            <el-form-item label="会签方式" prop="signType">
              <el-radio-group v-model="nodeForm.signType">
                <el-radio value="AND">会签（全部同意）</el-radio>
                <el-radio value="OR">或签（任一同意）</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveNode" :loading="nodeSaving">{{ editingNodeId ? '更新' : '添加' }}</el-button>
              <el-button v-if="editingNodeId" @click="cancelEditNode">取消</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getTemplates, createTemplate, updateTemplate, deleteTemplate as deleteTpl, getTemplateNodes, createNode, updateNode, deleteNode as delNode } from '@/api/approval'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const nodeSaving = ref(false)
const templates = ref([])
const showModal = ref(false)
const showNodeDrawer = ref(false)
const tplFormRef = ref(null)
const nodeFormRef = ref(null)

const filterCategory = ref('')
const filterStatus = ref('')
const currentTemplateId = ref(null)
const currentTemplateName = ref('')
const nodes = ref([])
const editingNodeId = ref(null)

const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

const form = reactive({
  id: null,
  name: '',
  category: '',
  formSchema: ''
})

const formRules = {
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  formSchema: [{ required: true, message: '请输入表单结构', trigger: 'blur' }]
}

const nodeForm = reactive({
  nodeName: '',
  sequenceOrder: 1,
  approverType: 'ROLE',
  approverValue: '',
  signType: 'AND'
})

const nodeRules = {
  nodeName: [{ required: true, message: '请输入节点名称', trigger: 'blur' }],
  approverType: [{ required: true, message: '请选择审批人类型', trigger: 'change' }],
  approverValue: [{ required: true, message: '请填写审批人', trigger: 'blur' }],
  signType: [{ required: true, message: '请选择会签方式', trigger: 'change' }]
}

function categoryLabel(val) {
  const map = { HR: '人事审批', FINANCE: '财务审批', PROCUREMENT: '采购审批', ADMIN: '行政审批', OTHER: '其他' }
  return map[val] || val || '-'
}

function categoryTagType(val) {
  const map = { HR: '', FINANCE: 'success', PROCUREMENT: 'warning', ADMIN: 'info', OTHER: 'info' }
  return map[val] || ''
}

async function loadTemplates() {
  loading.value = true
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }
    if (filterCategory.value) params.category = filterCategory.value
    if (filterStatus.value) params.status = filterStatus.value

    const result = await getTemplates(params)
    templates.value = Array.isArray(result) ? result : extractList(result)
    // 兼容后端是否返回 nodeCount
    templates.value.forEach(t => { t.nodeCount = t.nodeCount ?? '-' })
    pagination.total = Array.isArray(result) ? result.length : extractTotal(result)
  } catch (e) {
    ElMessage.error('加载模板列表失败')
  } finally {
    loading.value = false
  }
}

function openAddModal() {
  resetForm()
  showModal.value = true
}

function editTemplate(row) {
  form.id = row.id
  form.name = row.name
  form.category = row.category
  form.formSchema = typeof row.formSchema === 'string' ? row.formSchema : JSON.stringify(row.formSchema || [], null, 2)
  showModal.value = true
}

function resetForm() {
  form.id = null
  form.name = ''
  form.category = ''
  form.formSchema = ''
}

async function saveTemplate() {
  if (!tplFormRef.value) return
  tplFormRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      let schema = form.formSchema
      try { schema = JSON.parse(form.formSchema) } catch { /* keep string */ }

      const payload = { name: form.name, category: form.category, formSchema: schema }
      if (form.id) {
        await updateTemplate(form.id, payload)
        ElMessage.success('模板更新成功')
      } else {
        await createTemplate(payload)
        ElMessage.success('模板创建成功')
      }
      showModal.value = false
      resetForm()
      loadTemplates()
    } catch (e) {
      ElMessage.error(e || '保存失败')
    } finally {
      saving.value = false
    }
  })
}

function deleteTemplate(id) {
  ElMessageBox.confirm('确定要删除该模板吗？关联的节点也将被删除。', '警告', { type: 'warning' }).then(async () => {
    try {
      await deleteTpl(id)
      ElMessage.success('删除成功')
      loadTemplates()
    } catch (e) {
      ElMessage.error(e || '删除失败')
    }
  }).catch(() => {})
}

// ---- 节点管理 ----
async function manageNodes(row) {
  currentTemplateId.value = row.id
  currentTemplateName.value = row.name
  showNodeDrawer.value = true
  resetNodeForm()
  await loadNodes()
}

async function loadNodes() {
  try {
    const res = await getTemplateNodes(currentTemplateId.value)
    nodes.value = Array.isArray(res) ? res : extractList(res)
  } catch (e) {
    console.error('加载节点失败:', e)
    nodes.value = []
  }
}

function resetNodeForm() {
  editingNodeId.value = null
  Object.assign(nodeForm, { nodeName: '', sequenceOrder: nodes.value.length + 1, approverType: 'ROLE', approverValue: '', signType: 'AND' })
}

function startEditNode(node) {
  editingNodeId.value = node.id
  Object.assign(nodeForm, {
    nodeName: node.nodeName,
    sequenceOrder: node.sequenceOrder,
    approverType: node.approverType || 'ROLE',
    approverValue: node.approverValue || '',
    signType: node.signType || 'AND'
  })
}

function cancelEditNode() {
  resetNodeForm()
}

async function saveNode() {
  if (!nodeFormRef.value) return
  nodeFormRefRef?.validate && nodeFormRefRef.validate(async valid => {
    if (!valid) return
    nodeSaving.value = true
    try {
      const payload = { ...nodeForm }
      if (editingNodeId.value) {
        await updateNode(currentTemplateId.value, editingNodeId.value, payload)
        ElMessage.success('节点更新成功')
      } else {
        await createNode(currentTemplateId.value, payload)
        ElMessage.success('节点添加成功')
      }
      resetNodeForm()
      await loadNodes()
    } catch (e) {
      ElMessage.error(e || '操作失败')
    } finally {
      nodeSaving.value = false
    }
  })
}

function removeNode(nodeId) {
  ElMessageBox.confirm('确定删除该节点？', '提示', { type: 'warning' }).then(async () => {
    try {
      await delNode(currentTemplateId.value, nodeId)
      ElMessage.success('节点已删除')
      if (editingNodeId.value === nodeId) resetNodeForm()
      await loadNodes()
    } catch (e) {
      ElMessage.error(e || '删除失败')
    }
  }).catch(() => {})
}

onMounted(() => {
  loadTemplates()
})
</script>

<style scoped>
.template-management { padding-bottom: 24px; }

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
  display: flex;
  align-items: center;
}

.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }

.template-management :deep(.el-table) { border-radius: 8px; }
.template-management :deep(.el-table th) { background-color: #fafafa !important; font-weight: 600; color: #333; }
.template-management :deep(.el-dialog) { border-radius: 12px; }
.template-management :deep(.el-dialog__header) { border-bottom: 1px solid #f0f0f0; padding-bottom: 12px; }

/* 节点管理 */
.node-drawer-content { display: flex; flex-direction: column; height: 100%; }

.nodes-steps-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px 0;
  border-bottom: 1px solid #ebeef5;
  min-height: 200px;
}

.empty-nodes {
  text-align: center;
  color: #c0c4cc;
  padding: 40px 0;
}
.empty-nodes i { font-size: 40px; margin-bottom: 8px; display: block; }

.vertical-steps { position: relative; padding-left: 20px; }

.step-node {
  position: relative;
  display: flex;
  align-items: center;
  padding: 10px 0;
  cursor: pointer;
  transition: background 0.2s;
  border-radius: 8px;
}
.step-node:hover { background: #f5f7fa; }
.step-node.active { background: #ecf5ff; }

.step-line {
  position: absolute;
  left: 11px;
  top: 36px;
  bottom: -10px;
  width: 2px;
  background: #dcdfe6;
}

.step-dot {
  position: relative;
  z-index: 1;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #337ecc);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-right: 14px;
}
.step-index {
  font-size: 11px;
  font-weight: 700;
  color: #fff;
}

.step-info { flex: 1; min-width: 0; }
.step-name { font-size: 14px; font-weight: 600; color: #303133; margin-bottom: 4px; }
.step-meta { display: flex; gap: 4px; }

.step-actions { flex-shrink: 0; opacity: 0; transition: opacity 0.2s; }
.step-node:hover .step-actions { opacity: 1; }

.node-edit-area {
  padding: 20px 16px 0;
  background: #fafbfc;
  border-radius: 10px;
}
.node-edit-area h4 {
  margin: 0 0 16px;
  font-size: 15px;
  color: #303133;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}
</style>
