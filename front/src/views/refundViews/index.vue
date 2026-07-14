<template>
  <div class="refund-management">
    <CommonSearchBar
      v-model="searchForm"
      :fields="searchFields"
      :show-default-buttons="true"
      @search="onSearch"
      @reset="onReset"
    />

    <el-card class="data-table" shadow="never">
      <el-table :data="refundList" style="width: 100%" v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column prop="userName" label="用户" width="100" />
        <el-table-column prop="totalAmount" label="订单金额" width="100">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column prop="refundReason" label="退款原因" min-width="150" show-overflow-tooltip />
        <el-table-column label="退款状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getRefundStatusType(row.refundStatus)" size="small">
              {{ getRefundStatusText(row.refundStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderTime" label="申请时间" width="180">
          <template #default="{ row }">{{ formatDate(row.orderTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="200">
          <template #default="{ row }">
            <el-button
              v-if="row.refundStatus === 0"
              type="success"
              link
              @click="handleApprove(row)"
            >直接退款</el-button>
            <el-button
              v-if="row.refundStatus === 0"
              type="warning"
              link
              @click="handlePickup(row)"
            >骑手上门取货</el-button>
            <el-button
              v-if="row.refundStatus === 0"
              type="danger"
              link
              @click="handleReject(row)"
            >拒绝</el-button>
            <el-button type="primary" link @click="handleViewDetail(row)">详情</el-button>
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
      @size-change="onSizeChange"
    />

    <el-dialog v-model="detailVisible" title="退款详情" width="500px">
      <el-descriptions :column="1" border v-if="currentRefund">
        <el-descriptions-item label="订单号">{{ currentRefund.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="用户">{{ currentRefund.userName }}</el-descriptions-item>
        <el-descriptions-item label="订单金额">¥{{ currentRefund.totalAmount }}</el-descriptions-item>
        <el-descriptions-item label="退款原因">{{ currentRefund.refundReason }}</el-descriptions-item>
        <el-descriptions-item label="退款方式">
          {{ currentRefund.refundType === 1 ? '骑手上门取货' : '仅退款' }}
        </el-descriptions-item>
        <el-descriptions-item v-if="currentRefund.refundType === 1" label="取货状态">
          <el-tag :type="getPickupStatusType(currentRefund.refundPickupStatus)" size="small">
            {{ getPickupStatusText(currentRefund.refundPickupStatus) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="退款状态">
          <el-tag :type="getRefundStatusType(currentRefund.refundStatus)" size="small">
            {{ getRefundStatusText(currentRefund.refundStatus) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ formatDate(currentRefund.orderTime) }}</el-descriptions-item>
        <el-descriptions-item v-if="currentRefund.refundImages" label="凭证图片">
          <div class="refund-images-preview">
            <el-image
              v-for="(img, idx) in currentRefund.refundImages.split(',')"
              :key="idx"
              :src="img"
              :preview-src-list="currentRefund.refundImages.split(',')"
              fit="cover"
              style="width: 80px; height: 80px; margin-right: 8px; border-radius: 4px; cursor: pointer;"
            />
          </div>
        </el-descriptions-item>
        <el-descriptions-item v-if="currentRefund.refundReply" label="商家回复">
          {{ currentRefund.refundReply }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderList, approveRefund, approveRefundWithPickup, rejectRefund, replyRefund } from '@/api/orderApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import { useSearchTable } from '@/hooks/common'
import type { SearchField } from '@/types/common'

const loading = ref(false)
const refundList = ref<any[]>([])
const detailVisible = ref(false)
const currentRefund = ref<any>(null)

const searchFields: SearchField[] = [
  { prop: 'keyword', label: '订单号', type: 'input', placeholder: '搜索订单号' },
  { prop: 'refundStatus', label: '退款状态', type: 'select', placeholder: '全部', options: [
    { label: '待审核', value: 0 },
    { label: '已退款', value: 1 },
    { label: '已拒绝', value: 2 }
  ]}
]

const { searchForm, pagination, handleSearch: onSearch, handleReset: onReset, handlePageChange, handleSizeChange: onSizeChange } = useSearchTable({
  searchForm: { keyword: '', refundStatus: '' },
  fetchData: () => loadData()
})

const getRefundStatusType = (status: number) => {
  const map: Record<number, string> = { 0: 'warning', 1: 'success', 2: 'danger' }
  return map[status] || 'info'
}

const getRefundStatusText = (status: number) => {
  const map: Record<number, string> = { 0: '待审核', 1: '已退款', 2: '已拒绝' }
  return map[status] || '未知'
}

const getPickupStatusType = (status: number) => {
  const map: Record<number, string> = { 0: 'warning', 1: 'primary', 2: 'warning', 3: 'success' }
  return map[status] || 'info'
}

const getPickupStatusText = (status: number) => {
  const map: Record<number, string> = { 0: '待骑手接单', 1: '骑手已接单', 2: '骑手已取货', 3: '商家已确认' }
  return map[status] || '未知'
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const loadData = async () => {
  loading.value = true
  try {
    const params: any = {
      page: pagination.current,
      pageSize: pagination.size,
      keyword: searchForm.keyword || undefined,
      refundStatus: searchForm.refundStatus !== '' && searchForm.refundStatus !== null && searchForm.refundStatus !== undefined
        ? Number(searchForm.refundStatus) : undefined,
      within24h: false
    }
    const res = await getOrderList(params)
    if (res.data?.code === 200) {
      const pageData = res.data.data
      refundList.value = pageData?.list || pageData?.records || []
      pagination.total = pageData?.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { handleSearch(); }
const handleReset = () => { handleReset(); }
const handleSizeChange = (size: number) => { handleSizeChange(size); }

const handleApprove = async (row: any) => {
  try {
    const { value: reply } = await ElMessageBox.prompt('退款备注（可选，将回复给用户）', '直接退款', {
      confirmButtonText: '确定退款',
      cancelButtonText: '取消',
      inputPlaceholder: '输入回复内容（选填）'
    })
    if (reply && reply.trim()) {
      await replyRefund(row.id, reply.trim())
    }
    await approveRefund(row.id)
    ElMessage.success('退款已同意')
    loadData()
  } catch {}
}

const handlePickup = async (row: any) => {
  try {
    const { value: reply } = await ElMessageBox.prompt('退款备注（可选，将回复给用户）', '退款并联系骑手取回', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '输入回复内容（选填）'
    })
    if (reply && reply.trim()) {
      await replyRefund(row.id, reply.trim())
    }
    await approveRefundWithPickup(row.id)
    ElMessage.success('已安排骑手上门取货')
    loadData()
  } catch {}
}

const handleReject = async (row: any) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝退款', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPattern: /.+/,
      inputErrorMessage: '请输入拒绝原因'
    })
    await rejectRefund(row.id, value)
    await replyRefund(row.id, '拒绝原因：' + value)
    ElMessage.success('退款已拒绝')
    loadData()
  } catch {}
}

const handleViewDetail = (row: any) => {
  currentRefund.value = row
  detailVisible.value = true
}

onMounted(() => { loadData() })
</script>

<style scoped lang="scss">
.refund-management {
  padding: 0;
}
.data-table {
  margin-top: 16px;
  border-radius: 8px;
}
</style>
