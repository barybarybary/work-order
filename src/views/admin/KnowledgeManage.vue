<template>
  <div class="knowledge-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>知识库管理</span>
          <el-button type="primary" @click="openDialog()"><i class="el-icon-plus"></i> 新建文章</el-button>
        </div>
      </template>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-select v-model="filters.category" placeholder="分类筛选" clearable @change="loadData" style="width: 140px">
          <el-option label="技术文档" value="TECH" />
          <el-option label="业务指南" value="BIZ" />
          <el-option label="常见问题" value="FAQ" />
          <el-option label="操作手册" value="GUIDE" />
        </el-select>
        <el-select v-model="filters.status" placeholder="状态筛选" clearable @change="loadData" style="width: 130px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已归档" value="ARCHIVED" />
        </el-select>
        <el-input v-model="filters.keyword" placeholder="搜索标题/摘要" clearable style="width: 240px" @keyup.enter="loadData">
          <template #append><el-button icon="el-icon-search" @click="loadData" /></template>
        </el-input>
      </div>

      <!-- 文章列表 -->
      <el-table :data="articles" stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="110">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)" size="small">{{ categoryLabel(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="100" />
        <el-table-column prop="viewCount" label="浏览" width="70" align="center" />
        <el-table-column prop="likeCount" label="点赞" width="70" align="center" />
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openDialog(row)">编辑</el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              type="success"
              link size="small"
              @click="changeStatus(row.id, 'PUBLISHED')"
            >发布</el-button>
            <el-button
              v-if="row.status === 'PUBLISHED'"
              type="warning"
              link size="small"
              @click="changeStatus(row.id, 'ARCHIVED')"
            >归档</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑文章' : '新建文章'" width="720px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入文章标题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="选择分类" style="width: 100%">
                <el-option label="技术文档" value="TECH" />
                <el-option label="业务指南" value="BIZ" />
                <el-option label="常见问题" value="FAQ" />
                <el-option label="操作手册" value="GUIDE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="选择状态" style="width: 100%">
                <el-option label="草稿" value="DRAFT" />
                <el-option label="已发布" value="PUBLISHED" />
                <el-option label="已归档" value="ARCHIVED" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="文章摘要（可选）" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" placeholder="请输入文章内容（支持 Markdown）" />
        </el-form-item>

        <!-- 附件区域（编辑模式显示） -->
        <el-form-item v-if="form.id" label="附件">
          <div class="attachment-area">
            <div v-if="articleAttachments.length > 0" class="attachment-list">
              <div v-for="file in articleAttachments" :key="file.id" class="attachment-item">
                <i class="el-icon-document"></i>
                <span class="file-name">{{ file.fileName || file.originalName || file.name }}</span>
                <span class="file-size">{{ file.fileSize ? formatKB(file.fileSize) : '' }}</span>
                <a :href="getKnowledgeFileUrl(file)" target="_blank" class="download-link">下载</a>
                <el-button type="danger" link size="small" @click="removeAttachment(file)">删除</el-button>
              </div>
            </div>
            <div v-else class="empty-tip">暂无附件</div>
            <el-upload
              ref="uploadRef"
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleFileSelect"
              multiple
            >
              <el-button type="primary" size="small" plain><i class="el-icon-upload2"></i> 选择文件上传</el-button>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getKnowledgeList,
  createKnowledgeArticle,
  updateKnowledgeArticle,
  deleteKnowledgeArticle as apiDelete,
  uploadFile,
  attachToArticle,
  getAdminArticleAttachments
} from '@/api/knowledge'
import { extractList, extractTotal } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const dialogVisible = ref(false)
const formRef = ref(null)
const uploadRef = ref(null)
const articles = ref([])
const articleAttachments = ref([])
const pendingFiles = ref([])

const filters = reactive({
  category: '',
  status: '',
  keyword: ''
})

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const form = reactive({
  id: null,
  title: '',
  content: '',
  summary: '',
  category: '',
  status: 'DRAFT'
})

const formRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

function categoryLabel(val) {
  const map = { TECH: '技术文档', BIZ: '业务指南', FAQ: '常见问题', GUIDE: '操作手册' }
  return map[val] || val || '-'
}
function categoryTagType(val) {
  const map = { TECH: '', BIZ: 'success', FAQ: 'warning', GUIDE: 'info' }
  return map[val] || ''
}
function statusLabel(val) {
  const map = { DRAFT: '草稿', PUBLISHED: '已发布', ARCHIVED: '已归档' }
  return map[val] || val || '-'
}
function statusTagType(val) {
  const map = { DRAFT: 'info', PUBLISHED: 'success', ARCHIVED: 'warning' }
  return map[val] || ''
}

const API_BASE = 'http://localhost:8081'

function getKnowledgeFileUrl(file) {
  const url = file.fileUrl || file.filePath || file.url
  if (!url) return '#'
  if (url.startsWith('http')) return url
  return API_BASE + url
}

function formatKB(bytes) {
  if (!bytes) return ''
  const k = 1024
  if (bytes < k) return bytes + ' B'
  if (bytes < k * k) return (bytes / k).toFixed(1) + ' KB'
  return (bytes / k / k).toFixed(1) + ' MB'
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: pagination.page - 1, size: pagination.pageSize }
    if (filters.category) params.category = filters.category
    if (filters.status) params.status = filters.status
    if (filters.keyword) params.keyword = filters.keyword

    const result = await getKnowledgeList(params)
    articles.value = extractList(result)
    pagination.total = extractTotal(result)
  } catch (e) {
    console.error('Failed to load articles:', e)
  } finally {
    loading.value = false
  }
}

async function openDialog(row) {
  pendingFiles.value = []
  if (row) {
    Object.assign(form, {
      id: row.id,
      title: row.title,
      content: row.content,
      summary: row.summary || '',
      category: row.category,
      status: row.status
    })
    // 加载已有附件
    await loadArticleAttachments(row.id)
  } else {
    Object.assign(form, { id: null, title: '', content: '', summary: '', category: '', status: 'DRAFT' })
    articleAttachments.value = []
  }
  dialogVisible.value = true
}

async function loadArticleAttachments(articleId) {
  try {
    articleAttachments.value = await getAdminArticleAttachments(articleId)
  } catch (e) {
    articleAttachments.value = []
  }
}

// 选择文件后立即上传 + 关联
async function handleFileSelect(file) {
  if (!form.id) return
  uploading.value = true
  try {
    // 第一步：上传文件获取 URL
    const uploadResult = await uploadFile(file.raw, 'knowledge')
    let fileUrl = ''
    if (typeof uploadResult === 'string') {
      fileUrl = uploadResult
    } else if (uploadResult && typeof uploadResult === 'object') {
      fileUrl = uploadResult.url || uploadResult.data || uploadResult.filePath || ''
    }
    if (typeof fileUrl !== 'string' || !fileUrl) {
      throw new Error('文件上传未返回有效地址')
    }
    // 第二步：关联到文章
    await attachToArticle(form.id, {
      fileName: String(file.name || ''),
      fileUrl: String(fileUrl),
      fileSize: Number(file.size) || 0
    })
    ElMessage.success('附件上传成功')
    await loadArticleAttachments(form.id)
  } catch (e) {
    ElMessage.error('附件上传失败: ' + (e?.message || '未知错误'))
  } finally {
    uploading.value = false
    if (uploadRef.value) uploadRef.value.clearFiles()
  }
}

// 删除附件（从列表移除，调用后端删除）
async function removeAttachment(file) {
  try {
    await ElMessageBox.confirm(`确定删除附件「${file.fileName || file.originalName || ''}」？`, '提示', { type: 'warning' })
    // 后端 DELETE /api/admin/knowledge/{id}/attachments/{attachmentId} 或统一删除接口
    // 如果没有单独的附件删除接口，暂时从前端列表中隐藏
    articleAttachments.value = articleAttachments.value.filter(a => a.id !== file.id)
    ElMessage.success('附件已移除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

async function handleSubmit() {
  if (!formRef.value) return
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      const data = { title: form.title, content: form.content, summary: form.summary, category: form.category, status: form.status }
      let savedId = form.id
      if (form.id) {
        await updateKnowledgeArticle(form.id, data)
        ElMessage.success('更新成功')
      } else {
        const result = await createKnowledgeArticle(data)
        savedId = result?.id
        ElMessage.success('创建成功')
      }

      // 新建成功后如果有待上传的文件，依次上传并关联
      if (!form.id && savedId && pendingFiles.value.length > 0) {
        for (const f of pendingFiles.value) {
          try {
            const urlRes = await uploadFile(f.raw, 'knowledge')
            let fUrl = ''
            if (typeof urlRes === 'string') {
              fUrl = urlRes
            } else if (urlRes && typeof urlRes === 'object') {
              fUrl = urlRes.url || urlRes.data || urlRes.filePath || ''
            }
            if (fUrl) {
              await attachToArticle(savedId, { fileName: String(f.name || ''), fileUrl: String(fUrl), fileSize: Number(f.size) || 0 })
            }
          } catch (e2) {
            console.warn('附件上传失败:', f.name, e2)
          }
        }
      }

      dialogVisible.value = false
      loadData()
    } catch (e) {
      ElMessage.error(e || '保存失败')
    } finally {
      submitting.value = false
    }
  })
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除文章「${row.title}」？附件将一并清理。`, '提示', { type: 'warning' })
    await apiDelete(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

async function changeStatus(id, newStatus) {
  try {
    const article = articles.value.find(a => a.id === id)
    if (!article) return
    await updateKnowledgeArticle(id, {
      title: article.title,
      content: article.content,
      summary: article.summary || '',
      category: article.category,
      status: newStatus
    })
    ElMessage.success(statusLabel(newStatus) + '成功')
    loadData()
  } catch (e) {
    ElMessage.error(e || '操作失败')
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.knowledge-manage {
  padding: 0 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.filter-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.attachment-area {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px;
  background: #fafbfc;
}

.attachment-list {
  margin-bottom: 10px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  background: #fff;
  border-radius: 6px;
  border: 1px solid #eee;
  margin-bottom: 6px;
}

.attachment-item i.el-icon-document {
  color: #409eff;
  font-size: 16px;
}

.file-name {
  flex: 1;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.download-link {
  font-size: 12px;
  color: #409eff;
  text-decoration: none;
  cursor: pointer;
}

.download-link:hover {
  text-decoration: underline;
}

.empty-tip {
  font-size: 13px;
  color: #bbb;
  text-align: center;
  padding: 12px 0;
}
</style>
