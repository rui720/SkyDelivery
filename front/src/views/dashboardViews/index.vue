<template>
  <div class="dashboard" v-loading="loading">
    <!-- 预警横幅：待处理订单 / 退款申请 -->
    <div class="alert-banner" v-if="alertData.hasAlert">
      <span class="alert-item" v-if="alertData.pendingOrders > 0">
        ⚠️ 待接单 {{ alertData.pendingOrders }} 单
      </span>
      <span class="alert-item" v-if="alertData.pendingRefunds > 0">
        🔔 退款待处理 {{ alertData.pendingRefunds }} 单
      </span>
      <span class="alert-item" v-if="alertData.urgentNotes > 0">
        📣 催单 {{ alertData.urgentNotes }} 次
      </span>
    </div>

    <!-- 第一行统计卡片 -->
    <div class="stats-grid">
      <stats-card
          title="今日营业额"
          :value="statsData.todayRevenue.toFixed(2)"
          :trend="statsData.revenueTrend"
          type="revenue"
          icon="💰"
          prefix="¥"
          :trendLabel="'vs 昨日'"
      />
      <stats-card
          title="今日订单"
          :value="statsData.todayOrders"
          :trend="statsData.ordersTrend"
          type="orders"
          icon="📊"
          :trendLabel="'vs 昨日'"
      />
      <stats-card
          title="客单价"
          :value="statsData.avgOrderValue.toFixed(2)"
          :trend="statsData.avgOrderTrend"
          type="average"
          icon="💵"
          prefix="¥"
          :trendLabel="'vs 昨日'"
      />
      <stats-card
          title="实收金额"
          :value="statsData.netIncome.toFixed(2)"
          :subtitle="'优惠占比 ' + statsData.discountRatio.toFixed(1) + '%'"
          :trend="statsData.incomeTrend"
          type="real-income"
          icon="💳"
          prefix="¥"
          :trendLabel="'vs 昨日'"
      />
    </div>

    <!-- 第二行卡片：好评率 + 退款率 + 待处理预警 -->
    <div class="stats-grid">
      <stats-card
          title="今日好评率"
          :value="statsData.goodReviewRate.toFixed(1)"
          :trend="statsData.reviewTrend"
          type="rate"
          icon="👍"
          suffix="%"
          :trendLabel="'vs 昨日'"
      />
      <stats-card
          title="退款率"
          :value="statsData.refundRate.toFixed(2)"
          :trend="statsData.refundTrend"
          type="rate"
          icon="↩️"
          suffix="%"
          :trendLabel="'vs 昨日'"
      />
      <!-- 待处理预警卡片，高亮显示 -->
      <stats-card
          title="待处理订单"
          :value="alertData.pendingOrders"
          type="alert-warning"
          icon="🚨"
          :alert="alertData.pendingOrders > 0"
          :subtitle="alertData.pendingOrders > 0 ? '请尽快处理' : '暂无待处理'"
      />
      <stats-card
          title="退款待处理"
          :value="alertData.pendingRefunds"
          type="alert-warning"
          icon="🔔"
          :alert="alertData.pendingRefunds > 0"
          :subtitle="alertData.pendingRefunds > 0 ? '需要审核' : '已全部处理'"
      />
    </div>

    <!-- 订单趋势图（保留） -->
    <div class="charts-row">
        <div class="chart-card-wrapper">
          <OrderTrendChart
              :orderTrend="orderTrend"
              :activeDateRange="activeDateRange"
              :setDateRange="setDateRange"
          />
        </div>

      <!-- 出餐效率 / 配送效率 二选一，根据业务情况 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>今日效率</h3>
        </div>
        <div class="chart-content">
          <div class="efficiency-grid">
            <div class="eff-item">
              <div class="eff-label">平均出餐时长</div>
              <div class="eff-value">{{ efficiencyData.avgCookTime }}<span>分钟</span></div>
            </div>
            <div class="eff-item">
              <div class="eff-label">平均配送时长</div>
              <div class="eff-value">{{ efficiencyData.avgDeliveryTime }}<span>分钟</span></div>
            </div>
            <div class="eff-item">
              <div class="eff-label">超时订单占比</div>
              <div class="eff-value">{{ efficiencyData.overtimeRate.toFixed(1) }}<span>%</span></div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 菜品排行（支持销量 / 差评切换） -->
    <dish-ranking
        :saleList="rankingData.saleList"
        :badList="rankingData.badList"
        @viewMore="handleViewMore"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useDashboardData } from '@/hooks/dashboardHooks/useDashboardData'
import StatsCard from './StatsCard.vue'
import DishRanking from './DishRanking.vue'
import OrderTrendChart from './OrderTrendChart.vue'

const {
  statsData,
  orderTrend,
  rankingData,
  alertData,
  efficiencyData,
  loading,
  activeDateRange,
  setDateRange
} = useDashboardData()

const maxOrderCount = computed(() => {
  if (orderTrend.value.length === 0) return 1
  return Math.max(...orderTrend.value.map(item => item.orderCount))
})

const getBarHeight = (value: number, max: number) => {
  if (max === 0) return 0
  return Math.max((value / max) * 100, 5)
}

const handleViewMore = (tab: string) => {
  // 跳转到对应完整列表的逻辑
  console.log('查看更多', tab)
}
</script>

<style scoped lang="scss">
.dashboard {
  animation: fadeIn 0.3s ease;
}

.alert-banner {
  background: #fff1f0;
  border: 1px solid #ffccc7;
  border-radius: 8px;
  padding: 12px 20px;
  margin-bottom: 24px;
  display: flex;
  gap: 24px;
  flex-wrap: wrap;

  .alert-item {
    font-size: 15px;
    color: #cf1322;
    font-weight: 500;
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.charts-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(380px, 1fr));
  gap: 24px;
  margin-bottom: 24px;
}

.chart-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

  .chart-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 24px;

    h3 { font-size: 17px; font-weight: 600; margin: 0; color: #262626; }

    .chart-actions {
      display: flex;
      gap: 12px;

      .date-btn {
        font-size: 14px;
        color: #8c8c8c;
        cursor: pointer;
        padding: 6px 12px;
        border-radius: 6px;
        transition: all 0.2s;

        &:hover, &.active { color: #1890ff; background: #e6f7ff; }
      }
    }
  }

  .chart-content {
    min-height: 260px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
}

.trend-chart {
  width: 100%;
  height: 100%;

  .chart-bars {
    display: flex;
    align-items: flex-end;
    justify-content: space-around;
    height: 240px;
    padding: 20px 8px;

    .bar-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      flex: 1;
      max-width: 50px;
      height: 100%;

      .bar-container {
        height: 200px;
        display: flex;
        align-items: flex-end;
        width: 100%;
      }

      .bar {
        width: 100%;
        background: linear-gradient(180deg, #1890ff 0%, #69c0ff 100%);
        border-radius: 4px 4px 0 0;
        min-height: 20px;
        transition: all 0.3s ease;
        cursor: pointer;
        animation: growUp 0.6s ease-out;
        transform-origin: bottom;

        &:hover {
          background: linear-gradient(180deg, #40a9ff 0%, #91d5ff 100%);
        }

        .bar-value {
          position: absolute;
          top: -22px;
          left: 50%;
          transform: translateX(-50%);
          font-size: 13px;
          color: #1890ff;
          font-weight: 500;
        }
      }

      .bar-label {
        margin-top: 10px;
        font-size: 12px;
        color: #8c8c8c;
      }
    }
  }
}

.efficiency-grid {
  display: flex;
  justify-content: space-around;
  width: 100%;
  padding: 20px;

  .eff-item {
    text-align: center;

    .eff-label {
      font-size: 15px;
      color: #8c8c8c;
      margin-bottom: 12px;
    }

    .eff-value {
      font-size: 36px;
      font-weight: 600;
      color: #262626;

      span {
        font-size: 16px;
        font-weight: 400;
        margin-left: 4px;
        color: #8c8c8c;
      }
    }
  }
}

.empty-chart {
  color: #bfbfbf;
  font-size: 15px;
}

@keyframes growUp {
  from { transform: scaleY(0); opacity: 0; }
  to { transform: scaleY(1); opacity: 1; }
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>