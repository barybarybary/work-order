<template>
  <div class="apply-expense">
    <el-card>
      <template #header>
        <div class="card-header"><span>报销申请</span></div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" size="default" style="max-width: 760px">
        <el-form-item label="报销类型" prop="expenseType">
          <el-select v-model="form.expenseType" placeholder="请选择报销类型" style="width: 100%">
            <el-option label="差旅费" value="TRAVEL" />
            <el-option label="交通费" value="TRANSPORT" />
            <el-option label="餐饮费" value="MEAL" />
            <el-option label="办公用品" value="OFFICE" />
            <el-option label="业务招待" value="ENTERTAINMENT" />
            <el-option label="培训费用" value="TRAINING" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>

        <el-form-item label="报销金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :min="0"
            :precision="2"
            :step="100"
            :max="999999"
            controls-position="right"
            style="width: 260px"
          />
          <span class="unit-label">元</span>
        </el-form-item>

        <el-form-item label="发生日期" prop="expenseDate">
          <el-date-picker
            v-model="form.expenseDate"
            type="date"
            placeholder="选择费用发生日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="费用说明" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            placeholder="请详细描述费用用途、事由等..."
            maxlength="800"
            show-word-limit
          />
        </el-form-item>

        <!-- 费用明细表格 -->
        <el-form-item label="费用明细">
          <div class="detail-table-wrap">
            <el-table :data="form.items" border size="small" empty-text="暂无明细，可点击下方添加">
              <el-table-column prop="itemName" label="项目名称" min-width="140">
                <template #default="{ row, $index }">
                  <el-input v-model="row.itemName" placeholder="如：机票" size="small" />
                </template>
              </el-table-column>
              <el-table-column prop="itemAmount" label="金额(元)" width="130">
                <template #default="{ row }">
                  <el-input-number v-model="row.itemAmount" :min="0" :precision="2" size="small" controls-position="right" style="width: 110px" />
                </template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="150">
                <template #default="{ row }">
                  <el-input v-model="row.remark" placeholder="备注" size="small" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="70" align="center">
                <template #default="{ $index }">
                  <el-button type="danger" link size="small" @click="removeItem($index)">
                    <i class="el-icon-delete"></i>
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-button type="primary" plain size="small" icon="el-icon-plus" style="margin-top: 8px" @click="addItem">
              添加明细行
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="发票/凭证上传">
          <el-upload
            action="#"
            :auto-upload="false"
            :file-list="fileList"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            multiple
            accept=".pdf,.jpg,.jpeg,.png"
            list-type="picture-card"
          >
            <i class="el-icon-plus"></i>
            <template #tip><div class="upload-tip">支持 jpg/png/pdf，用于发票或收据凭证</div></template>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting" icon="el-icon-check">提交报销</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { submitExpenseReport } from '@/api/expense'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const fileList = ref([])

const form = reactive({
  expenseType: '',
  amount: null,
  expenseDate: '',
  description: '',
  items: [
    { itemName: '', itemAmount: null, remark: '' }
  ]
})

const rules = {
  expenseType: [{ required: true, message: '请选择报销类型', trigger: 'change' }],
  amount: [{ required: true, message: '请输入报销金额', trigger: 'blur' }],
  expenseDate: [{ required: true, message: '请选择费用发生日期', trigger: 'change' }],
  description: [{ required: true, message: '请填写费用说明', trigger: 'blur' }]
}

function addItem() {
  form.items.push({ itemName: '', itemAmount: null, remark: '' })
}

function removeItem(index) {
  if (form.items.length > 1) {
    form.items.splice(index, 1)
  }
}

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
      // 过滤空明细行
      const validItems = form.items.filter(i => i.itemName && i.itemAmount != null)
      const payload = {
        expenseType: form.expenseType,
        amount: form.amount,
        expenseDate: form.expenseDate,
        description: form.description,
        items: validItems,
        attachments: fileList.value.map(f => f.name)
      }
      const result = await submitExpenseReport(payload)
      ElMessage.success('报销申请已提交')
      router.push(`/expense/detail/${result.id || result.reportId}`)
    } catch (e) {
      ElMessage.error(e || '提交失败')
    } finally {
      submitting.value = false
    }
  })
}

function handleReset() {
  if (formRef.value) formRef.value.resetFields()
  form.items = [{ itemName: '', itemAmount: null, remark: '' }]
  fileList.value = []
}
</script>

<style scoped>
.apply-expense { max-width: 880px; }

.card-header span { font-size: 17px; font-weight: 600; }

.unit-label {
  margin-left: 10px;
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.detail-table-wrap { width: 100%; }

.upload-tip {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 4px;
}

.apply-expense :deep(.el-card) { border-radius: 12px; }
.apply-expense :deep(.el-upload--picture-card) { width: 90px; height: 90px; }
.apply-expense :deep(.el-upload-list--picture-card .el-upload-list__item) { width: 90px; height: 90px; }
</style>
