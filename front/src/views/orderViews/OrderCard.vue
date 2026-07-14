<template>
  <div class="order-card">
    <div class="order-header">
      <div class="order-left">
        <div class="order-no">订单号：{{ order.number }}</div>
        <div class="order-time">下单时间：{{ relativeTime }}</div>
      </div>
      <div class="order-status" :class="statusClass">
        {{ statusText }}
      </div>
    </div>

    <div class="order-user">
      <div class="user-info">
        <span class="label">用户：</span>
        <span>{{ order.userName }}</span>
        <span class="user-phone">{{ order.userPhone }}</span>
      </div>
      <div class="delivery-info" v-if="order.riderName">
        <span class="label">骑手：</span>
        <span>{{ order.riderName }}</span>
        <span class="rider-phone">{{ order.riderPhone }}</span>
      </div>
    </div>

    <div class="order-address">
      <span class="label">配送地址：</span>
      <span>{{ order.address }}</span>
      <span class="address-remark" v-if="order.addressRemark">（{{ order.addressRemark }}）</span>
    </div>

    <div class="order-remark" v-if="order.remark">
      <span class="label">用户备注：</span>
      <span class="remark-text">{{ order.remark }}</span>
    </div>

    <div class="order-details" v-if="order.showDetails">
      <div class="detail-header">
        <span>订单明细</span>
        <span class="detail-total">共 {{ order.details.length }} 件商品</span>
      </div>
      <div class="detail-list">
        <div class="detail-item" v-for="item in order.details" :key="item.id">
          <div class="item-info">
            <span class="item-name">{{ item.name }}</span>
            <span class="item-flavor" v-if="item.flavor">（{{ item.flavor }}）</span>
          </div>
          <div class="item-price">
            <span class="item-quantity">x{{ item.number }}</span>
            <span class="item-amount">¥ {{ item.amount }}</span>
          </div>
        </div>
      </div>
      <div class="detail-footer">
        <span class="total-label">合计：</span>
        <span class="total-amount">{{ order.totalAmount }} ¥</span>
      </div>
    </div>
    <div class="detail-toggle" @click="order.showDetails = !order.showDetails">
      {{ order.showDetails ? '收起明细' : '查看明细' }}
    </div>

    <div class="order-actions" v-if="order.status === 1">
      <button class="action-btn primary" @click="$emit('accept', order)">✅ 接单</button>
      <button class="action-btn danger" @click="$emit('reject', order)">❌ 拒单</button>
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
    </div>

    <div class="order-actions" v-else-if="order.status === 2">
      <button class="action-btn print" @click="$emit('print', order)">🖨️ 打印小票</button>
      <button class="action-btn success" @click="$emit('cook-complete', order)">✅ 备餐完成</button>
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
      <button class="action-btn remind" v-if="order.isUrgent" @click="$emit('remind', order)">⏰ 催单</button>
    </div>

    <div class="order-actions" v-else-if="order.status === 3">
      <template v-if="order.riderName">
        <span class="rider-status">🛵 骑手 {{ order.riderName }} 已接单，等待取餐</span>
      </template>
      <template v-else>
        <span class="rider-status">⏳ 等待骑手接单</span>
      </template>
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
    </div>

    <div class="order-actions" v-else-if="order.status === 4">
      <span class="rider-status">🛵 骑手 {{ order.riderName || '' }} 配送中</span>
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
    </div>

    <div class="order-actions" v-else-if="order.status === 5">
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
    </div>

    <div class="order-actions" v-else-if="order.status === 6">
      <div class="cancel-info">
        <span class="cancel-reason">取消原因：{{ order.cancelReason }}</span>
      </div>
      <button class="action-btn" @click="$emit('view', order)">🔍 查看详情</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { formatRelativeTime } from '@/utils/timeUtils'

const props = defineProps<{
  order: any,
  statusClass: string,
  statusText: string
}>()

defineEmits(['accept', 'reject', 'view', 'print', 'cook-complete', 'remind'])

const now = ref(Date.now())
let timer: number | null = null

const relativeTime = computed(() => {
  now.value
  return formatRelativeTime(props.order.orderTime)
})

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 60000)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped lang="scss">
.order-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  transition: all 0.2s;
  &:hover { box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); }
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  padding-bottom: 14px;
  border-bottom: 1px solid #f0f0f0;

  .order-left {
    display: flex;
    gap: 24px;
    align-items: center;
    .order-no { font-weight: 600; color: #262626; font-size: 15px; }
    .order-time { font-size: 14px; color: #8c8c8c; }
  }

  .order-status {
    padding: 6px 14px;
    border-radius: 20px;
    font-size: 14px;
    font-weight: 500;

    &.status-pending { background: #fff7e6; color: #faad14; }
    &.status-cooking { background: #e6f7ff; color: #1890ff; }
    &.status-pickup { background: #f0f5ff; color: #2f54eb; }
    &.status-delivering { background: #fff0f5; color: #eb2f96; }
    &.status-completed { background: #f6ffed; color: #52c41a; }
    &.status-cancelled { background: #fff2f0; color: #f5222d; }
  }
}

.order-user {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;

  .user-info, .delivery-info {
    font-size: 15px;
    color: #595959;
    .label { color: #8c8c8c; }
    .user-phone, .rider-phone { margin-left: 12px; color: #1890ff; }
  }
}

.order-address {
  font-size: 15px;
  color: #595959;
  margin-bottom: 10px;
  .label { color: #8c8c8c; }
  .address-remark { color: #faad14; margin-left: 4px; }
}

.order-remark {
  background: #fafafa;
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 14px;
  font-size: 15px;
  .label { color: #faad14; font-weight: 500; }
  .remark-text { color: #595959; margin-left: 4px; }
}

.order-details {
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 10px;
  padding: 0;
  border: 1px solid #f0f0f0;
  overflow: hidden;

  .detail-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 18px;
    border-bottom: 1px solid #f0f0f0;
    background: #f5f5f5;

    span:first-child {
      font-size: 15px;
      font-weight: 500;
      color: #595959;
    }

    .detail-total {
      font-size: 13px;
      color: #8c8c8c;
      background: #fff;
      padding: 4px 12px;
      border-radius: 12px;
    }
  }

  .detail-list {
    padding: 4px 0;

    .detail-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 18px;
      border-bottom: 1px solid #f5f5f5;

      &:last-child {
        border-bottom: none;
      }

      .item-info {
        flex: 1;
        display: flex;
        align-items: baseline;
        gap: 4px;

        .item-name {
          font-size: 15px;
          color: #262626;
        }

        .item-flavor {
          font-size: 13px;
          color: #8c8c8c;
        }
      }

      .item-price {
        display: flex;
        align-items: center;
        gap: 18px;

        .item-quantity {
          font-size: 14px;
          color: #8c8c8c;
        }

        .item-amount {
          font-size: 15px;
          color: #262626;
          font-weight: 500;
          min-width: 70px;
          text-align: right;
        }
      }
    }
  }

  .detail-footer {
    display: flex;
    justify-content: flex-end;
    align-items: center;
    padding: 12px 18px;
    border-top: 1px solid #f0f0f0;
    background: #fafafa;

    .total-label {
      font-size: 15px;
      color: #595959;
      margin-right: 14px;
    }

    .total-amount {
      font-size: 18px;
      font-weight: 600;
      color: #faad14;
    }
  }
}

.detail-toggle {
  text-align: center;
  padding: 10px;
  color: #1890ff;
  font-size: 14px;
  cursor: pointer;
  &:hover { opacity: 0.8; }
}

.order-actions {
  display: flex;
  gap: 14px;
  justify-content: flex-end;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid #f0f0f0;

  .action-btn {
    padding: 8px 18px;
    border-radius: 8px;
    font-size: 15px;
    cursor: pointer;
    border: 1px solid #d9d9d9;
    background: #fff;
    transition: all 0.2s;

    &:hover { border-color: #1890ff; color: #1890ff; }

    &.primary { background: #1890ff; border-color: #1890ff; color: #fff; &:hover { background: #40a9ff; } }
    &.danger { border-color: #ff4d4f; color: #ff4d4f; &:hover { background: #fff2f0; } }
    &.success { background: #52c41a; border-color: #52c41a; color: #fff; &:hover { background: #73d13d; } }
    &.print { border-color: #faad14; color: #faad14; &:hover { background: #fff7e6; } }
    &.remind { border-color: #ff4d4f; color: #ff4d4f; &:hover { background: #fff2f0; } }
  }

  .rider-status {
    flex: 1;
    font-size: 14px;
    color: #2f54eb;
    background: #f0f5ff;
    padding: 8px 16px;
    border-radius: 8px;
    font-weight: 500;
  }

  .cancel-info {
    flex: 1;
    .cancel-reason { font-size: 14px; color: #ff4d4f; background: #fff2f0; padding: 6px 14px; border-radius: 6px; }
  }
}
</style>
