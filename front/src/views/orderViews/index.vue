<template>
  <div class="order-management">
    <div class="ws-status" :class="wsConnected ? 'online' : 'offline'">
      <span class="ws-dot"></span>
      <span class="ws-text">{{ wsConnected ? '来单提醒已连接' : '来单提醒未连接' }}</span>
    </div>

    <CommonSearchBar
        v-model="searchForm"
        :fields="searchFields"
        :show-default-buttons="true"
        @search="searchOrders"
        @reset="resetSearch"
    />

    <OrderTabs
        :active-tab="activeTab"
        :statistics="statistics"
        @switch="switchTab"
    />

    <div class="order-list">
      <template v-if="filteredOrders.length > 0">
        <OrderCard
            v-for="order in filteredOrders"
            :key="order.id"
            :order="order"
            :status-class="getStatusClass(order.status)"
            :status-text="getStatusText(order.status)"
            @accept="handleAccept"
            @reject="openRejectModal"
            @view="viewDetail"
            @print="printReceipt"
            @cook-complete="handleCookComplete"
            @remind="handleRemind"
        />
      </template>

      <div class="empty-state" v-else>
        <i class="empty-icon">📭</i>
        <p>暂无订单数据</p>
      </div>
    </div>

    <CommonPagination
        :current="page"
        :size="pageSize"
        :total="total"
        @update:current="page = $event"
        @update:size="pageSize = $event"
        @page-change="handleCurrentChange"
        @size-change="handleSizeChange"
    />

    <OrderModals
        :show-reject="showRejectModal"
        :show-drawer="showDetailDrawer"
        :reason="rejectReason"
        :order="currentOrder"
        :status-class="currentOrder ? getStatusClass(currentOrder.status) : ''"
        :status-text="currentOrder ? getStatusText(currentOrder.status) : ''"
        @update:reason="rejectReason = $event"
        @close-reject="closeRejectModal"
        @confirm-reject="confirmReject"
        @close-drawer="closeDetailDrawer"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref, reactive, watch } from 'vue'
import { getOrderListFunction, useOrderData } from '@/hooks/orderHooks/useOrderData'
import { useOrderFilter } from '@/hooks/orderHooks/useOrderFilter'
import { useOrderActions } from '@/hooks/orderHooks/useOrderActions'
import { useOrderWebSocket } from '@/hooks/orderHooks/useOrderWebSocket'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import OrderTabs from '@/views/orderViews/OrderTabs.vue'
import OrderCard from '@/views/orderViews/OrderCard.vue'
import OrderModals from '@/views/orderViews/OrderModals.vue'
import type { SearchField } from '@/types/common'

const { statistics, getOrderStatus } = useOrderData()

let {
  activeTab,
  page,
  pageSize,
  filteredOrders,
  total,
  switchTab,
  searchOrders: doSearch,
  resetSearch: doReset,
  handleSizeChange,
  handleCurrentChange,
  searchKeyword,
  searchDate,
  fetchOrders
} = useOrderFilter()

const searchForm = reactive({
  keyword: '',
  date: ''
})

const handleNewOrder = () => {
  fetchOrders()
  getOrderStatus()
}

const handleOrderStatusChange = () => {
  fetchOrders()
  getOrderStatus()
}

const {
  connected: wsConnected,
  connect: wsConnect,
  disconnect: wsDisconnect
} = useOrderWebSocket({ onNewOrder: handleNewOrder, onOrderStatusChange: handleOrderStatusChange })

watch(() => searchForm.keyword, (val) => {
  searchKeyword.value = val
})

watch(() => searchForm.date, (val) => {
  searchDate.value = val
})

const {
  showRejectModal,
  showDetailDrawer,
  rejectReason,
  currentOrder,
  getStatusClass,
  getStatusText,
  handleAccept,
  openRejectModal,
  confirmReject,
  closeRejectModal,
  printReceipt,
  handleCookComplete,
  handleRemind,
  viewDetail,
  closeDetailDrawer,
  setRefreshCallback
} = useOrderActions()

const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '搜索', placeholder: '订单号/手机号/用户姓名' },
  { type: 'date', prop: 'date', label: '日期', placeholder: '选择日期' }
]

const searchOrders = () => {
  searchKeyword.value = searchForm.keyword
  searchDate.value = searchForm.date
  doSearch()
}

const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.date = ''
  doReset()
}

onMounted(() => {
  setRefreshCallback(fetchOrders)
  getOrderListFunction({
    page: page.value,
    pageSize: pageSize.value,
    within24h: true
  })
  wsConnect()
})

onUnmounted(() => {
  wsDisconnect()
})
</script>

<style scoped lang="scss">
.order-management {
  animation: fadeIn 0.3s ease;
}

.ws-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  margin-bottom: 16px;
  transition: all 0.3s;

  &.online {
    background: #f0f9eb;
    color: #67c23a;

    .ws-dot {
      background: #67c23a;
      animation: pulse 2s infinite;
    }
  }

  &.offline {
    background: #fef0f0;
    color: #f56c6c;

    .ws-dot {
      background: #f56c6c;
    }
  }

  .ws-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }

  .ws-text {
    white-space: nowrap;
  }
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(103, 194, 58, 0.4); }
  70% { box-shadow: 0 0 0 6px rgba(103, 194, 58, 0); }
  100% { box-shadow: 0 0 0 0 rgba(103, 194, 58, 0); }
}

.order-list {
  min-height: 400px;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  background: #fff;
  border-radius: 12px;

  .empty-icon {
    font-size: 64px;
    opacity: 0.5;
    display: block;
    margin-bottom: 16px;
  }

  p {
    color: #999;
    font-size: 15px;
  }
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
