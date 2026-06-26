<template>
  <div class="work-order-process">
    <el-card v-if="order">
      <template #header>
        <div class="header-info">
          <span class="order-id">{{ order.orderNo }}</span>
          <el-tag :class="statusMap[order.status]?.class" size="small">{{ statusMap[order.status]?.label }}</el-tag>
        </div>
      </template>
      
      <div class="order-info">
        <h2 class="order-title">{{ order.title }}</h2>
        
        <div class="info-row">
          <div class="info-item">
            <span class="label">故障类型</span>
            <span class="value">{{ order.type }}</span>
          </div>
          <div class="info-item">
            <span class="label">紧急程度</span>
            <el-tag :class="priorityMap[order.priority]?.class" size="small">{{ priorityMap[order.priority]?.label }}</el-tag>
          </div>
          <div class="info-item">
            <span class="label">提交人</span>
            <span class="value">{{ order.creatorName }}</span>
          </div>
        </div>
      </div>
      
      <div class="section">
        <h3>问题描述</h3>
        <p>{{ order.content }}</p>
      </div>
      
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" v-if="order.status === 'PROCESSING'">
        <el-form-item label="处理结果" prop="resolution">
          <textarea v-model="form.resolution" rows="5" placeholder="请填写处理结果/解决方案" class="textarea" />
        </el-form-item>

        <el-form-item label="备注" prop="remark">
          <textarea v-model="form.remark" rows="3" placeholder="请填写备注信息（可选）" class="textarea" />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="completeOrder">完结工单</el-button>
          <el-button type="warning" @click="showRejectModal = true">驳回工单</el-button>
        </el-form-item>
      </el-form>
      
      <div v-if="order.status === 'PENDING'" class="pending-tip">
        <el-alert title="此工单尚未接单，请先接单后再处理" type="info" />
        <el-button type="primary" @click="acceptOrder">立即接单</el-button>
      </div>
      
      <div class="comments-section">
        <h3>沟通记录</h3>
        <div v-if="order.comments && order.comments.length > 0" class="comments-list">
          <div v-for="comment in order.comments" :key="comment.id" class="comment-item">
            <div class="comment-header">
              <span class="comment-user">{{ comment.userName }}</span>
              <span class="comment-time">{{ comment.createdAt }}</span>
            </div>
            <p class="comment-content">{{ comment.content }}</p>
          </div>
        </div>
        <div v-else class="empty-comments">暂无沟通记录</div>
        
        <div class="comment-input">
          <el-input v-model="commentText" placeholder="输入留言内容" @keyup.enter="submitComment" />
          <el-button type="primary" @click="submitComment">发送</el-button>
        </div>
      </div>
    </el-card>
    
    <el-dialog title="驳回工单" v-model="showRejectModal">
      <el-form :model="rejectForm" label-width="80px">
        <el-form-item label="处理结果" prop="resolution">
          <textarea v-model="rejectForm.resolution" rows="4" placeholder="请填写驳回原因/处理结果" class="textarea" />
        </el-form-item>
        <el-form-item label="备注">
          <textarea v-model="rejectForm.remark" rows="3" placeholder="请提供备注信息（可选）" class="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRejectModal = false">取消</el-button>
        <el-button type="danger" @click="rejectOrder">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getWorkOrderDetail, completeWorkOrder, rejectWorkOrder, acceptWorkOrder, addComment } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, PRIORITY_LEVEL_MAP } from '@/utils/dict'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const order = ref(null)
const commentText = ref('')
const showRejectModal = ref(false)

const form = reactive({
  resolution: '',
  remark: ''
})

const rejectForm = reactive({
  resolution: '',
  remark: ''
})

const rules = {
  resolution: [{ required: true, message: '请填写处理结果', trigger: 'blur' }]
}

const statusMap = WORK_ORDER_STATUS_MAP
const priorityMap = PRIORITY_LEVEL_MAP

async function loadOrder() {
  const id = route.params.id
  if (!id) return
  
  try {
    order.value = await getWorkOrderDetail(id)
  } catch (error) {
    console.error('Failed to load order:', error)
  }
}

async function acceptOrder() {
  try {
    await acceptWorkOrder(order.value.id)
    ElMessage.success('接单成功')
    loadOrder()
  } catch (error) {
    ElMessage.error(error || '接单失败')
  }
}

async function completeOrder() {
  if (!formRef.value) return
  
  formRef.value.validate(async (valid) => {
    if (!valid) return
    
    try {
      await completeWorkOrder(order.value.id, { resolution: form.resolution, remark: form.remark })
      ElMessage.success('工单已完结')
      router.push('/work-order/todo')
    } catch (error) {
      ElMessage.error(error || '操作失败')
    }
  })
}

async function rejectOrder() {
  if (!rejectForm.resolution.trim()) {
    ElMessage.warning('请填写驳回原因/处理结果')
    return
  }

  try {
    await rejectWorkOrder(order.value.id, { resolution: rejectForm.resolution, remark: rejectForm.remark })
    ElMessage.success('工单已驳回')
    showRejectModal.value = false
    router.push('/work-order/todo')
  } catch (error) {
    ElMessage.error(error || '操作失败')
  }
}

async function submitComment() {
  if (!commentText.value.trim() || !order.value) return
  
  try {
    await addComment(order.value.id, {
      content: commentText.value
    })
    commentText.value = ''
    loadOrder()
    ElMessage.success('留言成功')
  } catch (error) {
    ElMessage.error(error || '留言失败')
  }
}

onMounted(() => {
  loadOrder()
})
</script>

<style scoped>
.work-order-process {
  max-width: 920px;
  margin: 0 auto;
  padding: 0 16px;
}

.work-order-process :deep(.el-card) {
  border-radius: 12px;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.order-id {
  font-weight: 700;
  font-size: 17px;
  color: #1a1a1a;
}

.order-title {
  font-size: 21px;
  margin: 0 0 24px;
  color: #1a1a1a;
  font-weight: 600;
}

.info-row {
  display: flex;
  gap: 40px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.info-item .label {
  font-size: 12px;
  color: #aaa;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  font-weight: 500;
}

.info-item .value {
  font-size: 15px;
  color: #333;
  font-weight: 500;
}

.section {
  margin: 24px 0;
  padding: 18px 20px;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px solid #f0f0f0;
}

.section h3 {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: #444;
}

.section p {
  margin: 0;
  line-height: 1.7;
  color: #555;
}

.pending-tip {
  padding: 28px;
  text-align: center;
  background: #f0f5ff;
  border-radius: 10px;
}

.comments-section {
  margin-top: 28px;
  padding-top: 24px;
  border-top: 1px solid #f0f0f0;
}

.comments-section h3 {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: #444;
}

.comments-list {
  margin-bottom: 16px;
}

.comment-item {
  padding: 14px 16px;
  background: #fafbfc;
  border-radius: 10px;
  margin-bottom: 10px;
  border: 1px solid #f0f0f0;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.comment-user {
  font-weight: 600;
  font-size: 14px;
  color: #333;
}

.comment-time {
  font-size: 12px;
  color: #bbb;
}

.comment-content {
  margin: 0;
  color: #555;
  line-height: 1.6;
}

.empty-comments {
  text-align: center;
  padding: 32px;
  color: #bbb;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px dashed #e0e0e0;
  margin-bottom: 16px;
  font-size: 13px;
}

.comment-input {
  display: flex;
  gap: 12px;
}

.comment-input .el-input {
  flex: 1;
}

.textarea {
  width: 100%;
  min-height: 100px;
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

.work-order-process :deep(.el-dialog) {
  border-radius: 12px;
}
</style>