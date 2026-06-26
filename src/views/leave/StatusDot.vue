<template>
  <span class="status-dot" :style="{ color: color, background: bg }">{{ label }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ status: { type: String, default: '' } })

const map = {
  DRAFT:   { label:'草稿',     color:'#909399', bg:'#f5f5f5' },
  PENDING:{ label:'待审批',   color:'#1890ff', bg:'#e6f7ff' },
  APPROVING:{label:'审批中',  color:'#1890ff', bg:'#e6f7ff' },
  APPROVED:{label:'已通过',   color:'#52c41a', bg:'#f6ffed' },
  REJECTED:{label:'已驳回',   color:'#ff4d4f', bg:'#fff1f0' },
  CANCELLED:{label:'已撤销', color:'#909399', bg:'#f5f5f5' },
  WITHDRAWN:{label:'已撤回', color:'#909399', bg:'#f5f5f5' },
  PUBLISHED:{label:'已发布',  color:'#52c41a', bg:'#f6ffed' },
  ARCHIVED: {label:'已归档',  color:'#909399', bg:'#f5f5f5' },
}

const info = computed(() => map[props.status] || { label: props.status || '-', color: '#909399', bg: '#f5f5f5' })
const label = computed(() => info.value.label)
const color = computed(() => info.value.color)
const bg = computed(() => info.value.bg)
</script>

<style scoped>
.status-dot { display:inline-block; padding:1px 10px; border-radius:10px; font-size:12px; font-weight:500; }
</style>
