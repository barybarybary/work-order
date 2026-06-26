<template>
  <div class="work-order-accept">
    <el-card v-if="order">
      <template #header>
        <span>工单验收评价</span>
      </template>
      
      <div class="order-summary">
        <h3>{{ order.orderNo }} - {{ order.title }}</h3>
        <p class="solution">处理结果：{{ order.resolution }}</p>
      </div>
      
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="满意度评分">
          <el-rate v-model="form.rating" :max="5" show-score score-template="{value} 分" />
        </el-form-item>

        <el-form-item label="评价内容" prop="ratingComment">
          <textarea v-model="form.ratingComment" rows="4" placeholder="请输入评价内容" class="textarea" />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="submitForm" :loading="loading">提交评价</el-button>
          <el-button @click="goBack">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getWorkOrderDetail, submitRating } from '@/api/workOrder'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const order = ref(null)

const form = reactive({
  rating: 5,
  ratingComment: ''
})

const rules = {
  ratingComment: [{ required: true, message: '请输入评价内容', trigger: 'blur' }]
}

async function loadOrder() {
  const id = route.params.id
  if (!id) return

  try {
    order.value = await getWorkOrderDetail(id)
  } catch (error) {
    console.error('Failed to load order:', error)
  }
}

async function submitForm() {
  if (!formRef.value) return
  
  formRef.value.validate(async (valid) => {
    if (!valid) return
    
    loading.value = true
    try {
      await submitRating(route.params.id, { rating: form.rating, ratingComment: form.ratingComment })
      ElMessage.success('评价提交成功')
      router.push('/work-order/my')
    } catch (error) {
      ElMessage.error(error || '提交失败')
    } finally {
      loading.value = false
    }
  })
}

function goBack() {
  router.back()
}

onMounted(() => {
  loadOrder()
})
</script>

<style scoped>
.work-order-accept {
  max-width: 640px;
  margin: 0 auto;
  padding: 0 16px;
}

.work-order-accept :deep(.el-card) {
  border-radius: 12px;
}

.order-summary {
  margin-bottom: 28px;
  padding: 18px 20px;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px solid #f0f0f0;
}

.order-summary h3 {
  margin: 0 0 12px;
  font-size: 17px;
  color: #1a1a1a;
  font-weight: 600;
}

.solution {
  margin: 0;
  color: #666;
  line-height: 1.7;
  font-size: 14px;
}

.textarea {
  width: 100%;
  min-height: 110px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 12px 16px;
  font-size: 14px;
  line-height: 1.6;
  resize: vertical;
  box-sizing: border-box;
  transition: border-color 0.2s;
}

.textarea:focus {
  outline: none;
  border-color: #1677ff;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}
</style>