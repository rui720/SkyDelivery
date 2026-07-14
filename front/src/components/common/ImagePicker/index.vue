<template>
  <div class="image-picker" @click="handleClick">
    <!-- 已有图片：显示图片 + 悬浮遮罩 -->
    <div v-if="imageUrl" class="image-wrapper">
      <img :src="displayUrl" class="preview-image" @click.stop="showPreview = true" />
      <div class="image-overlay">
        <div class="overlay-btn preview-btn" @click.stop="showPreview = true" title="预览">
          <el-icon><View /></el-icon>
        </div>
        <div class="overlay-btn delete-btn" @click.stop="handleDelete" title="删除">
          <el-icon><Delete /></el-icon>
        </div>
      </div>
    </div>

    <!-- 没有图片：显示上传区域 -->
    <div v-else class="upload-placeholder">
      <el-icon class="upload-icon"><Plus /></el-icon>
      <span class="upload-text">点击上传图片</span>
    </div>

    <!-- 隐藏的文件上传 -->
    <input
        ref="fileInput"
        type="file"
        accept="image/*"
        style="display: none"
        @change="handleFileChange"
    />

    <!-- 预览弹窗 -->
    <Teleport to="body">
      <div v-if="showPreview" class="preview-overlay" @click="showPreview = false">
        <img :src="displayUrl" class="preview-large" @click.stop />
        <el-icon class="preview-close" @click="showPreview = false"><Close /></el-icon>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { Plus, Delete, View, Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const props = withDefaults(defineProps<{
  modelValue?: string
  dir?: string
}>(), {
  modelValue: '',
  dir: 'dish'
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const fileInput = ref<HTMLInputElement>()
const showPreview = ref(false)
const displayUrl = ref('')

// 获取可显示的 URL
const resolveDisplayUrl = async (raw: string) => {
  if (!raw) {
    displayUrl.value = ''
    return
  }
  if (raw.startsWith('http://') || raw.startsWith('https://')) {
    displayUrl.value = raw
    return
  }
  // 相对路径 → 调用后端获取签名 URL
  try {
    const res = await request.get('/api/common/image/url', { params: { key: raw } })
    if (res.data.code === 200) {
      displayUrl.value = res.data.data
    } else {
      displayUrl.value = raw
    }
  } catch {
    displayUrl.value = raw
  }
}

// 计算当前要显示的原始图片值
const imageUrl = computed(() => props.modelValue)

// 监听 modelValue 变化，更新 displayUrl
watch(() => props.modelValue, (val) => {
  resolveDisplayUrl(val || '')
}, { immediate: true })

// 点击整个组件：有图片则无操作（交给遮罩按钮），无图片则打开文件选择
const handleClick = () => {
  if (!props.modelValue) {
    fileInput.value?.click()
  }
}

// 选择文件后上传
const handleFileChange = async (e: Event) => {
  const target = e.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  // 校验
  if (!file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片文件')
    return
  }
  if (file.size / 1024 / 1024 > 2) {
    ElMessage.error('图片大小不能超过 2MB')
    return
  }

  // 上传
  const formData = new FormData()
  formData.append('file', file)
  formData.append('dir', props.dir)

  try {
    const res = await request.post('/api/common/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data.code === 200) {
      const relativePath = res.data.data
      emit('update:modelValue', relativePath)
      ElMessage.success('图片上传成功')
    } else {
      ElMessage.error('上传失败: ' + (res.data.msg || '未知错误'))
    }
  } catch (err) {
    ElMessage.error('上传失败')
    console.error('Image upload error:', err)
  }

  // 重置 input（允许再次选择同一文件）
  target.value = ''
}

// 删除图片
const handleDelete = async () => {
  const raw = props.modelValue
  if (!raw) return

  // 如果是相对路径，调用后端删除 OSS 上的图片
  if (!raw.startsWith('http://') && !raw.startsWith('https://')) {
    try {
      await request.delete('/api/common/image', { params: { key: raw } })
    } catch {
      // 删除失败不影响清空表单
    }
  }

  emit('update:modelValue', '')
  displayUrl.value = ''
  ElMessage.success('图片已删除')
}
</script>

<style scoped lang="scss">
.image-picker {
  display: inline-block;
  cursor: pointer;
  border-radius: 6px;
  overflow: hidden;
  border: 1px dashed #d9d9d9;
  transition: border-color 0.3s;
  position: relative;

  &:hover {
    border-color: #409eff;
  }
}

.image-wrapper {
  position: relative;
  width: 150px;
  height: 150px;
  overflow: hidden;

  .preview-image {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .image-overlay {
    position: absolute;
    inset: 0;
    background: rgba(0, 0, 0, 0.5);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 24px;
    opacity: 0;
    transition: opacity 0.25s ease;

    &:hover {
      opacity: 1;
    }

    .overlay-btn {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.9);
      display: flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      transition: transform 0.2s, background 0.2s;
      font-size: 20px;
      color: #333;

      &:hover {
        transform: scale(1.1);
      }
    }

    .preview-btn:hover {
      background: #fff;
      color: #409eff;
    }

    .delete-btn:hover {
      background: #fff;
      color: #f56c6c;
    }
  }
}

.upload-placeholder {
  width: 150px;
  height: 150px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #8c939d;

  .upload-icon {
    font-size: 28px;
  }

  .upload-text {
    font-size: 13px;
  }
}

/* 预览遮罩 */
.preview-overlay {
  position: fixed;
  inset: 0;
  z-index: 10000;
  background: rgba(0, 0, 0, 0.75);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;

  .preview-large {
    max-width: 80vw;
    max-height: 80vh;
    object-fit: contain;
    border-radius: 8px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
    cursor: default;
  }

  .preview-close {
    position: absolute;
    top: 24px;
    right: 24px;
    font-size: 32px;
    color: #fff;
    cursor: pointer;
    opacity: 0.7;
    transition: opacity 0.2s;

    &:hover {
      opacity: 1;
    }
  }
}
</style>