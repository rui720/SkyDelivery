<template>
  <el-card class="search-bar" shadow="never">
    <el-form :model="modelValue" inline>
      <template v-for="field in fields" :key="field.prop">
        <el-form-item :label="field.label">
          <el-input
              v-if="field.type === 'input'"
              v-model="modelValue[field.prop]"
              :placeholder="field.placeholder"
              :prefix-icon="field.icon"
              clearable
              @keyup.enter="$emit('search')"
          />

          <el-select
              v-else-if="field.type === 'select'"
              v-model="modelValue[field.prop]"
              :placeholder="field.placeholder"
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

          <el-date-picker
              v-else-if="field.type === 'date'"
              v-model="modelValue[field.prop]"
              type="date"
              :placeholder="field.placeholder || '选择日期'"
              value-format="YYYY-MM-DD"
              clearable
          />

          <slot
              v-else
              :name="`field-${field.prop}`"
              :field="field"
              :value="modelValue[field.prop]"
              :update="updateField"
          />
        </el-form-item>
      </template>

      <el-form-item v-if="showDefaultButtons">
        <el-button type="primary" :icon="Search" @click="$emit('search')">
          搜索
        </el-button>
        <el-button :icon="RefreshRight" @click="$emit('reset')">
          重置
        </el-button>
      </el-form-item>

      <slot name="buttons"></slot>

      <div class="spacer"></div>

      <slot name="right-buttons"></slot>
    </el-form>
  </el-card>
</template>

<script setup lang="ts">
import { Search, RefreshRight } from '@element-plus/icons-vue'

interface SearchField {
  type: 'input' | 'select' | 'date' | 'custom'
  prop: string
  label?: string
  placeholder?: string
  icon?: any
  options?: Array<{ label: string; value: any }>
}

defineProps<{
  fields: SearchField[]
  modelValue: Record<string, any>
  showDefaultButtons?: boolean
}>()

defineEmits<{
  (e: 'search'): void
  (e: 'reset'): void
}>()

const updateField = (prop: string, value: any) => {
  console.log('updateField', prop, value)
}
</script>

<style scoped lang="scss">
.search-bar {
  margin-bottom: 20px;
  border-radius: 12px;

  :deep(.el-card__body) {
    padding: 20px;
  }

  .spacer {
    flex: 1;
  }

  :deep(.el-form) {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }

  :deep(.el-form-item) {
    margin-bottom: 0;
  }

  :deep(.el-form-item__label) {
    font-size: 15px;
    color: #606266;
    font-weight: 500;
  }

  /* 统一输入框和选择框高度 */
  :deep(.el-input__wrapper),
  :deep(.el-select__wrapper) {
    min-height: 36px;
    border-radius: 8px;
  }

  :deep(.el-input__inner) {
    height: 36px;
    line-height: 36px;
    font-size: 14px;
  }

  :deep(.el-select) {
    width: 160px;
  }

  :deep(.el-input) {
    width: 200px;
  }

  /* 统一按钮 */
  :deep(.el-button) {
    min-height: 36px;
    border-radius: 8px;
    font-size: 14px;
    padding: 8px 20px;
  }
}
</style>
