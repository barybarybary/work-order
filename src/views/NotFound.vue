<template>
  <div class="error-page">
    <div class="error-content">
      <div class="error-icon">
        <i class="el-icon-document-delete"></i>
      </div>
      <h1>404</h1>
      <p>页面不存在</p>
      <p class="error-desc">抱歉，您访问的页面不存在或已被删除</p>
      <el-button type="primary" @click="goHome">返回首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.push('/')
}
</script>

<style scoped>
.error-page {
  min-height: 100vh;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
}

.error-content {
  text-align: center;
  padding: 40px;
}

.error-icon {
  width: 120px;
  height: 120px;
  background: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.error-icon i {
  font-size: 64px;
  color: #ff4d4f;
}

h1 {
  font-size: 72px;
  font-weight: bold;
  color: #ff4d4f;
  margin: 0 0 10px;
}

p {
  color: #666;
  font-size: 16px;
  margin: 0 0 10px;
}

.error-desc {
  color: #999;
  font-size: 14px;
  margin-bottom: 30px;
}
</style>