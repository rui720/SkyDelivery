<template>
  <div class="employee-management">
    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        :show-default-buttons="true"
        @search="handleSearch"
        @reset="handleReset"
    >
      <template #right-buttons>
        <el-form-item>
          <el-button
              v-if="selectedCount > 0"
              type="danger"
              :icon="Delete"
              @click="handleBatchDelete"
          >
            批量删除 ({{ selectedCount }})
          </el-button>
          <el-button v-if="currentRole === 0" type="success" :icon="Plus" @click="openAdd">
            新增员工
          </el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table
          :data="employeeList"
          style="width: 100%"
          v-loading="loading"
          @selection-change="updateSelection"
      >
        <el-table-column type="selection" width="50" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="sex" label="性别" width="80" />
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <el-tag :type="row.role === 0 ? 'danger' : row.role === 1 ? 'warning' : 'info'" size="small">
              {{ row.role === 0 ? '超级管理员' : row.role === 1 ? '管理员' : '普通员工' }}
            </el-tag>
          </template>
        </el-table-column>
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
        <el-table-column label="操作" fixed="right" min-width="280">
          <template #default="{ row }">
            <el-button
                v-if="canManageRow(row)"
                type="primary" link @click="openEdit(row.id)">编辑</el-button>
            <el-button
                v-if="currentRole === 0"
                type="warning" link @click="handleResetPassword(row.id, row.name)">重置密码</el-button>
            <el-button
                v-if="canManageRow(row) && row.role !== 0"
                :type="row.status === 1 ? 'warning' : 'success'"
                link
                @click="handleToggleStatus(row.id, row.status, row.name)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button
                v-if="canManageRow(row) && row.role !== 0"
                type="danger" link @click="handleDelete(row.id, row.name)">删除</el-button>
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
        :rules="formRules"
        :loading="submitLoading"
        @update:model-value="Object.assign(formData, $event)"
        @submit="onSubmit"
        @close="closeDialog"
    >
      <template #field-password="{ value, update }">
        <el-input
            :model-value="value"
            @update:model-value="update('password', $event)"
            :placeholder="isEdit ? '留空则不修改密码' : '请输入密码'"
            type="password"
            autocomplete="new-password"
            show-password
        />
      </template>
    </CommonFormDialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { Delete, Plus } from '@element-plus/icons-vue'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import CommonFormDialog from '@/components/common/FormDialog/index.vue'
import { useEmployee } from '@/hooks/employeeHooks/index.ts'
import { useUserStore } from '@/stores/user.ts'
import type { SearchField, FormField } from '@/types/common'
import type { FormInstance } from 'element-plus'

const userStore = useUserStore()
const currentRole = computed(() => userStore.role)

/** 判断当前用户是否有权操作目标行 */
const canManageRow = (row: { role?: number }) => {
  if (currentRole.value === 0) return true          // 超管：可操作所有人
  if (currentRole.value === 1) return row.role === 2 // 管理员：仅可操作普通员工
  return false                                       // 普通员工：无权操作
}

// 新增时，根据角色过滤可选的创建角色（超管有且只有一个，故不可创建超管）
const availableRoles = computed(() => {
  if (currentRole.value === 0) {
    return [
      { label: '管理员', value: 1 },
      { label: '普通员工', value: 2 }
    ]
  }
  // role=1 仅能创建普通员工
  return [{ label: '普通员工', value: 2 }]
})

// 编辑时是否允许修改角色字段（管理员编辑时，目标一定是普通员工，不可改角色）
const isRoleReadonly = computed(() => currentRole.value === 1 || isEdit.value)

const {
  searchForm,
  pagination,
  employeeList,
  loading,
  handleSearch,
  handleReset,
  handlePageChange,
  handleSizeChange,

  dialogVisible,
  dialogTitle,
  isEdit,
  submitLoading,
  formData,
  formRules,
  openAdd,
  openEdit,
  closeDialog,
  handleSubmit,

  handleDelete,
  handleResetPassword,
  handleToggleStatus,

  selectedCount,
  updateSelection,
  handleBatchDelete
} = useEmployee()

const formDialogRef = ref<{ formRef: FormInstance }>()

const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '关键字', placeholder: '员工姓名/用户名' },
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

const formFields = computed<FormField[]>(() => [
  { type: 'input', prop: 'name', label: '姓名', placeholder: '请输入姓名' },
  { type: 'input', prop: 'username', label: '用户名', placeholder: '请输入用户名' },
  { type: 'custom', prop: 'password', label: '密码' },
  { type: 'input', prop: 'phone', label: '手机号', placeholder: '请输入手机号' },
  {
    type: 'radio',
    prop: 'sex',
    label: '性别',
    options: [
      { label: '男', value: '男' },
      { label: '女', value: '女' }
    ]
  },
  { type: 'input', prop: 'idNumber', label: '身份证号', placeholder: '请输入身份证号（选填）' },
  {
    type: 'radio',
    prop: 'role',
    label: '角色',
    options: availableRoles.value,
    disabled: isRoleReadonly.value
  },
  {
    type: 'switch',
    prop: 'status',
    label: '状态',
    activeText: '启用',
    inactiveText: '禁用',
    activeValue: 1,
    inactiveValue: 0
  }
])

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
.employee-management {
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
