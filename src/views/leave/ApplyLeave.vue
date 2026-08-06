<template>
  <div class="apply-leave">
    <el-card>
      <template #header>
        <div class="card-header"><span>请假申请</span></div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" size="default" style="max-width: 680px">
        <el-form-item label="审批模板" prop="templateId">
          <el-select v-model="form.templateId" placeholder="请选择审批模板" style="width: 100%">
            <el-option v-for="t in templates" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="请假类型" prop="leaveType">
          <el-select v-model="form.leaveType" placeholder="请选择请假类型" style="width: 100%">
            <el-option label="事假" value="PERSONAL" />
            <el-option label="病假" value="SICK" />
            <el-option label="年假" value="ANNUAL" />
            <el-option label="婚假" value="MARRIAGE" />
            <el-option label="产假/陪产假" value="MATERNITY" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>

        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker
            v-model="form.startDate"
            type="date"
            placeholder="选择开始日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker
            v-model="form.endDate"
            type="date"
            placeholder="选择结束日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="请假天数">
          <el-input-number v-model="form.days" :min="0.5" :step="0.5" :precision="1" :max="365" style="width: 200px" />
          <span class="form-hint">（系统自动计算，可手动调整）</span>
        </el-form-item>

        <el-form-item label="请假原因" prop="reason">
          <el-input
            v-model="form.reason"
            type="textarea"
            :rows="5"
            placeholder="请输入请假原因..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="附件上传">
          <el-upload
            action="#"
            :auto-upload="false"
            :file-list="fileList"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            multiple
            accept=".pdf,.jpg,.jpeg,.png,.doc,.docx"
          >
            <el-button icon="el-icon-upload2">选择文件</el-button>
            <template #tip><div class="upload-tip">支持 pdf/jpg/png/doc/docx，单个不超过 10MB</div></template>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting" icon="el-icon-check">提交申请</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { submitLeaveRequest } from '@/api/business'
import { getAvailableTemplates } from '@/api/approval'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const fileList = ref([])
const templates = ref([])

onMounted(async () => {
  try { templates.value = await getAvailableTemplates() } catch {}
})

const form = reactive({
  templateId: null,
  leaveType: '',
  startDate: '',
  endDate: '',
  days: 1,
  reason: ''
})

const rules = {
  templateId: [{ required: true, message: '请选择审批模板', trigger: 'change' }],
  leaveType: [{ required: true, message: '请选择请假类型', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }],
  reason: [{ required: true, message: '请填写请假原因', trigger: 'blur' }]
}

// 开始/结束时间变化时自动计算天数
watch([() => form.startDate, () => form.endDate], ([start, end]) => {
  if (start && end) {
    const diff = new Date(end).getTime() - new Date(start).getTime()
    if (diff > 0) {
      form.days = Math.round(diff / (1000 * 60 * 60 * 24) * 2) / 2
    }
  }
})

function handleFileChange(file, list) {
  fileList.value = list
}

function handleFileRemove(file, list) {
  fileList.value = list
}

async function handleSubmit() {
  if (!formRef.value) return
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      const payload = {
        templateId: form.templateId,
        leaveType: form.leaveType,
        startDate: form.startDate,
        endDate: form.endDate,
        days: form.days,
        reason: form.reason
      }
      const result = await submitLeaveRequest(payload)
      ElMessage.success('请假申请已提交')
      router.push(`/leave/detail/${result.id || result.requestId}`)
    } catch (e) {
      ElMessage.error(e || '提交失败')
    } finally {
      submitting.value = false
    }
  })
}

function handleReset() {
  if (formRef.value) formRef.value.resetFields()
  fileList.value = []
}
</script>

<style scoped>
.apply-leave { max-width: 800px; }

.card-header span { font-size: 17px; font-weight: 600; }

.form-hint {
  margin-left: 12px;
  font-size: 12px;
  color: #909399;
}

.upload-tip {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 4px;
}

.apply-leave :deep(.el-card) { border-radius: 12px; }
</style>
