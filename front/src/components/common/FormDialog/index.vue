<template>
  <el-dialog
      v-model="visible"
      :title="title"
      :width="width"
      :close-on-click-modal="false"
      @close="handleClose"
  >
    <el-form
        ref="formRef"
        :model="formModel"
        :rules="rules"
        label-width="100px"
        autocomplete="off"
    >
      <template v-for="field in fields" :key="field.prop">
        <el-form-item :label="field.label" :prop="field.prop">
          <el-input
              v-if="field.type === 'input'"
              v-model="formModel[field.prop]"
              :placeholder="field.placeholder"
              :disabled="field.disabled"
          />

          <el-input-number
              v-else-if="field.type === 'number'"
              v-model="formModel[field.prop]"
              :min="field.min"
              :precision="field.precision"
              :placeholder="field.placeholder"
          />

          <el-select
              v-else-if="field.type === 'select'"
              v-model="formModel[field.prop]"
              :placeholder="field.placeholder"
              :disabled="field.disabled"
              :filterable="field.filterable"
              :clearable="field.clearable !== false"
          >
            <el-option
                v-for="opt in field.options"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
            />
          </el-select>

          <el-select
              v-else-if="field.type === 'select-multiple'"
              v-model="formModel[field.prop]"
              multiple
              filterable
              :placeholder="field.placeholder"
          >
            <el-option
                v-for="opt in field.options"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
            />
          </el-select>

          <el-input
              v-else-if="field.type === 'textarea'"
              v-model="formModel[field.prop]"
              type="textarea"
              :rows="field.rows || 3"
              :placeholder="field.placeholder"
          />

          <el-radio-group
              v-else-if="field.type === 'radio'"
              v-model="formModel[field.prop]"
          >
            <el-radio
                v-for="opt in field.options"
                :key="opt.value"
                :value="opt.value"
            >
              {{ opt.label }}
            </el-radio>
          </el-radio-group>

          <el-switch
              v-else-if="field.type === 'switch'"
              v-model="formModel[field.prop]"
              :active-value="field.activeValue || 1"
              :inactive-value="field.inactiveValue || 0"
              :active-text="field.activeText"
              :inactive-text="field.inactiveText"
          />

          <ImagePicker
              v-else-if="field.type === 'image'"
              :model-value="formModel[field.prop]"
              :dir="field.dir || field.prop"
              @update:model-value="formModel[field.prop] = $event"
          />

          <slot
              v-else
              :name="`field-${field.prop}`"
              :field="field"
              :value="formModel[field.prop]"
              :update="(key: string, val: any) => { formModel[key] = val }"
          />
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="loading">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, reactive, inject } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import ImagePicker from '@/components/common/ImagePicker/index.vue'

interface FormField {
  type: 'input' | 'number' | 'select' | 'select-multiple' | 'textarea' | 'radio' | 'switch' | 'image' | 'custom'
  prop: string
  label: string
  placeholder?: string
  disabled?: boolean
  min?: number
  precision?: number
  rows?: number
  dir?: string
  options?: Array<{ label: string; value: any }>
  activeValue?: any
  inactiveValue?: any
  activeText?: string
  inactiveText?: string
  filterable?: boolean
  clearable?: boolean
}

const props = withDefaults(defineProps<{
  visible: boolean
  title: string
  fields: FormField[]
  modelValue: Record<string, any>
  rules?: FormRules
  loading?: boolean
  width?: string
}>(), {
  loading: false,
  width: '500px'
})

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'update:modelValue', value: Record<string, any>): void
  (e: 'submit'): void
  (e: 'close'): void
}>()

const formRef = ref<FormInstance>()
const visible = ref(props.visible)

// 尝试注入父组件提供的响应式 formModel（绕过 props 只读代理限制）
const injectedModel = inject<Record<string, any> | null>('formModel', null)

// 如果有注入的 model，直接使用（它是父组件的响应式 formData，修改直接同步到父组件）
// 否则创建本地响应式副本，修改后通过 emit update:modelValue 通知父组件
const formModel: Record<string, any> = (() => {
  if (injectedModel) {
    return injectedModel
  }
  // 兼容模式：创建本地响应式副本
  const local = reactive<Record<string, any>>({})
  // 从 props 同步到本地
  watch(() => props.modelValue, (val) => {
    if (val) Object.assign(local, val)
  }, { deep: true, immediate: true })
  // 本地变更同步回父组件
  watch(local, (val) => {
    emit('update:modelValue', { ...val })
  }, { deep: true })
  return local
})()

watch(() => props.visible, (val) => {
  visible.value = val
})

watch(visible, (val) => {
  emit('update:visible', val)
})

const handleClose = () => {
  formRef.value?.clearValidate()
  formRef.value?.resetFields()
  visible.value = false
  emit('close')
}

const handleSubmit = () => {
  emit('submit')
}

defineExpose({ formRef })
</script>

<style scoped lang="scss">
:deep(.el-dialog) {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);

  .el-dialog__header {
    background: #f5f7fa;
    padding: 16px 20px;
    margin: 0;
    border-bottom: 1px solid #e8e8e8;

    .el-dialog__title {
      font-size: 16px;
      font-weight: 600;
      color: #333;
    }
  }

  .el-dialog__body {
    padding: 20px;
  }

  .el-dialog__footer {
    padding: 16px 20px;
    border-top: 1px solid #e8e8e8;
    text-align: right;
  }
}

:deep(.el-form-item) {
  margin-bottom: 16px;

  .el-form-item__label {
    color: #333;
    font-weight: 500;
  }

  .el-input,
  .el-select {
    width: 100%;
  }
}

:deep(.el-radio-group) {
  display: flex;
  gap: 16px;
}

:deep(.el-switch) {
  --el-switch-on-color: #52c41a;
  --el-switch-off-color: #ff4d4f;
}
</style>