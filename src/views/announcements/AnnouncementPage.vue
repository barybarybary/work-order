<template>
  <div class="announcement-page">
    <el-row :gutter="20">
      <!-- 左侧：已发布公告列表 -->
      <el-col :span="14">
        <el-card>
          <template #header><span>公告列表</span></template>
          <el-table :data="publishedList" border size="small" v-loading="loadingPub" highlight-current-row @row-click="r => viewAnnouncement(r.id)" row-class-name="cursor-pointer">
            <el-table-column prop="id" label="ID" width="55" />
            <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="75" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
            <el-table-column prop="publisherName" label="发布人" width="85" />
            <el-table-column prop="publishedAt" label="发布时间" width="155" />
          </el-table>
          <el-pagination small layout="total,prev,pager,next" :total="pubTotal" v-model:current-page="pubPage" @change="loadPublished" style="margin-top:10px;justify-content:flex-end" />
        </el-card>
      </el-col>

      <!-- 右侧：我的草稿 / 详情 -->
      <el-col :span="10">
        <el-card>
          <template #header>
            <div style="display:flex;align-items:center;justify-content:space-between">
              <span>{{ currentTab === 'mine' ? '我的公告' : currentTab === 'edit' ? '编辑公告' : '公告详情' }}</span>
              <el-button v-if="currentTab !== 'edit'" type="primary" size="small" icon="el-icon-plus" @click="openNew">新建</el-button>
            </div>
          </template>

          <!-- 我的草稿 Tab -->
          <div v-show="currentTab === 'mine'">
            <el-radio-group v-model="mineFilter" size="small" @change="loadMine" style="margin-bottom:10px">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="DRAFT">草稿</el-radio-button>
              <el-radio-button value="PUBLISHED">已发布</el-radio-button>
              <el-radio-button value="ARCHIVED">已归档</el-radio-button>
            </el-radio-group>
            <el-table :data="mineList" border size="small" v-loading="loadingMine" @row-click="r => viewAnnouncement(r.id)">
              <el-table-column prop="title" label="标题" min-width="140" show-overflow-tooltip />
              <el-table-column label="状态" width="75" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
              <el-table-column label="操作" width="150">
                <template #default="{row}">
                  <el-button v-if="row.status==='DRAFT'" link type="primary" size="small" @click.stop="editItem(row)">编辑</el-button>
                  <el-button v-if="row.status==='DRAFT'" link type="success" size="small" @click.stop="handleSubmit(row)">提交</el-button>
                  <el-button v-if="row.status==='SUBMITTED'||row.status==='APPROVING'" link type="warning" size="small" @click.stop="handlePublish(row)">发布</el-button>
                  <el-button v-if="['PUBLISHED','APPROVED'].includes(row.status)" link type="info" size="small" @click.stop="handleArchive(row)">归档</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <!-- 编辑/新建 -->
          <div v-show="currentTab === 'edit'">
            <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="70px" size="default">
              <el-form-item label="标题" prop="title"><el-input v-model="editForm.title" placeholder="公告标题" maxlength="100" show-word-limit /></el-form-item>
              <el-form-item label="内容" prop="content">
                <el-input v-model="editForm.content" type="textarea" :rows="10" placeholder="公告正文..." maxlength="5000" show-word-limit />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="saveDraft" :loading="saving">保存草稿</el-button>
                <el-button type="success" @click="submitForApproval" :loading="saving" v-if="editForm.id">提交审批</el-button>
                <el-button @click="currentTab='mine';loadMine()">取消</el-button>
              </el-form-item>
            </el-form>
          </div>

          <!-- 详情 -->
          <div v-show="currentTab === 'detail'" v-loading="loadingDetail">
            <template v-if="annDetail">
              <h3 style="margin:0 0 10px;font-size:16px">{{ annDetail.title }}</h3>
              <div class="ann-meta">
                <span>发布人：{{ annDetail.publisherName || '-' }}</span>
                <span>状态：<StatusDot :status="annDetail.status" /></span>
              </div>
              <div class="ann-content">{{ annDetail.content }}</div>
              <div class="ann-time">{{ annDetail.publishedAt || annDetail.createdAt }}</div>
            </template>
            <el-empty v-else description="选择一条公告查看详情" :image-size="80" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  getPublishedAnnouncements, getMyAnnouncements, getAnnouncementDetail,
  createAnnouncement, updateAnnouncement, submitAnnouncement, publishAnnouncement, archiveAnnouncement
} from '@/api/business'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusDot from '../leave/StatusDot.vue'

const currentTab = ref('mine')
const saving = ref(false)
const editFormRef = ref(null)
const loadingPub = ref(false), loadingMine = ref(false), loadingDetail = ref(false)

const publishedList = ref([]), pubPage = ref(1), pubTotal = ref(0)
const mineList = ref([]), mineFilter = ref('')
const annDetail = ref(null)

const editForm = reactive({ id: null, title: '', content: '' })
const editRules = { title: [{ required: true, message: '请输入标题' }], content: [{ required: true, message: '请输入内容' }] }

async function loadPublished() {
  loadingPub.value = true
  try {
    const r = await getPublishedAnnouncements({ page: pubPage.value - 1, size: 10 })
    publishedList.value = extractList(r); pubTotal.value = extractTotal(r)
  } catch (e) { /* silent */ } finally { loadingPub.value = false }
}

async function loadMine() {
  loadingMine.value = true
  try {
    const params = { page: 0, size: 50 }
    if (mineFilter.value) params.status = mineFilter.value
    const r = await getMyAnnouncements(params)
    mineList.value = extractList(r)
  } catch (e) { ElMessage.error('加载失败') } finally { loadingMine.value = false }
}

function openNew() {
  Object.assign(editForm, { id: null, title: '', content: '' })
  currentTab.value = 'edit'
}

function editItem(row) {
  Object.assign(editForm, { id: row.id, title: row.title, content: row.content || '' })
  currentTab.value = 'edit'
}

async function saveDraft() {
  if (!editFormRef.value) return
  editFormRef.value.validate(async ok => {
    if (!ok) return
    saving.value = true
    try {
      if (editForm.id) { await updateAnnouncement(editForm.id, editForm); ElMessage.success('草稿已更新') }
      else { const r = await createAnnouncement(editForm); editForm.id = r.id; ElMessage.success('草稿已保存') }
    } catch (e) { ElMessage.error(e || '失败') } finally { saving.value = false }
  })
}

async function submitForApproval() {
  if (!editForm.title || !editForm.content) { ElMessage.warning('请先填写完整'); return }
  try {
    await submitAnnouncement(editForm.id)
    ElMessage.success('已提交审批')
    currentTab.value = 'mine'; loadMine()
  } catch (e) { ElMessage.error(e || '失败') }
}

function viewAnnouncement(id) {
  if (!id) return
  currentTab.value = 'detail'
  loadingDetail.value = true
  getAnnouncementDetail(id).then(r => { annDetail.value = r }).catch(() => ElMessage.error('加载失败')).finally(() => loadingDetail.value = false)
}

async function handleSubmit(row) {
  try { await updateAnnouncement(row.id, { title: row.title, content: row.content }); ElMessage.success('已更新'); loadMine() } catch (e) { ElMessage.error(e || '失败') }
}

async function handlePublish(row) {
  try { await publishAnnouncement(row.id); ElMessage.success('已发布'); loadMine(); loadPublished() } catch (e) { ElMessage.error(e || '失败') }
}

async function handleArchive(row) {
  ElMessageBox.confirm('确定归档该公告？', '提示').then(async () => {
    try { await archiveAnnouncement(row.id); ElMessage.success('已归档'); loadMine(); loadPublished() } catch (e) { ElMessage.error(e || '失败') }
  }).catch(() => {})
}

onMounted(() => { loadPublished(); loadMine() })
</script>

<style scoped>
.announcement-page { }
.cursor-pointer { cursor: pointer }
.ann-meta { display: flex; gap: 16px; font-size: 13px; color: #909399; margin-bottom: 12px }
.ann-content { background: #fafbfc; border-radius: 8px; padding: 16px 20px; line-height: 1.8; color: #606266; white-space: pre-wrap; margin-bottom: 12px }
.ann-time { text-align: right; font-size: 12px; color: #c0c4cc }
</style>
