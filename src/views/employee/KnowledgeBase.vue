<template>
  <div class="knowledge-base">
    <!-- 搜索栏 -->
    <el-card class="search-card" :border-radius="10">
      <div class="search-wrapper">
        <el-input
          v-model="keyword"
          placeholder="搜索知识库文章..."
          prefix-icon="Search"
          clearable
          size="large"
          @input="handleSearch"
          @clear="handleSearch"
        />
      </div>
    </el-card>

    <el-card>
      <template #header>
        <span>知识库</span>
      </template>

      <!-- 分类 Tab -->
      <el-tabs v-model="activeCategory" @tab-change="loadArticles">
        <el-tab-pane label="全部" name="" />
        <el-tab-pane v-for="cat in categories" :key="cat" :label="cat" :name="cat" />
      </el-tabs>

      <!-- 文章列表 -->
      <div v-if="articles.length > 0" class="article-list">
        <div
          v-for="article in articles"
          :key="article.id"
          class="article-card"
          @click="openDetail(article)"
        >
          <div class="card-header">
            <h3 class="card-title">{{ article.title }}</h3>
            <el-tag size="small" effect="plain">{{ article.category }}</el-tag>
          </div>
          <p class="card-summary">{{ article.summary }}</p>
          <div class="card-footer">
            <div class="card-stats">
              <span class="stat-item">
                <el-icon><View /></el-icon>
                {{ article.viewCount }}
              </span>
              <span class="stat-item">
                <el-icon><Star /></el-icon>
                {{ article.likeCount }}
              </span>
            </div>
          </div>
        </div>
      </div>

      <el-empty v-else description="暂无相关文章" />
    </el-card>

    <!-- 详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      :title="currentArticle?.title || '文章详情'"
      size="50%"
      direction="rtl"
    >
      <template v-if="currentArticle">
        <div class="detail-content">
          <div class="detail-meta">
            <el-tag>{{ currentArticle.category }}</el-tag>
            <span class="meta-time">发布于 {{ currentArticle.createdAt?.substring(0, 10) }}</span>
          </div>

          <div class="markdown-content" v-html="renderMarkdown(currentArticle.content)" />

          <div class="detail-actions">
            <div class="action-like" @click="handleLike(currentArticle.id)">
              <el-icon :class="{ liked: hasLiked }"><StarFilled /></el-icon>
              <span>点赞 ({{ currentArticle.likeCount }})</span>
            </div>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getKnowledgeArticles, getKnowledgeDetail, likeKnowledgeArticle } from '@/api/knowledge'
import { ElMessage } from 'element-plus'
import { extractList } from '@/utils/format'

const keyword = ref('')
const activeCategory = ref('')
const articles = ref([])
const categories = ref([])
const drawerVisible = ref(false)
const currentArticle = ref(null)
const hasLiked = ref(false)
const pagination = ref({ total: 0 })

let searchTimer = null

async function loadArticles() {
  try {
    const params = {}
    if (activeCategory.value) {
      params.category = activeCategory.value
    }
    if (keyword.value) {
      params.keyword = keyword.value
    }

    const result = await getKnowledgeArticles(params)
    articles.value = extractList(result)
    pagination.value.total = result.total ?? 0
    categories.value = result.categories || []
  } catch (error) {
    console.error('Failed to load articles:', error)
    ElMessage.error('加载文章失败')
  }
}

function handleSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    loadArticles()
  }, 300)
}

async function openDetail(article) {
  try {
    const detail = await getKnowledgeDetail(article.id)
    currentArticle.value = detail
    hasLiked.value = detail.likedByMe || false
    drawerVisible.value = true
  } catch (error) {
    ElMessage.error('加载详情失败')
  }
}

async function handleLike(id) {
  try {
    const result = await likeKnowledgeArticle(id, !hasLiked.value)
    if (currentArticle.value && currentArticle.value.id === id) {
      currentArticle.value.likeCount += hasLiked.value ? -1 : 1
      currentArticle.value.likedByMe = !hasLiked.value
    }
    hasLiked.value = !hasLiked.value
    ElMessage.success(hasLiked.value ? '点赞成功' : '已取消点赞')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

function renderMarkdown(content) {
  if (!content) return ''

  let html = content
  // 代码块（先处理，避免内部内容被其他规则干扰）
    .replace(/```(\w*)\n([\s\S]*?)```/g, '<pre><code class="lang-$1">$2</code></pre>')
    // 标题
    .replace(/^#### (.+)$/gm, '<h4>$1</h4>')
    .replace(/^### (.+)$/gm, '<h3>$1</h3>')
    .replace(/^## (.+)$/gm, '<h2>$1</h2>')
    .replace(/^# (.+)$/gm, '<h1>$1</h1>')
    // 粗体/斜体
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    // 行内代码
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    // 有序列表
    .replace(/^\d+\.\s+(.+)$/gm, '<ol-li>$1</ol-li>')
    // 无序列表
    .replace(/^[-*]\s+(.+)$/gm, '<ul-li>$1</ul-li>')

  // 将连续的 ol-li 包装为 <ol>
  html = html.replace(/(<ol-li>[\s\S]*?<\/ol-li>(?:\n(<ol-li>[\s\S]*?<\/ol-li>))*)/g, (match) => {
    return '<ol>' + match.replace(/<\/?ol-li>/g, (tag) => tag === '<ol-li>' ? '<li>' : '</li>') + '</ol>'
  })
  // 将连续的 ul-li 包装为 <ul>
  html = html.replace(/(<ul-li>[\s\S]*?<\/ul-li>(?:\n(<ul-li>[\s\S]*?<\/ul-li>))*)/g, (match) => {
    return '<ul>' + match.replace(/<\/?ul-li>/g, (tag) => tag === '<ul-li>' ? '<li>' : '</li>') + '</ul>'
  })
  // 清理残留的未匹配标记
  html = html.replace(/<\/?ol-li>/g, '')
  html = html.replace(/<\/?ul-li>/g, '')

  // 段落：双换行变段落，单换行保留
  html = html.split('\n\n').map(block => {
    block = block.trim()
    if (!block) return ''
    // 已是 HTML 块级标签的不再包装
    if (/^<(h[1-6]|ul|ol|li|pre|table|blockquote|p)/.test(block)) return block
    return '<p>' + block.replace(/\n/g, '<br/>') + '</p>'
  }).join('\n')

  return html
}

onMounted(() => {
  loadArticles()
})
</script>

<style scoped lang="scss">
.knowledge-base {
  padding-bottom: 24px;
}

.search-card {
  margin-bottom: 20px;
  border-radius: 10px;

  .search-wrapper {
    max-width: 600px;
    margin: 0 auto;
  }
}

.knowledge-base :deep(.el-card) {
  border-radius: 10px;
}

.article-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;

  @media (max-width: 1200px) {
    grid-template-columns: 1fr;
  }
}

.article-card {
  padding: 18px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.25s ease;

  &:hover {
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
    transform: translateY(-2px);
    border-color: #d9ecff;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 10px;
  }

  .card-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
    margin: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .card-summary {
    color: #606266;
    font-size: 13px;
    line-height: 1.6;
    margin: 0 0 14px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .card-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .card-stats {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  .stat-item {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #909399;

    .el-icon {
      font-size: 14px;
    }
  }
}

// 详情抽屉样式
.detail-content {
  padding: 0;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
  padding: 20px 24px;
  background: linear-gradient(135deg, #f0f7ff 0%, #e8f4fd 100%);
  border-radius: 12px;
  border-left: 4px solid #409eff;

  .el-tag {
    border-radius: 6px;
    font-weight: 600;
    padding: 0 12px;
    height: 28px;
    line-height: 28px;
  }
}

.meta-time {
  font-size: 13px;
  color: #606266;
}

.markdown-content {
  line-height: 2;
  color: #303133;
  font-size: 15px;
  word-wrap: break-word;
  padding: 4px 8px;

  h1, h2, h3, h4 {
    margin-top: 32px;
    margin-bottom: 16px;
    font-weight: 700;
    color: #1a1a1a;
    line-height: 1.5;
  }

  h1 { font-size: 24px; padding-bottom: 12px; border-bottom: 2px solid #e8e8e8; }
  h2 { font-size: 20px; padding-bottom: 8px; border-bottom: 1px solid #f0f0f0; color: #2c3e50; }
  h3 { font-size: 18px; color: #34495e; }
  h4 { font-size: 16px; color: #404040; }

  p {
    margin: 16px 0;
    text-align: justify;
    text-indent: 2em;
  }

  strong { color: #1890ff; font-weight: 600; }
  em { color: #722ed1; }

  code {
    background: linear-gradient(135deg, #f6f8fa 0%, #f0f2f5 100%);
    padding: 3px 8px;
    border-radius: 4px;
    font-size: 13px;
    color: #e74c3c;
    font-family: 'Consolas', 'Monaco', monospace;
    border: 1px solid #e8eaed;
  }

  pre {
    background: #282c34;
    color: #abb2bf;
    padding: 20px 24px;
    border-radius: 10px;
    overflow-x: auto;
    margin: 20px 0;
    font-size: 13px;
    line-height: 1.7;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);

    code {
      background: none;
      color: inherit;
      padding: 0;
      font-size: inherit;
      border: none;
    }
  }

  ul, ol {
    margin: 16px 0;
    padding-left: 28px;
  }

  li {
    margin: 10px 0;
    line-height: 1.9;

    &::marker {
      color: #409eff;
      font-weight: bold;
    }
  }

  ul {
    list-style-type: disc;

    li::marker {
      font-size: 14px;
    }
  }

  ol {
    list-style-type: decimal;

    li::marker {
      color: #409eff;
      font-family: 'Helvetica Neue', sans-serif;
      font-weight: 700;
    }
  }
}

.detail-actions {
  margin-top: 36px;
  padding: 20px 24px;
  background: #fafbfc;
  border-radius: 12px;
  border-top: none;
}

.action-like {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 10px 24px;
  background: linear-gradient(135deg, #fff 0%, #f8fafc 100%);
  border-radius: 24px;
  font-size: 14px;
  color: #606266;
  transition: all 0.3s ease;
  border: 1px solid #e8eaed;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);

  &:hover {
    background: linear-gradient(135deg, #e6f7ff 0%, #d9ecff 100%);
    color: #1890ff;
    border-color: #b3d8ff;
    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.15);
    transform: translateY(-1px);
  }

  .liked {
    color: #faad14;
  }

  .el-icon {
    font-size: 18px;
    transition: transform 0.3s ease;

    &:hover {
      transform: scale(1.15);
    }
  }
}
</style>
