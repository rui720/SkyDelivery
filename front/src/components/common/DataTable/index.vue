<template>
  <el-card class="data-table" shadow="never">
    <el-table
        :data="data"
        style="width: 100%"
        v-loading="loading"
    >
      <el-table-column
          v-for="col in columns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :width="col.width"
          :fixed="col.fixed"
      >
        <template #default="{ row }">
          <span v-if="col.type === 'text'">{{ row[col.prop] }}</span>

          <span v-else-if="col.type === 'currency'">
            ¥ {{ row[col.prop]?.toFixed(2) || '0.00' }}
          </span>

          <el-tag
              v-else-if="col.type === 'status'"
              :type="getStatusType(row[col.prop], col.statusMap)"
              size="small"
          >
            {{ getStatusText(row[col.prop], col.statusMap) }}
          </el-tag>

          <span v-else-if="col.type === 'datetime'">
            {{ formatDate(row[col.prop]) }}
          </span>

          <slot v-else :name="`column-${col.prop}`" :row="row">
            {{ row[col.prop] }}
          </slot>
        </template>
      </el-table-column>

      <el-table-column label="操作" fixed="right" :width="actionWidth" v-if="showActions">
        <template #default="{ row }">
          <slot name="actions" :row="row">
            <el-button type="primary" link @click="$emit('edit', row)">编辑</el-button>
            <el-button type="danger" link @click="$emit('delete', row)">删除</el-button>
          </slot>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
interface TableColumn {
  prop: string
  label: string
  width?: number
  type?: 'text' | 'currency' | 'status' | 'datetime' | 'custom'
  fixed?: string
  statusMap?: Record<number, { text: string; type: string }>
}

const props = withDefaults(defineProps<{
  columns: TableColumn[]
  data: any[]
  loading?: boolean
  showActions?: boolean
  actionWidth?: number
}>(), {
  data: () => [],
  loading: false,
  showActions: true,
  actionWidth: 200
})

defineEmits<{
  (e: 'edit', row: any): void
  (e: 'delete', row: any): void
}>()

const getStatusType = (status: number, statusMap?: Record<number, { text: string; type: string }>) => {
  if (statusMap && statusMap[status]) {
    return statusMap[status].type
  }
  return status === 1 ? 'success' : 'danger'
}

const getStatusText = (status: number, statusMap?: Record<number, { text: string; type: string }>) => {
  if (statusMap && statusMap[status]) {
    return statusMap[status].text
  }
  return status === 1 ? '启用' : '禁用'
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  }).replace(/\//g, '-')
}
</script>

<style scoped lang="scss">
.data-table {
  margin-bottom: 20px;

  :deep(.el-card__body) {
    padding: 0;
  }

  :deep(.el-table) {
    border-radius: 0 0 12px 12px;
    overflow: hidden;
  }

  :deep(.el-table__header) {
    background: #fafafa;
  }

  :deep(.el-table th) {
    background: #f5f5f5;
    color: #333;
    font-weight: 600;
  }

  :deep(.el-table td) {
    border-bottom: 1px solid #f0f0f0;
  }

  :deep(.el-button--link) {
    padding: 0 8px;
    font-size: 12px;
  }
}
</style>
