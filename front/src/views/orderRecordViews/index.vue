<template>
  <div class="order-record">
    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        :show-default-buttons="true"
        @search="handleSearch"
        @reset="handleReset"
    >
      <template #field-dateRange="{ field, value, update }">
        <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            clearable
            @change="onDateRangeChange"
        />
      </template>

      <template #field-amountRange>
        <div class="amount-range">
          <el-input-number
              v-model="searchForm.minAmount"
              :min="0"
              :precision="2"
              :controls="false"
              placeholder="最低金额"
              size="default"
          />
          <span class="range-separator">-</span>
          <el-input-number
              v-model="searchForm.maxAmount"
              :min="0"
              :precision="2"
              :controls="false"
              placeholder="最高金额"
              size="default"
          />
        </div>
      </template>
    </CommonSearchBar>

    <el-card class="table-card" shadow="never">
      <el-table
          :data="orderRecords"
          stripe
          border
          style="width: 100%"
          @row-click="handleRowClick"
          row-class-name="clickable-row"
      >
        <el-table-column prop="orderNo" label="订单号" width="180" fixed />
        <el-table-column prop="orderTime" label="下单时间" width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.orderTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="userName" label="用户" width="100" />
        <el-table-column prop="userPhone" label="手机号" width="130" />
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="商品金额" width="110" align="right">
          <template #default="{ row }">
            <span v-if="row.dishesAmount !== undefined && row.dishesAmount !== null">¥{{ Number(row.dishesAmount).toFixed(2) }}</span>
            <span v-else class="text-gray">-</span>
          </template>
        </el-table-column>
        <el-table-column label="配送费" width="80" align="right">
          <template #default="{ row }">
            <span v-if="row.deliveryFee !== undefined && row.deliveryFee !== null">¥{{ Number(row.deliveryFee).toFixed(2) }}</span>
            <span v-else class="text-gray">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="实付" width="100" align="right">
          <template #default="{ row }">
            <span class="amount-text">¥{{ row.totalAmount?.toFixed(2) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status, row.refundStatus)" size="small">
              {{ row.status === 6 && row.refundStatus ? getRefundStatusText(row.status, row.refundStatus, row.refundType) : getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payMethod" label="支付方式" width="110" align="center">
          <template #default="{ row }">
            {{ row.payMethod || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="checkoutTime" label="完成时间" width="170">
          <template #default="{ row }">
            {{ row.checkoutTime ? formatDateTime(row.checkoutTime) : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click.stop="openDetail(row)">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <CommonPagination
        :current="page"
        :size="pageSize"
        :total="total"
        @update:current="page = $event"
        @update:size="pageSize = $event"
        @page-change="fetchRecords"
        @size-change="handleSizeChange"
    />

    <el-drawer
        v-model="showDetail"
        :title="`订单详情 - ${currentOrder?.orderNo || ''}`"
        direction="rtl"
        size="520px"
    >
      <template v-if="currentOrder">
        <div class="detail-section">
          <h4 class="section-title">基本信息</h4>
          <div class="detail-grid">
            <div class="detail-item">
              <span class="detail-label">订单号</span>
              <span class="detail-value">{{ currentOrder.orderNo }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">下单时间</span>
              <span class="detail-value">{{ formatDateTime(currentOrder.orderTime) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">完成时间</span>
              <span class="detail-value">{{ currentOrder.checkoutTime ? formatDateTime(currentOrder.checkoutTime) : '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">订单状态</span>
              <el-tag :type="getStatusTagType(currentOrder.status, currentOrder.refundStatus)" size="small">
                {{ currentOrder.status === 6 && currentOrder.refundStatus ? getRefundStatusText(currentOrder.status, currentOrder.refundStatus, currentOrder.refundType) : getStatusText(currentOrder.status) }}
              </el-tag>
            </div>
            <div class="detail-item">
              <span class="detail-label">支付方式</span>
              <span class="detail-value">{{ currentOrder.payMethod || '-' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">订单金额</span>
              <span class="detail-value amount-text">¥{{ currentOrder.totalAmount?.toFixed(2) }}</span>
            </div>
            <div class="detail-item" v-if="currentOrder.dishesAmount !== undefined && currentOrder.dishesAmount !== null">
              <span class="detail-label">商品金额</span>
              <span class="detail-value">¥{{ Number(currentOrder.dishesAmount).toFixed(2) }}</span>
            </div>
            <div class="detail-item" v-if="currentOrder.deliveryFee !== undefined && currentOrder.deliveryFee !== null">
              <span class="detail-label">配送费</span>
              <span class="detail-value">¥{{ Number(currentOrder.deliveryFee).toFixed(2) }}</span>
            </div>
            <div class="detail-item" v-if="currentOrder.discountAmount && Number(currentOrder.discountAmount) > 0">
              <span class="detail-label">优惠</span>
              <span class="detail-value" style="color:#07c160;">-¥{{ Number(currentOrder.discountAmount).toFixed(2) }}</span>
            </div>
          </div>
        </div>

        <div class="detail-section">
          <h4 class="section-title">用户信息</h4>
          <div class="detail-grid">
            <div class="detail-item">
              <span class="detail-label">用户姓名</span>
              <span class="detail-value">{{ currentOrder.userName }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">手机号</span>
              <span class="detail-value">{{ currentOrder.userPhone }}</span>
            </div>
            <div class="detail-item full-width">
              <span class="detail-label">配送地址</span>
              <span class="detail-value">{{ currentOrder.address }}</span>
            </div>
            <div class="detail-item full-width" v-if="currentOrder.remark">
              <span class="detail-label">备注</span>
              <span class="detail-value">{{ currentOrder.remark }}</span>
            </div>
          </div>
        </div>

        <div class="detail-section" v-if="currentOrder.cancelReason || currentOrder.rejectionReason || currentOrder.refundStatus">
          <h4 class="section-title">取消/退款信息</h4>
          <div class="detail-grid">
            <div class="detail-item full-width" v-if="currentOrder.cancelReason">
              <span class="detail-label">取消原因</span>
              <span class="detail-value cancel-reason">{{ currentOrder.cancelReason }}</span>
            </div>
            <div class="detail-item full-width" v-if="currentOrder.rejectionReason">
              <span class="detail-label">拒单原因</span>
              <span class="detail-value cancel-reason">{{ currentOrder.rejectionReason }}</span>
            </div>
            <div class="detail-item full-width" v-if="currentOrder.refundReason">
              <span class="detail-label">退款原因</span>
              <span class="detail-value">{{ currentOrder.refundReason }}</span>
            </div>
            <div class="detail-item" v-if="currentOrder.refundStatus">
              <span class="detail-label">退款状态</span>
              <el-tag :type="currentOrder.refundStatus === 1 ? 'success' : 'danger'" size="small">
                {{ currentOrder.refundStatus === 1 ? (currentOrder.refundType === 1 ? '已退款并取回' : '已退款') : '已拒绝退款' }}
              </el-tag>
            </div>
            <div class="detail-item" v-if="currentOrder.refundPickupStatus !== undefined && currentOrder.refundPickupStatus !== null && currentOrder.refundType === 1">
              <span class="detail-label">取货状态</span>
              <span class="detail-value">{{ ['待骑手接单', '骑手已接单', '骑手已取货', '商家已确认'][currentOrder.refundPickupStatus] || '-' }}</span>
            </div>
            <div class="detail-item full-width" v-if="currentOrder.refundReply">
              <span class="detail-label">商家回复</span>
              <span class="detail-value" style="color:#409eff">{{ currentOrder.refundReply }}</span>
            </div>
            <div class="detail-item full-width" v-if="currentOrder.refundImages">
              <span class="detail-label">退款凭证</span>
              <div class="refund-images">
                <el-image
                  v-for="(img, idx) in currentOrder.refundImages.split(',')"
                  :key="idx"
                  :src="img"
                  :preview-src-list="currentOrder.refundImages.split(',')"
                  fit="cover"
                  style="width: 60px; height: 60px; margin-right: 6px; border-radius: 4px; cursor: pointer;"
                />
              </div>
            </div>
          </div>
        </div>

        <div class="detail-section">
          <h4 class="section-title">订单明细</h4>
          <el-table :data="currentOrder.details" border size="small">
            <el-table-column prop="name" label="商品名称" min-width="150" />
            <el-table-column prop="flavor" label="口味" width="100">
              <template #default="{ row }">
                {{ row.flavor || '-' }}
              </template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="90" align="right">
              <template #default="{ row }">
                ¥{{ row.price?.toFixed(2) }}
              </template>
            </el-table-column>
            <el-table-column prop="number" label="数量" width="70" align="center" />
            <el-table-column prop="amount" label="小计" width="90" align="right">
              <template #default="{ row }">
                ¥{{ row.amount?.toFixed(2) }}
              </template>
            </el-table-column>
            <el-table-column label="类型" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="row.dishId ? 'info' : 'warning'" size="small">
                  {{ row.dishId ? '菜品' : '套餐' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
          <div class="order-total">
            <span>小计：</span>
            <span class="amount-text">¥{{ currentOrder.totalAmount?.toFixed(2) }}</span>
          </div>
          <div class="order-total" v-if="currentOrder.discountAmount && Number(currentOrder.discountAmount) > 0">
            <span>优惠券：</span>
            <span style="color:#07c160;">-¥{{ Number(currentOrder.discountAmount).toFixed(2) }}</span>
            <span v-if="currentOrder.couponName" style="color:#909399;font-size:12px;margin-left:6px;">({{ currentOrder.couponName }})</span>
          </div>
          <div class="order-total" v-if="currentOrder.discountAmount && Number(currentOrder.discountAmount) > 0">
            <span>实付合计：</span>
            <span class="amount-text">¥{{ currentOrder.totalAmount?.toFixed(2) }}</span>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { getOrderRecordList } from '@/api/orderApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import type { SearchField } from '@/types/common'

interface OrderRecordDetail {
  id: number
  name: string
  flavor?: string
  price: number
  number: number
  amount: number
  dishId?: number
  setmealId?: number
}

interface OrderRecord {
  id: number
  orderNo: string
  orderTime: string
  checkoutTime?: string
  userName: string
  userPhone: string
  address: string
  remark?: string
  totalAmount: number
  status: number
  payMethod: string
  cancelReason?: string
  rejectionReason?: string
  refundStatus?: number
  refundReason?: string
  refundReply?: string
  refundImages?: string
  refundType?: number
  refundPickupStatus?: number
  couponName?: string
  dishesAmount?: number
  deliveryFee?: number
  discountAmount?: number
  userCouponId?: number
  details: OrderRecordDetail[]
}

const orderRecords = ref<OrderRecord[]>([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showDetail = ref(false)
const currentOrder = ref<OrderRecord | null>(null)
const dateRange = ref<[string, string] | null>(null)

const searchForm = reactive({
  keyword: '',
  status: '' as string | number,
  refundStatus: '' as string | number,
  dateRange: '',
  minAmount: undefined as number | undefined,
  maxAmount: undefined as number | undefined,
  dishType: '' as string | number
})

const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '搜索', placeholder: '订单号/手机号/用户姓名' },
  {
    type: 'select',
    prop: 'status',
    label: '订单状态',
    placeholder: '全部',
    options: [
      { label: '待接单', value: 1 },
      { label: '备餐中', value: 2 },
      { label: '待取餐', value: 3 },
      { label: '派送中', value: 4 },
      { label: '已完成', value: 5 },
      { label: '已取消', value: 6 }
    ]
  },
  {
    type: 'select',
    prop: 'refundStatus',
    label: '退款状态',
    placeholder: '全部',
    options: [
      { label: '全部', value: '' },
      { label: '已退款', value: 1 },
      { label: '已拒绝', value: 2 }
    ]
  },
  { type: 'custom', prop: 'dateRange', label: '日期范围' },
  { type: 'custom', prop: 'amountRange', label: '金额范围' },
  {
    type: 'select',
    prop: 'dishType',
    label: '商品类型',
    placeholder: '全部类型',
    options: [
      { label: '菜品', value: 1 },
      { label: '套餐', value: 2 }
    ]
  }
]

const onDateRangeChange = (val: [string, string] | null) => {
  dateRange.value = val
}

const getStatusText = (status: number): string => {
  const map: Record<number, string> = {
    1: '待接单',
    2: '备餐中',
    3: '待取餐',
    4: '派送中',
    5: '已完成',
    6: '已取消'
  }
  return map[status] || '未知'
}

const getRefundStatusText = (status: number, refundStatus: number, refundType: number): string => {
  if (status !== 6) return getStatusText(status)
  if (refundStatus === 1) return refundType === 1 ? '已退款并取回' : '已退款'
  if (refundStatus === 2) return '已拒绝退款'
  return '已取消'
}

const getStatusTagType = (status: number, refundStatus?: number): string => {
  if (refundStatus === 1) return 'success'
  if (refundStatus === 2) return 'danger'
  const map: Record<number, string> = {
    1: 'warning',
    2: 'primary',
    3: 'info',
    4: 'primary',
    5: 'success',
    6: 'danger'
  }
  return map[status] || 'info'
}

const formatDateTime = (dateTime: string): string => {
  if (!dateTime) return '-'
  return dateTime.replace('T', ' ').substring(0, 19)
}

// 防抖定时器，避免高频触发搜索
let searchTimer: ReturnType<typeof setTimeout> | null = null
const triggerSearch = () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    handleSearch()
  }, 300)
}

// 监听搜索条件变化 -> 自动触发搜索
watch(searchForm, () => {
  triggerSearch()
}, { deep: true })

watch(dateRange, () => {
  triggerSearch()
})

const fetchRecords = async () => {
  try {
    const params: any = {
      page: page.value,
      pageSize: pageSize.value
    }

    if (searchForm.keyword) {
      params.keyword = searchForm.keyword
    }
    if (searchForm.status !== '' && searchForm.status !== null) {
      params.status = searchForm.status
    }
    if (searchForm.refundStatus !== '' && searchForm.refundStatus !== null) {
      params.refundStatus = searchForm.refundStatus
    }
    if (dateRange.value && dateRange.value[0]) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    if (searchForm.minAmount !== undefined && searchForm.minAmount !== null) {
      params.minAmount = searchForm.minAmount
    }
    if (searchForm.maxAmount !== undefined && searchForm.maxAmount !== null) {
      params.maxAmount = searchForm.maxAmount
    }
    if (searchForm.dishType !== '' && searchForm.dishType !== null) {
      params.dishType = searchForm.dishType
    }

    const res = await getOrderRecordList(params)
    const { data } = res.data
    orderRecords.value = Array.isArray(data?.list || data?.records) ? (data.list || data.records) : []
    total.value = data.total || 0
  } catch (error) {
    console.error('获取订单记录失败:', error)
    orderRecords.value = []
    total.value = 0
  }
}

const handleSearch = () => {
  page.value = 1
  fetchRecords()
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  searchForm.refundStatus = ''
  searchForm.minAmount = undefined
  searchForm.maxAmount = undefined
  searchForm.dishType = ''
  dateRange.value = null
  page.value = 1
  // watch 会自动触发搜索，无需手动调用 fetchRecords
}

const handleSizeChange = () => {
  page.value = 1
  fetchRecords()
}

const handleRowClick = (row: OrderRecord) => {
  openDetail(row)
}

const openDetail = (row: OrderRecord) => {
  currentOrder.value = row
  showDetail.value = true
}

onMounted(() => {
  fetchRecords()
})
</script>

<style scoped lang="scss">
.order-record {
  animation: fadeIn 0.3s ease;
}

.amount-range {
  display: flex;
  align-items: center;
  gap: 8px;

  :deep(.el-input-number) {
    width: 120px;

    .el-input__inner {
      text-align: left;
    }
  }

  .range-separator {
    color: #999;
    font-size: 14px;
  }
}

.table-card {
  margin-bottom: 20px;

  :deep(.el-card__body) {
    padding: 0;
  }

  :deep(.el-table) {
    font-size: 14px;

    .clickable-row {
      cursor: pointer;
    }

    .clickable-row:hover {
      background-color: #f5f7fa;
    }
  }

  .amount-text {
    color: #f56c6c;
    font-weight: 600;
  }
}

.amount-text {
  color: #f56c6c;
  font-weight: 600;
}

.text-gray {
  color: #bfbfbf;
}

.detail-section {
  margin-bottom: 24px;

  .section-title {
    font-size: 15px;
    font-weight: 600;
    color: #303133;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid #ebeef5;
  }
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 24px;

  .detail-item {
    display: flex;
    align-items: flex-start;
    gap: 8px;

    &.full-width {
      grid-column: 1 / -1;
    }

    .detail-label {
      color: #909399;
      font-size: 14px;
      white-space: nowrap;
      min-width: 70px;
    }

    .detail-value {
      color: #303133;
      font-size: 14px;
      word-break: break-all;

      &.cancel-reason {
        color: #f56c6c;
      }
    }
  }
}

.refund-images {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.order-total {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
  padding: 12px 0 0;
  font-size: 15px;
  font-weight: 600;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
