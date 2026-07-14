<template>
  <div class="category-management">
    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        :show-default-buttons="true"
        @search="handleSearch"
        @reset="handleReset"
    >
      <template #right-buttons>
        <el-form-item>
          <el-button type="success" :icon="Plus" @click="openAdd">
            新增分类
          </el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table
          :data="categoryList"
          style="width: 100%"
          v-loading="loading"
      >
        <el-table-column prop="name" label="分类名称" width="180" />
        <el-table-column label="分类类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.type === 1 ? 'primary' : 'success'" size="small">
              {{ row.type === 1 ? '菜品分类' : '套餐分类' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" min-width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row.id)">编辑</el-button>
            <el-button
                :type="row.status === 1 ? 'warning' : 'success'"
                link
                @click="handleToggleStatus(row.id, row.status)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button type="danger" link @click="handleDelete(row.id, row.name)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <CommonPagination
        :current="pagination.current"
        :size="pagination.size"
        :total="pagination.total"
        @update:current="pagination.current = $event"
        @update:size="pagination.size = $event"
        @page-change="handlePageChange"
        @size-change="handleSizeChange"
    />

    <CommonFormDialog
        ref="formDialogRef"
        v-model:visible="dialogVisible"
        :title="dialogTitle"
        :fields="formFields"
        :model-value="formData"
        :rules="rules"
        :loading="submitLoading"
        @update:model-value="Object.assign(formData, $event)"
        @submit="onSubmit"
        @close="closeDialog"
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import CommonFormDialog from '@/components/common/FormDialog/index.vue'
import { useCategory } from '@/hooks/categoryHooks'
import type { FormInstance } from 'element-plus'
import type { SearchField, FormField } from '@/types/common'

const {
  searchForm,
  pagination,
  categoryList,
  loading,
  handleSearch,
  handleReset,
  handlePageChange,
  handleSizeChange,

  dialogVisible,
  dialogTitle,
  submitLoading,
  formData,
  rules,
  openAdd,
  openEdit,
  closeDialog,
  handleSubmit,

  handleDelete,
  handleToggleStatus
} = useCategory()

const formDialogRef = ref<{ formRef: FormInstance }>()

const searchFields: SearchField[] = [
  { type: 'input', prop: 'name', label: '分类名称', placeholder: '分类名称' },
  {
    type: 'select',
    prop: 'type',
    label: '分类',
    placeholder: '全部',
    options: [
      { label: '菜品分类', value: 1 },
      { label: '套餐分类', value: 2 }
    ]
  },
  {
    type: 'select',
    prop: 'status',
    label: '状态',
    placeholder: '全部',
    options: [
      { label: '启用', value: 1 },
      { label: '禁用', value: 0 }
    ]
  }
]

const formFields: FormField[] = [
  { type: 'input', prop: 'name', label: '分类名称', placeholder: '请输入分类名称' },
  {
    type: 'select',
    prop: 'type',
    label: '分类类型',
    placeholder: '请选择分类类型',
    options: [
      { label: '菜品分类', value: 1 },
      { label: '套餐分类', value: 2 }
    ]
  },
  { type: 'number', prop: 'sort', label: '排序', min: 0 },
  {
    type: 'radio',
    prop: 'status',
    label: '状态',
    options: [
      { label: '启用', value: 1 },
      { label: '禁用', value: 0 }
    ]
  }
]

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

const onSubmit = () => {
  handleSubmit(formDialogRef.value?.formRef)
}
</script>

<style scoped lang="scss">
.category-management {
  animation: fadeIn 0.3s ease;
}

.data-table {
  margin-bottom: 20px;

  :deep(.el-card__body) {
    padding: 0;
  }

  :deep(.el-table) {
    border-radius: 0 0 12px 12px;
    overflow: hidden;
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

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
