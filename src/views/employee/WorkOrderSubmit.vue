<template>
  <div class="work-order-submit">
    <el-card>
      <template #header>
        <span>{{ isEdit ? '编辑工单' : '提交工单' }}</span>
      </template>
      
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="故障类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择故障类型">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="紧急程度" prop="priority">
          <el-radio-group v-model="form.priority">
            <el-radio value="LOW">低</el-radio>
            <el-radio value="MEDIUM">中</el-radio>
            <el-radio value="HIGH">高</el-radio>
            <el-radio value="URGENT">紧急</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item label="工单标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入工单标题" />
        </el-form-item>
        
        <el-form-item label="问题描述" prop="content">
          <textarea v-model="form.content" rows="5" placeholder="请详细描述问题情况，包括问题现象、发生时间、影响范围等" class="textarea" />
        </el-form-item>

        <el-form-item label="附件图片">
          <div class="upload-area">
            <div v-if="fileList.length > 0" class="file-preview-list">
              <div v-for="(f, idx) in fileList" :key="idx" class="file-preview-item">
                <img v-if="f.raw && f.raw.type.startsWith('image/')" :src="f.tempUrl" class="preview-thumb" />
                <el-icon v-else class="file-icon"><Document /></el-icon>
                <span class="file-preview-name">{{ f.name }}</span>
                <span class="file-preview-size">{{ formatFileSize(f.size) }}</span>
                <el-icon class="file-remove" @click="removeFile(idx)"><CircleClose /></el-icon>
              </div>
            </div>
            <el-upload
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleFileChange"
              multiple
              accept="image/*"
            >
              <el-button type="primary" plain><el-icon><Upload /></el-icon> 上传图片</el-button>
            </el-upload>
            <span class="upload-tip">支持 jpg/png/gif，单文件不超过 10MB</span>
          </div>
        </el-form-item>

        <el-form-item label="期望处理人">
          <el-select v-model="form.assigneeId" placeholder="不选则由系统自动分配" clearable filterable style="width: 100%">
            <el-option
              v-for="eng in engineerList"
              :key="eng.id"
              :label="`${eng.name} (${eng.department || '未分配部门'})`"
              :value="eng.id"
            >
              <div class="engineer-option">
                <span>{{ eng.name }}</span>
                <span class="engineer-dept">{{ eng.department || '未分配部门' }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="submitForm" :loading="loading">{{ isEdit ? '保存修改' : '提交工单' }}</el-button>
          <el-button @click="resetForm">重置</el-button>
          <el-button v-if="isEdit" @click="goBack">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { createWorkOrder, updateWorkOrder, getWorkOrderDetail } from '@/api/workOrder'
import { getEngineers, getMyWorkOrderTypes } from '@/api/user'
import { uploadFile, addWorkOrderAttachment } from '@/api/attachment'
import { PRIORITY_LEVEL } from '@/utils/dict'
import { ElMessage } from 'element-plus'
import { Upload, Document, CircleClose } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const loading = ref(false)
const editId = ref('')
const engineerList = ref([])
const fileList = ref([])

const isEdit = computed(() => !!editId.value)

const form = reactive({
  type: '',
  priority: PRIORITY_LEVEL.LOW,
  title: '',
  content: '',
  assigneeId: ''
})

const rules = {
  type: [{ required: true, message: '请选择故障类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入工单标题', trigger: 'blur' }],
  content: [{ required: true, message: '请描述问题情况', trigger: 'blur' }]
}

const typeOptions = ref([])

async function loadOrder() {
  const edit = route.query.edit
  if (!edit) return

  editId.value = edit
  try {
    const order = await getWorkOrderDetail(edit)
    if (order) {
      form.type = order.type || ''
      form.priority = order.priority || PRIORITY_LEVEL.LOW
      form.title = order.title || ''
      form.content = order.content || ''
      form.assigneeId = order.assigneeId || ''
    }
  } catch (error) {
    console.error('Failed to load order:', error)
  }
}

/** 加载工单类型 */
async function loadTypes() {
  try {
    const data = await getMyWorkOrderTypes()
    const list = Array.isArray(data) ? data : (data?.list || data?.data || [])
    if (list.length > 0) {
      typeOptions.value = list.map(item => ({
        value: item.name || item.value || item.type || String(item),
        label: item.name || item.label || item.description || String(item)
      }))
    } else {
      // fallback: 硬编码常见类型
      typeOptions.value = [
        { value: 'hardware', label: '硬件故障' },
        { value: 'software', label: '软件问题' },
        { value: 'network', label: '网络问题' },
        { value: 'system', label: '系统故障' },
        { value: 'other', label: '其他' }
      ]
    }
  } catch (error) {
    console.error('Failed to load types:', error)
    typeOptions.value = [
      { value: 'hardware', label: '硬件故障' },
      { value: 'software', label: '软件问题' },
      { value: 'network', label: '网络问题' },
      { value: 'system', label: '系统故障' },
      { value: 'other', label: '其他' }
    ]
  }
}

/** 加载工程师列表 */
async function loadEngineers() {
  try {
    const data = await getEngineers()
    // 兼容后端返回数组或 { list: [] } 两种格式
    const list = Array.isArray(data) ? data : (data?.list || data?.data || [])
    // 后端可能只返回 username 无 name，统一补齐
    engineerList.value = list.map(eng => ({
      ...eng,
      name: eng.name || eng.username
    }))
  } catch (error) {
    console.error('Failed to load engineers:', error)
    engineerList.value = []
  }
}

async function submitForm() {
  if (!formRef.value) return

  formRef.value.validate(async (valid) => {
    if (!valid) return

    loading.value = true
    try {
      let orderId = null
      if (isEdit.value) {
        await updateWorkOrder(editId.value, {
          type: form.type,
          title: form.title,
          content: form.content,
          priority: form.priority
        })
        ElMessage.success('工单修改成功')
        orderId = editId.value
      } else {
        const result = await createWorkOrder({
          type: form.type,
          title: form.title,
          content: form.content,
          priority: form.priority,
          assigneeId: form.assigneeId || undefined
        })
        ElMessage.success('工单提交成功')
        // 后端返回工单对象或 id
        orderId = result?.id || result
      }

      // 上传附件图片：逐一上传 → 关联到工单
      if (orderId && fileList.value.length > 0) {
        for (const item of fileList.value) {
          try {
            const uploadedUrl = await uploadFile(item.raw, 'order')
            let fileUrl = ''
            if (typeof uploadedUrl === 'string') {
              fileUrl = uploadedUrl
            } else if (uploadedUrl && typeof uploadedUrl === 'object') {
              fileUrl = uploadedUrl.url || uploadedUrl.data || uploadedUrl.filePath || ''
            }
            if (fileUrl) {
              await addWorkOrderAttachment(orderId, {
                fileUrl,
                fileName: item.name,
                fileSize: item.size
              })
            }
          } catch (e) {
            console.warn('附件上传失败:', item.name, e)
          }
        }
      }

      router.push('/work-order/my')
    } catch (error) {
      ElMessage.error(error || '操作失败')
    } finally {
      loading.value = false
    }
  })
}

function resetForm() {
  form.type = ''
  form.priority = PRIORITY_LEVEL.LOW
  form.title = ''
  form.content = ''
  form.assigneeId = ''
  fileList.value = []
}

function goBack() {
  router.back()
}

// --- 附件相关 ---
function handleFileChange(uploadFileObj) {
  const file = uploadFileObj.raw
  if (!file) return

  if (file.size / 1024 / 1024 > 10) {
    ElMessage.error('文件大小不能超过 10MB')
    return
  }
  if (!file.type.startsWith('image/')) {
    ElMessage.error('仅支持图片文件')
    return
  }

  // 生成临时预览 URL
  const tempUrl = URL.createObjectURL(file)
  fileList.value.push({
    name: file.name,
    size: file.size,
    raw: file,
    tempUrl
  })
}

function removeFile(idx) {
  const item = fileList.value[idx]
  if (item?.tempUrl) URL.revokeObjectURL(item.tempUrl)
  fileList.value.splice(idx, 1)
}

function formatFileSize(bytes) {
  if (!bytes) return '0 B'
  const k = 1024
  if (bytes < k) return bytes + ' B'
  if (bytes < k * k) return (bytes / k).toFixed(1) + ' KB'
  return (bytes / k / k).toFixed(1) + ' MB'
}

onMounted(() => {
  loadTypes()
  loadOrder()
  loadEngineers()
})
</script>

<style scoped>
.work-order-submit {
  max-width: 800px;
  margin: 0 auto;
  padding: 0 16px;
}

.work-order-submit :deep(.el-card) {
  border-radius: 12px;
}

.work-order-submit .textarea {
  width: 100%;
  min-height: 130px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 12px 16px;
  font-size: 14px;
  line-height: 1.6;
  resize: vertical;
  box-sizing: border-box;
  transition: border-color 0.2s;
}

.work-order-submit .textarea:focus {
  outline: none;
  border-color: #1677ff;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}

.el-radio-group {
  display: flex;
  gap: 32px;
}

.engineer-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.engineer-dept {
  font-size: 12px;
  color: #999;
}

.work-order-submit :deep(.el-form-item__label) {
  font-weight: 500;
}

.upload-area {
  width: 100%;
}

.file-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.file-preview-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: #f5f7fa;
  border: 1px solid #e8eaed;
  border-radius: 8px;
}

.preview-thumb {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  object-fit: cover;
}

.file-icon {
  font-size: 20px;
  color: #409eff;
}

.file-preview-name {
  font-size: 13px;
  color: #333;
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-preview-size {
  font-size: 12px;
  color: #999;
}

.file-remove {
  font-size: 16px;
  color: #c0c4cc;
  cursor: pointer;
  transition: color 0.2s;
}

.file-remove:hover {
  color: #ff4d4f;
}

.upload-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #bbb;
}
</style>