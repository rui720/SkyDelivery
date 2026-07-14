<template>
  <div class="setmeal-management">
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
            新增套餐
          </el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table
          :data="setmealList"
          style="width: 100%"
          v-loading="loading"
      >
        <el-table-column prop="name" label="套餐名称" width="180" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">
            ¥ {{ row.price ? row.price.toFixed(2) : '0.00' }}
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
                @click="handleToggleStatus(row.id, row.status)"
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
        :rules="rules"
        :loading="submitLoading"
        width="700px"
        @submit="onSubmit"
        @close="closeDialog"
    >
      <template #field-setmealDishes>
        <div class="dish-selector">
          <el-select
              v-model="selectedDishId"
              filterable
              remote
              clearable
              reserve-keyword
              placement="bottom-start"
              placeholder="请输入菜品名称搜索"
              :remote-method="searchDish"
              :loading="dishSearchLoading"
              :popper-options="{ modifiers: [{ name: 'flip', enabled: false }] }"
              @focus="handleDishFocus"
              @change="handleDishSelect"
              style="width: 300px"
          >
            <el-option
                v-for="dish in dishOptions"
                :key="dish.id"
                :label="dish.name"
                :value="dish.id"
            >
              <div class="dish-option">
                <span class="dish-name">{{ dish.name }}</span>
                <span class="dish-price">¥{{ dish.price?.toFixed(2) || '0.00' }}</span>
              </div>
            </el-option>
          </el-select>
          <el-button type="primary" @click="addDishToSetmeal" :disabled="!selectedDishId">
            添加菜品
          </el-button>
        </div>

        <div class="price-summary" v-if="formData.setmealDishes && formData.setmealDishes.length > 0">
          <div class="price-item">
            <span class="label">菜品总价：</span>
            <span class="value total-price">¥{{ calculateTotalPrice().toFixed(2) }}</span>
          </div>
          <div class="price-item">
            <span class="label">套餐优惠：</span>
            <el-input-number
                v-model="formData.discount"
                :min="0"
                :max="calculateTotalPrice()"
                :precision="2"
                size="small"
                controls-position="right"
                placeholder="优惠金额"
                style="width: 120px"
            />
          </div>
          <div class="price-item final-price">
            <span class="label">套餐价格：</span>
            <span class="value">¥{{ calculateFinalPrice().toFixed(2) }}</span>
          </div>
        </div>
        <div class="price-summary" v-else>
          <div class="price-item">
            <span class="label">请先添加菜品</span>
            <span class="value">套餐价格将自动计算</span>
          </div>
        </div>

        <el-table
            :data="formData.setmealDishes"
            style="width: 100%; margin-top: 15px"
            v-if="formData.setmealDishes && formData.setmealDishes.length > 0"
            border
        >
          <el-table-column prop="name" label="菜品名称" min-width="150" />
          <el-table-column prop="price" label="价格" width="120">
            <template #default="{ row }">
              ¥{{ row.price ? row.price.toFixed(2) : '0.00' }}
            </template>
          </el-table-column>
          <el-table-column prop="copies" label="份数" width="120">
            <template #default="{ row }">
              <el-input-number
                  v-model="row.copies"
                  :min="1"
                  :max="99"
                  size="small"
                  controls-position="right"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" fixed="right">
            <template #default="{ $index }">
              <el-button type="danger" link @click="removeDish($index)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty
            v-else
            description="暂无菜品，请添加"
            :image-size="80"
        />
      </template>
    </CommonFormDialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, provide } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import CommonFormDialog from '@/components/common/FormDialog/index.vue'
import { useSetmeal } from '@/hooks/setmealHooks'
import { getDishList } from '@/api/dishApi'
import { getCategoryList } from '@/api/categoryApi'
import type { FormInstance } from 'element-plus'
import type { SearchField, FormField } from '@/types/common'

interface DishSimpleVO {
  id: number
  name: string
  price: number
  image: string
  categoryName: string
  status: number
}

interface CategoryOption {
  label: string
  value: number
}

const {
  searchForm,
  pagination,
  setmealList,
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
} = useSetmeal()

// 通过 provide 将响应式 formData 直接传递给 FormDialog，绕过 props 只读代理限制
provide('formModel', formData)

const formDialogRef = ref<{ formRef: FormInstance }>()

const allCategoryOptions = ref<CategoryOption[]>([])
const loadingCategory = ref(false)

const loadAllCategories = async () => {
  if (allCategoryOptions.value.length > 0) return
  
  loadingCategory.value = true
  try {
    const res = await getCategoryList({ type: 2, status: 1 })
    
    if (res.data && Array.isArray(res.data)) {
      allCategoryOptions.value = res.data
        .filter((category: any) => category && category.id && category.name)
        .map((category: any) => ({
          label: category.name,
          value: category.id
        }))
    }
  } catch (error) {
    console.error('加载分类列表失败', error)
    allCategoryOptions.value = []
  } finally {
    loadingCategory.value = false
  }
}

// 页面加载时初始化分类数据
onMounted(() => {
  loadAllCategories()
})

const searchFields = computed<SearchField[]>(() => [
  { type: 'input', prop: 'name', label: '套餐名称', placeholder: '套餐名称' },
  { 
    type: 'select', 
    prop: 'categoryId', 
    label: '分类', 
    placeholder: '请选择分类',
    options: allCategoryOptions.value,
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
  { type: 'input', prop: 'name', label: '套餐名称', placeholder: '请输入套餐名称' },
  { 
    type: 'select', 
    prop: 'categoryId', 
    label: '分类', 
    placeholder: '请选择分类',
    options: allCategoryOptions.value,
    filterable: true,
    clearable: true
  },
  { type: 'image', prop: 'image', label: '图片', dir: 'setmeal' },
  { type: 'textarea', prop: 'description', label: '描述' },
  {
    type: 'radio',
    prop: 'status',
    label: '状态',
    options: [
      { label: '起售', value: 1 },
      { label: '停售', value: 0 }
    ]
  },
  { type: 'custom', prop: 'setmealDishes', label: '套餐菜品' }
])

const selectedDishId = ref<number | null>(null)
const dishOptions = ref<DishSimpleVO[]>([])
const dishSearchLoading = ref(false)

const handleDishFocus = async () => {
  if (dishOptions.value.length === 0) {
    await searchDish('')
  }
}

const searchDish = async (query: string) => {
  dishSearchLoading.value = true
  try {
    const res = await getDishList({ name: query || undefined, status: 1 })
    dishOptions.value = res.data.data || []
  } catch (error) {
    console.error('搜索菜品失败', error)
    dishOptions.value = []
  } finally {
    dishSearchLoading.value = false
  }
}

const handleDishSelect = (dishId: number) => {
  // 选择后不做任何操作，等待用户点击添加按钮
}

const addDishToSetmeal = () => {
  if (!selectedDishId.value) {
    ElMessage.warning('请先选择菜品')
    return
  }

  const dish = dishOptions.value.find(d => d.id === selectedDishId.value)
  if (!dish) {
    ElMessage.error('未找到该菜品')
    return
  }

  const exists = formData.setmealDishes?.some(d => d.dishId === dish.id)
  if (exists) {
    ElMessage.warning('该菜品已添加')
    selectedDishId.value = null
    return
  }

  if (!formData.setmealDishes) {
    formData.setmealDishes = []
  }

  formData.setmealDishes.push({
    dishId: dish.id,
    name: dish.name,
    price: dish.price,
    copies: 1
  })

  selectedDishId.value = null
  ElMessage.success(`已添加菜品「${dish.name}」`)
}

const removeDish = (index: number) => {
  formData.setmealDishes?.splice(index, 1)
}

const calculateTotalPrice = (): number => {
  if (!formData.setmealDishes || formData.setmealDishes.length === 0) {
    return 0
  }
  
  return formData.setmealDishes.reduce((total, dish) => {
    const dishPrice = dish.price || 0
    const copies = dish.copies || 1
    return total + (dishPrice * copies)
  }, 0)
}

const calculateFinalPrice = (): number => {
  const totalPrice = calculateTotalPrice()
  const discount = formData.discount || 0
  const finalPrice = totalPrice - discount
  return Math.max(finalPrice, 0)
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

const onSubmit = () => {
  handleSubmit(formDialogRef.value?.formRef)
}
</script>

<style scoped lang="scss">
.setmeal-management {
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

.dish-selector {
  display: flex;
  gap: 12px;
  align-items: center;
}

.dish-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;

  .dish-name {
    font-weight: 500;
  }

  .dish-price {
    color: #f56c6c;
    font-size: 13px;
  }
}

.price-summary {
  margin-top: 15px;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e9ecef;

  .price-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10px;

    &:last-child {
      margin-bottom: 0;
    }

    .label {
      font-weight: 500;
      color: #495057;
    }

    .value {
      font-weight: 600;
      color: #333;
    }

    &.final-price {
      border-top: 1px solid #dee2e6;
      padding-top: 10px;
      margin-top: 10px;

      .value {
        color: #f56c6c;
        font-size: 16px;
      }
    }

    &.total-price {
      .value {
        color: #67c23a;
      }
    }
  }
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
