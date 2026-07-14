<template>
  <el-card class="pagination-card" shadow="never">
    <div class="pagination-wrapper">
      <span class="total-info">共 {{ total }} 条数据</span>
      <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          :page-sizes="[5,10, 20, 50, 100]"
          :total="total"
          layout="sizes, prev, pager, next, jumper"
          @update:current-page="handlePageChange"
          @update:page-size="handleSizeChange"
      />
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

interface Props {
  current?: number
  size?: number
  total?: number
}

const props = withDefaults(defineProps<Props>(), {
  current: 1,
  size: 10,
  total: 0
})

const emit = defineEmits<{
  (e: 'update:current', page: number): void
  (e: 'update:size', size: number): void
  (e: 'page-change', page: number): void
  (e: 'size-change', size: number): void
}>()

const currentPage = ref(props.current)
const pageSize = ref(props.size)

watch(() => props.current, (val) => {
  currentPage.value = val
})

watch(() => props.size, (val) => {
  pageSize.value = val
})

const handlePageChange = (page: number) => {
  emit('update:current', page)
  emit('page-change', page)
}

const handleSizeChange = (size: number) => {
  emit('update:size', size)
  emit('size-change', size)
}
</script>

<style scoped lang="scss">
.pagination-card {
  border-radius: 12px;

  :deep(.el-card__body) {
    padding: 16px 20px;
  }

  .pagination-wrapper {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .total-info {
      font-size: 14px;
      color: #606266;
    }

    :deep(.el-pagination) {
      .btn-prev,
      .btn-next,
      .number {
        border-radius: 6px;
        border: 1px solid #d9d9d9;
        margin: 0 2px;
        min-width: 32px;
        height: 32px;
        line-height: 32px;
      }

      .number.active {
        background: #1890ff;
        border-color: #1890ff;
        color: #fff;
      }

      .el-pagination__jump {
        margin-left: 8px;
      }

      .el-pagination__editor.el-input {
        height: 32px;
        .el-input__wrapper {
          min-height: 32px;
          border-radius: 6px;
        }
      }

      .el-select .el-input__wrapper {
        min-height: 32px;
        border-radius: 6px;
      }
    }
  }
}
</style>
