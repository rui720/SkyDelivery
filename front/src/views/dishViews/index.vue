<template>
  <div class="dish-management">
    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        :show-default-buttons="true"
        @search="handleSearch"
        @reset="handleReset"
    >
      <template #right-buttons>
        <el-form-item>
          <el-button type="primary" :icon="Setting" @click="flavorManagerVisible = true">口味管理</el-button>
          <el-button type="success" :icon="Plus" @click="openAdd">新增菜品</el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table
          :data="dishList"
          style="width: 100%"
          v-loading="loading"
      >
        <el-table-column prop="name" label="菜品名称" width="180" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">
            ¥ {{ row.price.toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column label="口味" width="200">
          <template #default="{ row }">
            <el-tag
                v-for="(flavor, index) in row.flavors"
                :key="`${row.id}-${flavor}-${index}`"
                size="small"
                style="margin-right: 4px;"
            >
              {{ flavor }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '起售' : '停售' }}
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
                @click="handleToggleStatus(row.id, row.status, row.name)"
            >
              {{ row.status === 1 ? '停售' : '起售' }}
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
        :rules="formRules"
        :loading="submitLoading"
        width="600px"
        @update:model-value="Object.assign(formData, $event)"
        @submit="onSubmit"
        @close="closeDialog"
    />

    <FlavorManager
        v-model:visible="flavorManagerVisible"
        @saved="onFlavorSaved"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { Plus, Setting } from '@element-plus/icons-vue'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import CommonFormDialog from '@/components/common/FormDialog/index.vue'
import FlavorManager from '@/components/FlavorManager/index.vue'
import { useDish } from '@/hooks/dishHooks/index.ts'
import { getCategoryList } from '@/api/categoryApi'
import { getFlavorList } from '@/api/flavorApi'
import type { SearchField, FormField } from '@/types/common'
import type { FormInstance } from 'element-plus'

interface CategoryOption {
  label: string
  value: number
}

const {
  searchForm,
  pagination,
  dishList,
  loading,
  handleSearch,
  handleReset,
  handlePageChange,
  handleSizeChange,

  dialogVisible,
  dialogTitle,
  submitLoading,
  formData,
  formRules,
  openAdd,
  openEdit,
  closeDialog,
  handleSubmit,

  handleDelete,
  handleToggleStatus
} = useDish()

// 通过 provide 将响应式 formData 直接传递给 FormDialog，绕过 props 只读代理限制
// 已改用 @update:model-value + Object.assign 方案，不再需要 provide/inject

const formDialogRef = ref<{ formRef: FormInstance }>()

const allDishCategoryOptions = ref<CategoryOption[]>([])
const loadingCategory = ref(false)

// 口味管理
const flavorManagerVisible = ref(false)
const allFlavorOptions = ref<{ label: string; value: string }[]>([])

const loadFlavorOptions = async () => {
  try {
    const res = await getFlavorList()
    const flavors: any[] = res.data.data || []
    allFlavorOptions.value = flavors.map(f => ({
      label: f.name,
      value: f.name
    }))
  } catch (error) {
    console.error('加载口味列表失败', error)
    allFlavorOptions.value = []
  }
}

const onFlavorSaved = () => {
  loadFlavorOptions()
}

const loadAllDishCategories = async () => {
  if (allDishCategoryOptions.value.length > 0) return
  
  loadingCategory.value = true
  try {
    const res = await getCategoryList({ type: 1, status: 1 })
    
    if (res.data.data && Array.isArray(res.data.data)) {
      allDishCategoryOptions.value = res.data.data
        .filter((category: any) => category && category.id && category.name)
        .map((category: any) => ({
          label: category.name,
          value: category.id
        }))
    }
  } catch (error) {
    console.error('加载菜品分类列表失败', error)
    allDishCategoryOptions.value = []
  } finally {
    loadingCategory.value = false
  }
}

// 页面加载时初始化分类数据和口味数据
onMounted(() => {
  loadAllDishCategories()
  loadFlavorOptions()
})

const searchFields = computed<SearchField[]>(() => [
  { type: 'input', prop: 'name', label: '菜品名称', placeholder: '菜品名称' },
  {
    type: 'select',
    prop: 'categoryId',
    label: '分类',
    placeholder: '所有分类',
    options: allDishCategoryOptions.value,
    filterable: true,
    clearable: true
  },
  {
    type: 'select',
    prop: 'status',
    label: '状态',
    placeholder: '全部',
    options: [
      { label: '起售', value: 1 },
      { label: '停售', value: 0 }
    ]
  }
])

const formFields = computed<FormField[]>(() => [
  { type: 'input', prop: 'name', label: '菜品名称', placeholder: '请输入菜品名称' },
  {
    type: 'select',
    prop: 'categoryId',
    label: '分类',
    placeholder: '请选择分类',
    options: allDishCategoryOptions.value,
    filterable: true,
    clearable: true
  },
  { type: 'number', prop: 'price', label: '价格', min: 0.01, precision: 2 },
  { type: 'image', prop: 'image', label: '图片', dir: 'dish' },
  {
    type: 'select-multiple',
    prop: 'flavors',
    label: '口味',
    placeholder: '请选择口味',
    options: allFlavorOptions.value
  },
  { type: 'textarea', prop: 'description', label: '描述', placeholder: '请输入菜品描述' },
  {
    type: 'switch',
    prop: 'status',
    label: '状态',
    activeText: '起售',
    inactiveText: '停售',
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
.dish-management {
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
