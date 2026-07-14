<template>
  <div class="user-management">
    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        @search="handleSearch"
        @reset="handleReset"
    />

    <CommonDataTable
        :columns="tableColumns"
        :data="userList"
        :loading="loading"
        :show-actions="false"
    >
      <template #column-avatar="{ row }">
        <el-avatar v-if="row.avatar" :src="row.avatar" :size="40" />
        <el-avatar v-else :size="40">{{ row.name?.charAt(0) || 'U' }}</el-avatar>
      </template>

      <template #column-sex="{ row }">
        <el-tag :type="row.sex === '男' ? 'primary' : 'danger'" size="small">
          {{ row.sex || '未知' }}
        </el-tag>
      </template>
    </CommonDataTable>

    <CommonPagination
        :current="pagination.current"
        :size="pagination.size"
        :total="pagination.total"
        @update:current="pagination.current = $event"
        @update:size="pagination.size = $event"
        @page-change="handlePageChange"
        @size-change="handleSizeChange"
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonDataTable from '@/components/common/DataTable/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import { useUserList } from '@/hooks/userHooks'
import type { SearchField, TableColumn } from '@/types/common'

const {
  searchForm,
  pagination,
  userList,
  loading,
  handleSearch,
  handleReset,
  handlePageChange,
  handleSizeChange
} = useUserList()

const searchFields: SearchField[] = [
  { type: 'input', prop: 'name', placeholder: '用户姓名' },
  { type: 'input', prop: 'phone', placeholder: '手机号' },
  {
    type: 'select',
    prop: 'sex',
    placeholder: '性别',
    options: [
      { label: '男', value: '男' },
      { label: '女', value: '女' }
    ]
  }
]

const tableColumns: TableColumn[] = [
  { prop: 'avatar', label: '头像', width: 80, type: 'custom' },
  { prop: 'name', label: '姓名', width: 120 },
  { prop: 'phone', label: '手机号', width: 150 },
  { prop: 'sex', label: '性别', width: 80, type: 'custom' },
  { prop: 'idNumber', label: '身份证号', width: 180 },
  { prop: 'createTime', label: '注册时间', width: 180, type: 'datetime' }
]
</script>

<style scoped lang="scss">
.user-management {
  padding: 20px;
}
</style>
