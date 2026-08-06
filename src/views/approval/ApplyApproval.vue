<template>
  <div class="apply-approval">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>发起审批</span>
        </div>
      </template>

      <el-steps :active="currentStep" finish-status="success" simple style="margin-bottom: 28px">
        <el-step title="选择模板" />
        <el-step title="填写表单" />
        <el-step title="确认提交" />
      </el-steps>

      <!-- Step 1: 选择模板 -->
      <div v-show="currentStep === 0" class="step-content">
        <div v-loading="loadingTpl" class="template-grid">
          <div
            v-for="tpl in activeTemplates"
            :key="tpl.id"
            class="template-card"
            :class="{ selected: selectedTemplate?.id === tpl.id }"
            @click="selectTemplate(tpl)"
          >
            <div class="tpl-icon">
              <i class="el-icon-document-checked"></i>
            </div>
            <div class="tpl-name">{{ tpl.name }}</div>
            <div class="tpl-category">
              <el-tag size="small" :type="categoryTagType(tpl.category)">{{ categoryLabel(tpl.category) }}</el-tag>
            </div>
            <div class="tpl-desc">{{ tpl.description || '暂无描述' }}</div>
          </div>
          <div v-if="!activeTemplates.length && !loadingTpl" class="empty-hint">
            暂无可用的审批模板
          </div>
        </div>
      </div>

      <!-- Step 2: 填写表单 -->
      <div v-show="currentStep === 1" class="step-content">
        <div class="selected-tpl-info">
          <i class="el-icon-document"></i>
          <span>当前模板：<strong>{{ selectedTemplate?.name }}</strong></span>
          <el-button type="text" @click="currentStep = 0">重新选择</el-button>
        </div>

        <el-form ref="applyFormRef" :model="formData" :rules="formRules" label-width="120px" label-position="top">
          <el-form-item label="申请标题" prop="title">
            <el-input v-model="formData.title" placeholder="请输入申请标题（必填）" maxlength="80" show-word-limit />
          </el-form-item>

          <!-- 动态渲染表单字段 -->
          <template v-if="formFields.length">
            <el-form-item
              v-for="field in formFields"
              :key="field.field"
              :label="field.label"
              :prop="'formData.' + field.field"
              :rules="field.required ? [{ required: true, message: `请填写${field.label}`, trigger: 'blur' }] : []"
            >
              <el-input
                v-if="field.type === 'input' || field.type === 'text'"
                v-model="formData.formData[field.field]"
                :placeholder="`请输入${field.label}`"
              />
              <el-input
                v-else-if="field.type === 'textarea'"
                v-model="formData.formData[field.field]"
                type="textarea"
                :rows="4"
                :placeholder="`请输入${field.label}`"
              />
              <el-input-number
                v-else-if="field.type === 'number'"
                v-model="formData.formData[field.field]"
                style="width: 100%"
                :placeholder="`请输入${field.label}`"
              />
              <el-date-picker
                v-else-if="field.type === 'date'"
                v-model="formData.formData[field.field]"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
              <el-select
                v-else-if="field.type === 'select'"
                v-model="formData.formData[field.field]"
                :placeholder="`请选择${field.label}`"
                style="width: 100%"
              >
                <el-option
                  v-for="opt in (field.options || [])"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </el-select>
              <el-input
                v-else
                v-model="formData.formData[field.field]"
                :placeholder="`请填写${field.label}`"
              />
            </el-form-item>
          </template>
          <div v-else class="no-fields-hint">
            该模板暂未配置表单字段，可直接提交。
          </div>
        </el-form>
      </div>

      <!-- Step 3: 确认提交 -->
      <div v-show="currentStep === 2" class="step-content">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="审批模板">{{ selectedTemplate?.name }}</el-descriptions-item>
          <el-descriptions-item label="申请标题">{{ formData.title }}</el-descriptions-item>
          <el-descriptions-item v-for="field in formFields" :key="field.field" :label="field.label">
            {{ formatFieldValue(formData.formData[field.field]) }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 底部按钮 -->
      <div class="step-actions">
        <el-button v-if="currentStep > 0" @click="currentStep--">上一步</el-button>
        <el-button
          v-if="currentStep < 2"
          type="primary"
          @click="nextStep"
          :disabled="currentStep === 0 && !selectedTemplate"
        >
          下一步
        </el-button>
        <el-button
          v-if="currentStep === 2"
          type="success"
          @click="handleSubmit"
          :loading="submitting"
          icon="el-icon-check"
        >
          确认提交
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getTemplates, submitInstance } from '@/api/approval'
import { extractList } from '@/utils/format'
import { ElMessage } from 'element-plus'

const router = useRouter()

const currentStep = ref(0)
const loadingTpl = ref(false)
const submitting = ref(false)
const applyFormRef = ref(null)

const allTemplates = ref([])
const selectedTemplate = ref(null)

const formData = reactive({
  title: '',
  formData: {}
})

const formRules = {
  title: [{ required: true, message: '请输入申请标题', trigger: 'blur' }]
}

// 仅显示启用的模板
const activeTemplates = computed(() =>
  allTemplates.value.filter(t => t.status === 'ACTIVE')
)

// 解析 formSchema 为字段数组
const formFields = computed(() => {
  if (!selectedTemplate.value?.formSchema) return []
  try {
    const schema = typeof selectedTemplate.value.formSchema === 'string'
      ? JSON.parse(selectedTemplate.value.formSchema)
      : selectedTemplate.value.formSchema
    return Array.isArray(schema) ? schema : []
  } catch {
    return []
  }
})

function categoryLabel(val) {
  const map = { HR: '人事审批', FINANCE: '财务审批', PROCUREMENT: '采购审批', ADMIN: '行政审批', OTHER: '其他' }
  return map[val] || val || '-'
}

function categoryTagType(val) {
  const map = { HR: '', FINANCE: 'success', PROCUREMENT: 'warning', ADMIN: 'info', OTHER: 'info' }
  return map[val] || ''
}

function selectTemplate(tpl) {
  selectedTemplate.value = tpl
  // 切换模板时清空已填数据
  formData.title = ''
  formData.formData = {}
}

async function nextStep() {
  if (currentStep.value === 0) {
    if (!selectedTemplate.value) {
      ElMessage.warning('请先选择一个审批模板')
      return
    }
    currentStep.value++
  } else if (currentStep.value === 1) {
    // 校验表单
    if (applyFormRef.value) {
      applyFormRef.value.validate(valid => {
        if (valid) currentStep.value++
      })
    } else {
      currentStep.value++
    }
  }
}

function formatFieldValue(val) {
  if (val === null || val === undefined) return '-'
  if (typeof val === 'object') return JSON.stringify(val)
  return String(val)
}

async function handleSubmit() {
  submitting.value = true
  try {
    const payload = {
      templateId: selectedTemplate.value.id,
      title: formData.title,
      formData: JSON.stringify(formData.formData)
    }
    const result = await submitInstance(payload)
    ElMessage.success('审批申请已提交')
    // 跳转到详情页
    router.push(`/approval/detail/${result.id || result.instanceId}`)
  } catch (e) {
    ElMessage.error(e || '提交失败')
  } finally {
    submitting.value = false
  }
}

async function loadTemplates() {
  loadingTpl.value = true
  try {
    const res = await getTemplates({})
    allTemplates.value = Array.isArray(res) ? res : extractList(res)
  } catch (e) {
    ElMessage.error('加载模板列表失败')
  } finally {
    loadingTpl.value = false
  }
}

onMounted(() => {
  loadTemplates()
})
</script>

<style scoped>
.apply-approval { max-width: 900px; }

.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header span { font-size: 17px; font-weight: 600; }

.step-content { min-height: 300px; }

/* 模板卡片网格 */
.template-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.template-card {
  border: 2px solid #ebeef5;
  border-radius: 12px;
  padding: 22px 18px;
  text-align: center;
  cursor: pointer;
  transition: all 0.25s ease;
  background: #fff;
}
.template-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.15);
  transform: translateY(-2px);
}
.template-card.selected {
  border-color: #409eff;
  background: #ecf5ff;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.2);
}

.tpl-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: linear-gradient(135deg, #409eff, #337ecc);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 12px;
}
.tpl-icon i { font-size: 24px; color: #fff; }

.tpl-name { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 6px; }
.tpl-category { margin-bottom: 6px; }
.tpl-desc { font-size: 12px; color: #909399; line-height: 1.5; }

.empty-hint {
  grid-column: 1 / -1;
  text-align: center;
  color: #c0c4cc;
  padding: 40px 0;
  font-size: 14px;
}

.selected-tpl-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: #f0f9ff;
  border-radius: 8px;
  margin-bottom: 20px;
  font-size: 14px;
  color: #606266;
}
.selected-tpl-info strong { color: #303133; }

.no-fields-hint {
  text-align: center;
  color: #909399;
  padding: 30px 0;
  font-size: 13px;
}

.step-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
  margin-top: 10px;
}

.apply-approval :deep(.el-card) { border-radius: 12px; }
.apply-approval :deep(.el-descriptions__label) { width: 120px; font-weight: 500; }
</style>
