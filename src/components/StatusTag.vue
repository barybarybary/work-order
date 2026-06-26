<template>
  <el-tag 
    :type="tagType" 
    :size="size" 
    :class="[customClass, { 'is-border': border, 'is-dot': showDot }]"
    :style="customStyle"
  >
    <i v-if="showIcon && icon" :class="['el-icon', `el-icon-${icon}`, 'tag-icon']"></i>
    <slot>
      {{ label }}
    </slot>
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    required: true
  },
  map: {
    type: Object,
    default: () => ({})
  },
  size: {
    type: String,
    default: 'small',
    validator: (val) => ['mini', 'small', 'medium', 'large'].includes(val)
  },
  border: {
    type: Boolean,
    default: false
  },
  showDot: {
    type: Boolean,
    default: false
  },
  showIcon: {
    type: Boolean,
    default: false
  },
  customColor: {
    type: String,
    default: ''
  },
  customBgColor: {
    type: String,
    default: ''
  }
})

const label = computed(() => {
  return props.map[props.status]?.label || props.status
})

const icon = computed(() => {
  return props.map[props.status]?.icon || ''
})

const customClass = computed(() => {
  return props.map[props.status]?.class || ''
})

const color = computed(() => {
  return props.customColor || props.map[props.status]?.color || '#909399'
})

const bgColor = computed(() => {
  return props.customBgColor || props.map[props.status]?.bgColor || '#f5f5f5'
})

const customStyle = computed(() => {
  if (props.border) {
    return {
      borderColor: color.value,
      color: color.value,
      backgroundColor: 'transparent'
    }
  }
  return {
    backgroundColor: bgColor.value,
    color: color.value,
    borderColor: 'transparent'
  }
})

const tagType = computed(() => {
  const typeMap = {
    'status-pending': 'info',
    'status-processing': 'warning',
    'status-completed': 'success',
    'status-rejected': 'danger',
    'status-overdue': 'danger',
    'status-cancelled': 'info',
    'priority-normal': 'success',
    'priority-urgent': 'warning',
    'priority-critical': 'danger',
    'user-active': 'success',
    'user-inactive': 'danger'
  }
  return typeMap[customClass.value] || 'info'
})
</script>

<style scoped>
.tag-icon {
  margin-right: 4px;
  font-size: 12px;
}

.is-dot {
  border-radius: 4px;
  padding: 2px 8px;
  min-width: 20px;
  text-align: center;
}

.is-border {
  border-width: 1px;
  border-style: solid;
}

.status-pending {
  background: #e6f7ff;
  color: #1890ff;
}

.status-processing {
  background: #f9f0ff;
  color: #722ed1;
}

.status-completed {
  background: #f6ffed;
  color: #52c41a;
}

.status-rejected {
  background: #fff1f0;
  color: #ff4d4f;
}

.status-overdue {
  background: #fff1f0;
  color: #ff4d4f;
}

.status-cancelled {
  background: #f5f5f5;
  color: #909399;
}

.priority-normal {
  background: #f6ffed;
  color: #52c41a;
}

.priority-urgent {
  background: #fff7e6;
  color: #faad14;
}

.priority-critical {
  background: #fff1f0;
  color: #ff4d4f;
}

.user-active {
  background: #f6ffed;
  color: #52c41a;
}

.user-inactive {
  background: #fff1f0;
  color: #ff4d4f;
}
</style>