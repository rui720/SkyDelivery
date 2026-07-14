<template>
  <!-- 拒单弹窗 -->
  <div class="modal-overlay" v-if="showReject" @click="$emit('close-reject')">
    <div class="modal-content" @click.stop>
      <div class="modal-header">
        <h3>拒单原因</h3>
        <i class="close-icon" @click="$emit('close-reject')">✕</i>
      </div>
      <div class="modal-body">
        <textarea
            :value="reason"
            @input="$emit('update:reason', ($event.target as any).value)"
            placeholder="请填写拒单原因（必填）"
            rows="4"
        ></textarea>
        <div class="reason-tips">
          <span class="tip" @click="$emit('update:reason', '菜品售罄')">菜品售罄</span>
          <span class="tip" @click="$emit('update:reason', '配送范围超出')">配送范围超出</span>
          <span class="tip" @click="$emit('update:reason', '门店已打烊')">门店已打烊</span>
          <span class="tip" @click="$emit('update:reason', '其他原因')">其他原因</span>
        </div>
      </div>
      <div class="modal-footer">
        <button class="btn-confirm" @click="$emit('confirm-reject')">确认拒单</button>
        <button class="btn-cancel" @click="$emit('close-reject')">取消</button>
      </div>
    </div>
  </div>

  <!-- 订单详情抽屉 -->
  <div class="drawer-overlay" v-if="showDrawer" @click="$emit('close-drawer')">
    <div class="drawer-content" @click.stop>
      <div class="drawer-header">
        <h3>订单详情</h3>
        <i class="close-icon" @click="$emit('close-drawer')">✕</i>
      </div>
      <div class="drawer-body">
        <div class="detail-section" v-if="order">
          <!-- 基本信息 -->
          <div class="section-title">基本信息</div>
          <div class="info-row">
            <span class="label">订单号：</span>
            <span>{{ order.orderNo }}</span>
          </div>
          <div class="info-row">
            <span class="label">下单时间：</span>
            <span>{{ relativeTime }}</span>
          </div>
          <div class="info-row">
            <span class="label">支付方式：</span>
            <span>{{ order.payMethod }}</span>
          </div>
          <div class="info-row">
            <span class="label">订单状态：</span>
            <span :class="['status-badge', statusClass]">{{ statusText }}</span>
          </div>

          <!-- 用户信息 -->
          <div class="section-title">用户信息</div>
          <div class="info-row">
            <span class="label">姓名：</span>
            <span>{{ order.userName }}</span>
          </div>
          <div class="info-row">
            <span class="label">手机号：</span>
            <span class="phone">{{ order.userPhone }}</span>
          </div>
          <div class="info-row">
            <span class="label">配送地址：</span>
            <span>{{ order.address }}</span>
          </div>

          <!-- 订单明细 -->
          <div class="section-title">订单明细</div>
          <div class="order-details">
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
              <span class="total-amount">¥ {{ order.totalAmount }}</span>
            </div>
          </div>

          <!-- 用户备注 -->
          <template v-if="order.remark">
            <div class="section-title">用户备注</div>
            <div class="remark-content">{{ order.remark }}</div>
          </template>

          <!-- 取消原因 -->
          <template v-if="order.cancelReason">
            <div class="section-title">取消原因</div>
            <div class="cancel-content">{{ order.cancelReason }}</div>
          </template>

          <!-- 骑手信息 -->
          <template v-if="order.riderName">
            <div class="section-title">骑手信息</div>
            <div class="rider-info">
              <div>姓名：{{ order.riderName }}</div>
              <div>电话：{{ order.riderPhone }}</div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { formatRelativeTime } from '@/utils/timeUtils'

const props = defineProps<{
  showReject: boolean,
  showDrawer: boolean,
  reason: string,
  order: any,
  statusClass: string,
  statusText: string
}>()

defineEmits([
  'close-reject',
  'update:reason',
  'confirm-reject',
  'close-drawer'
])

const now = ref(Date.now())
let timer: number | null = null

const relativeTime = computed(() => {
  now.value
  return props.order ? formatRelativeTime(props.order.orderTime) : ''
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
/* 弹窗遮罩层 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: #fff;
  border-radius: 12px;
  width: 480px;
  max-width: 90%;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  overflow: hidden;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 500;
    color: #262626;
  }

  .close-icon {
    font-size: 20px;
    cursor: pointer;
    color: #8c8c8c;
    transition: color 0.2s;
    font-style: normal;

    &:hover {
      color: #262626;
    }
  }
}

.modal-body {
  padding: 20px;

  textarea {
    width: 100%;
    padding: 10px 12px;
    border: 1px solid #d9d9d9;
    border-radius: 8px;
    font-size: 13px;
    font-family: inherit;
    resize: vertical;
    transition: all 0.2s;

    &:focus {
      outline: none;
      border-color: #1890ff;
      box-shadow: 0 0 0 2px rgba(24, 144, 255, 0.2);
    }

    &::placeholder {
      color: #bfbfbf;
    }
  }

  .reason-tips {
    display: flex;
    gap: 12px;
    margin-top: 12px;
    flex-wrap: wrap;

    .tip {
      padding: 4px 12px;
      background: #fafafa;
      border: 1px solid #d9d9d9;
      border-radius: 20px;
      font-size: 12px;
      color: #595959;
      cursor: pointer;
      transition: all 0.2s;

      &:hover {
        border-color: #1890ff;
        color: #1890ff;
        background: #e6f7ff;
      }
    }
  }
}

.modal-footer {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  padding: 16px 20px;
  border-top: 1px solid #f0f0f0;

  button {
    padding: 6px 20px;
    border-radius: 6px;
    font-size: 13px;
    cursor: pointer;
    transition: all 0.2s;
    border: 1px solid #d9d9d9;
    background: #fff;

    &.btn-confirm {
      background: #ff4d4f;
      border-color: #ff4d4f;
      color: #fff;

      &:hover {
        background: #ff7875;
      }
    }

    &.btn-cancel {
      &:hover {
        border-color: #1890ff;
        color: #1890ff;
      }
    }
  }
}

/* 抽屉样式 */
.drawer-overlay {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: flex-end;
  z-index: 1000;
}

.drawer-content {
  background: #fff;
  width: 500px;
  max-width: 90%;
  height: 100%;
  display: flex;
  flex-direction: column;
  box-shadow: -2px 0 8px rgba(0, 0, 0, 0.15);
  animation: slideIn 0.3s ease;
}

@keyframes slideIn {
  from {
    transform: translateX(100%);
  }
  to {
    transform: translateX(0);
  }
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
  flex-shrink: 0;

  h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 500;
    color: #262626;
  }

  .close-icon {
    font-size: 20px;
    cursor: pointer;
    color: #8c8c8c;
    transition: color 0.2s;
    font-style: normal;

    &:hover {
      color: #262626;
    }
  }
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.detail-section {
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }

  .section-title {
    font-size: 14px;
    font-weight: 500;
    color: #262626;
    margin-bottom: 12px;
    padding-left: 8px;
    border-left: 3px solid #1890ff;
  }

  .info-row {
    display: flex;
    margin-bottom: 10px;
    font-size: 13px;
    line-height: 1.5;

    .label {
      width: 80px;
      color: #8c8c8c;
      flex-shrink: 0;
    }

    .phone {
      color: #1890ff;
    }
  }

  .status-badge {
    padding: 2px 8px;
    border-radius: 4px;
    font-size: 12px;
    font-weight: 500;
    display: inline-block;

    &.status-pending { background: #fff7e6; color: #faad14; }
    &.status-cooking { background: #e6f7ff; color: #1890ff; }
    &.status-pickup { background: #f0f5ff; color: #2f54eb; }
    &.status-delivering { background: #fff0f5; color: #eb2f96; }
    &.status-completed { background: #f6ffed; color: #52c41a; }
    &.status-cancelled { background: #fff2f0; color: #f5222d; }
  }

  .order-details {
    background: #fafafa;
    border-radius: 8px;
    padding: 12px;

    .detail-list {
      .detail-item {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 8px 0;
        border-bottom: 1px solid #f0f0f0;

        &:last-child {
          border-bottom: none;
        }

        .item-info {
          flex: 1;
          .item-name {
            font-size: 13px;
            color: #262626;
          }
          .item-flavor {
            font-size: 12px;
            color: #8c8c8c;
            margin-left: 4px;
          }
        }

        .item-price {
          .item-quantity {
            font-size: 12px;
            color: #8c8c8c;
            margin-right: 12px;
          }
          .item-amount {
            font-size: 13px;
            color: #262626;
            font-weight: 500;
          }
        }
      }
    }

    .detail-footer {
      display: flex;
      justify-content: flex-end;
      align-items: center;
      margin-top: 12px;
      padding-top: 12px;
      border-top: 1px solid #f0f0f0;

      .total-label {
        font-size: 13px;
        color: #8c8c8c;
        margin-right: 8px;
      }
      .total-amount {
        font-size: 16px;
        color: #ff4d4f;
        font-weight: 500;
      }
    }
  }

  .remark-content {
    background: #fafafa;
    padding: 12px;
    border-radius: 8px;
    font-size: 13px;
    color: #595959;
    line-height: 1.5;
  }

  .cancel-content {
    background: #fff2f0;
    padding: 12px;
    border-radius: 8px;
    font-size: 13px;
    color: #ff4d4f;
    line-height: 1.5;
  }

  .rider-info {
    background: #f0f5ff;
    padding: 12px;
    border-radius: 8px;
    font-size: 13px;
    color: #2f54eb;
    line-height: 1.8;
  }
}
</style>