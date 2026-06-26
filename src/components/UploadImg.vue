<template>
  <div class="upload-img">
    <el-upload
      :action="uploadUrl"
      :file-list="fileList"
      :on-change="handleChange"
      :on-remove="handleRemove"
      :before-upload="beforeUpload"
      :limit="limit"
      accept="image/*"
      list-type="picture-card"
      :disabled="disabled"
    >
      <i class="el-icon-plus"></i>
    </el-upload>
    
    <el-dialog v-model="previewVisible" title="图片预览" append-to-body>
      <img :src="previewImage" class="preview-img" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => []
  },
  limit: {
    type: Number,
    default: 5
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue'])

const uploadUrl = ref('#')
const fileList = ref([])
const previewVisible = ref(false)
const previewImage = ref('')

watch(() => props.modelValue, (val) => {
  if (val && val.length > 0) {
    fileList.value = val.map((item, index) => ({
      uid: String(index),
      name: `image_${index + 1}.png`,
      status: 'success',
      url: item
    }))
  } else {
    fileList.value = []
  }
}, { immediate: true })

function handleChange(file, files) {
  fileList.value = files
  const urls = files.filter(f => f.status === 'success').map(f => f.url || f.response?.data?.url)
  emit('update:modelValue', urls)
}

function handleRemove(file, files) {
  fileList.value = files
  const urls = files.filter(f => f.status === 'success').map(f => f.url || f.response?.data?.url)
  emit('update:modelValue', urls)
}

function beforeUpload(file) {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB')
    return false
  }
  return true
}

function handlePreview(file) {
  previewImage.value = file.url
  previewVisible.value = true
}
</script>

<style scoped>
.upload-img {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.el-upload--picture-card {
  width: 100px;
  height: 100px;
}

.preview-img {
  width: 100%;
  max-height: 600px;
  object-fit: contain;
}
</style>