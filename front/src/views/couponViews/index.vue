<template>
  <div class="coupon-management">
    <CommonSearchBar
      v-model="searchForm"
      :fields="searchFields"
      :show-default-buttons="true"
      @search="handleSearch"
      @reset="handleReset"
    >
      <template #right-buttons>
        <el-form-item>
          <el-button type="success" :icon="Plus" @click="openAdd">新增优惠券</el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table :data="couponList" style="width: 100%" v-loading="loading">
        <el-table-column prop="name" label="名称" min-width="160" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.type === 0 ? 'primary' : 'warning'" size="small">
              {{ row.type === 0 ? '满减券' : '折扣券' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优惠" width="120">
          <template #default="{ row }">
            {{ row.type === 0 ? '¥' + row.discount : row.discount + '折' }}
          </template>
        </el-table-column>
        <el-table-column prop="minAmount" label="最低消费" width="120">
          <template #default="{ row }">¥{{ row.minAmount }}</template>
        </el-table-column>
        <el-table-column prop="totalCount" label="发行量" width="80" align="center" />
        <el-table-column prop="remainCount" label="剩余" width="80" align="center">
          <template #default="{ row }">
            <span :class="{ 'low-stock': row.remainCount <= 10 }">{{ row.remainCount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="perLimit" label="每人限领" width="90" align="center" />
        <el-table-column label="有效期" width="340">
          <template #default="{ row }">
            {{ formatDate(row.startTime) }} — {{ formatDate(row.endTime) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button
              :type="row.status === 1 ? 'warning' : 'success'"
              link
              @click="handleToggleStatus(row)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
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
      @page-change="loadData"
      @size-change="handleSizeChange"
    />

    <el-dialog v-model="formVisible" :title="isEdit ? '编辑优惠券' : '新增优惠券'" width="580px">
      <el-form :model="formData" label-width="100px">
        <el-form-item label="名称" required>
          <el-input v-model="formData.name" placeholder="请输入优惠券名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-radio-group v-model="formData.type">
            <el-radio :value="0">满减券</el-radio>
            <el-radio :value="1">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="优惠值" required>
          <el-input-number
            v-model="formData.discount"
            :min="0.01"
            :precision="2"
            :step="formData.type === 0 ? 5 : 0.5"
            :max="formData.type === 0 ? 9999 : 9.99"
            style="width: 200px"
          />
          <span style="margin-left: 8px; color: #999;">{{ formData.type === 0 ? '元（满减金额）' : '折（如 8.5 = 8.5折）' }}</span>
        </el-form-item>
        <el-form-item label="最低消费" required>
          <el-input-number v-model="formData.minAmount" :min="0" :precision="2" :step="10" style="width: 200px" />
          <span style="margin-left: 8px; color: #999;">元</span>
        </el-form-item>
        <el-form-item label="发行总量" required>
          <el-input-number v-model="formData.totalCount" :min="1" :max="999999" :step="100" style="width: 200px" />
          <span style="margin-left: 8px; color: #999;">张</span>
        </el-form-item>
        <el-form-item label="每人限领" required>
          <el-input-number v-model="formData.perLimit" :min="1" :max="99" style="width: 200px" />
          <span style="margin-left: 8px; color: #999;">张</span>
        </el-form-item>
        <el-form-item label="有效期" required>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="formData.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCouponList, createCoupon, updateCoupon, updateCouponStatus, deleteCoupon } from '@/api/couponApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import type { SearchField } from '@/types/common'

const loading = ref(false)
const couponList = ref<any[]>([])
const formVisible = ref(false)
const isEdit = ref(false)
const dateRange = ref<[string, string] | null>(null)
const formData = ref({
  id: undefined as number | undefined,
  name: '',
  type: 0,
  discount: 10,
  minAmount: 0,
  totalCount: 100,
  perLimit: 1,
  startTime: '',
  endTime: '',
  status: 1
})

const searchForm = reactive({
  keyword: '',
  type: '' as any,
  status: '' as any
})

const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '名称', placeholder: '搜索优惠券名称' },
  { type: 'select', prop: 'type', label: '类型', placeholder: '全部', options: [
    { label: '满减券', value: 0 },
    { label: '折扣券', value: 1 }
  ]},
  { type: 'select', prop: 'status', label: '状态', placeholder: '全部', options: [
    { label: '启用', value: 1 },
    { label: '禁用', value: 0 }
  ]}
]

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const formatDate = (date: string) => {
  if (!date) return '-'
  return date.replace('T', ' ').substring(0, 16)
}

let searchTimer: ReturnType<typeof setTimeout> | null = null
const triggerSearch = () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { handleSearch() }, 300)
}

watch(searchForm, () => { triggerSearch() }, { deep: true })

const loadData = async () => {
  loading.value = true
  try {
    const res = await getCouponList()
    if (res.data?.code === 200) {
      let list = res.data.data || []
      if (searchForm.keyword) {
        list = list.filter((c: any) => c.name.indexOf(searchForm.keyword) !== -1)
      }
      if (searchForm.type !== '' && searchForm.type !== null) {
        list = list.filter((c: any) => c.type === searchForm.type)
      }
      if (searchForm.status !== '' && searchForm.status !== null) {
        list = list.filter((c: any) => c.status === searchForm.status)
      }
      couponList.value = list
      pagination.total = list.length
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.current = 1; loadData() }
const handleReset = () => { searchForm.keyword = ''; searchForm.type = ''; searchForm.status = '' }
const handleSizeChange = () => { pagination.current = 1; loadData() }

const openAdd = () => {
  isEdit.value = false
  formData.value = { id: undefined, name: '', type: 0, discount: 10, minAmount: 0, totalCount: 100, perLimit: 1, startTime: '', endTime: '', status: 1 }
  dateRange.value = null
  formVisible.value = true
}

const openEdit = (row: any) => {
  isEdit.value = true
  const start = row.startTime || ''
  const end = row.endTime || ''
  formData.value = { ...row }
  dateRange.value = [start, end] as any
  formVisible.value = true
}

const submitForm = async () => {
  if (!formData.value.name) { ElMessage.warning('请输入名称'); return }
  if (!dateRange.value || !dateRange.value[0] || !dateRange.value[1]) { ElMessage.warning('请选择有效期'); return }
  try {
    const data = {
      ...formData.value,
      startTime: dateRange.value[0].replace(' ', 'T'),
      endTime: dateRange.value[1].replace(' ', 'T')
    }
    if (isEdit.value && formData.value.id) {
      await updateCoupon(formData.value.id, data)
      ElMessage.success('编辑成功')
    } else {
      await createCoupon(data)
      ElMessage.success('创建成功')
    }
    formVisible.value = false
    loadData()
  } catch (e) {
    console.error(e)
  }
}

const handleToggleStatus = async (row: any) => {
  const newStatus = row.status === 1 ? 0 : 1
  try {
    await updateCouponStatus(row.id, newStatus)
    ElMessage.success(newStatus === 1 ? '已启用' : '已禁用')
    loadData()
  } catch (e) {
    console.error(e)
  }
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除优惠券「${row.name}」？删除后不可恢复。`, '确认删除', { type: 'warning' })
    await deleteCoupon(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch {}
}

onMounted(() => { loadData() })
</script>

<style scoped lang="scss">
.coupon-management {
  animation: fadeIn 0.3s ease;
}
.data-table {
  margin-bottom: 20px;
  border-radius: 12px;
}
.low-stock {
  color: #f56c6c;
  font-weight: 600;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
