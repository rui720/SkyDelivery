<template>
  <div class="chart-card">
    <div class="chart-header">
      <h3>订单趋势</h3>
      <div class="chart-actions">
        <span
            class="date-btn"
            :class="{ active: activeDateRange === '7days' }"
            @click="setDateRange('7days')"
        >近7天</span>
        <span
            class="date-btn"
            :class="{ active: activeDateRange === '30days' }"
            @click="setDateRange('30days')"
        >近30天</span>
      </div>
    </div>
    <div class="chart-content">
      <div v-if="orderTrend.length > 0" class="line-chart">
        <!-- SVG 折线图 -->
        <svg
            class="chart-svg"
            :viewBox="`0 0 ${svgWidth} ${svgHeight}`"
            preserveAspectRatio="none"
        >
          <!-- 定义可服用的图形元素 -->
          <defs>
            <!-- 渐变填充 -->
            <linearGradient id="areaGradient" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#1890ff" stop-opacity="0.3" />
              <stop offset="100%" stop-color="#1890ff" stop-opacity="0.02" />
            </linearGradient>
            <!-- 渐变填充 -->
            <filter id="shadow">
              <feDropShadow dx="0" dy="2" stdDeviation="3" flood-color="#1890ff" flood-opacity="0.2" />
            </filter>
          </defs>

          <!-- 网格线 -->
          <line
              v-for="i in 4"
              :key="'grid-' + i"
              :x1="padding.left"
              :y1="padding.top + (chartHeight / 4) * i"
              :x2="svgWidth - padding.right"
              :y2="padding.top + (chartHeight / 4) * i"
              stroke="#f0f0f0"
              stroke-width="1"
              stroke-dasharray="4,4"
          />

          <!-- Y轴刻度 -->
          <text
              v-for="i in 5"
              :key="'ylabel-' + i"
              :x="padding.left - 8"
              :y="padding.top + (chartHeight / 4) * (i - 1) + 4"
              text-anchor="end"
              class="y-label"
          >{{ getYLabel(5 - i) }}</text>

          <!-- 面积填充 -->
          <path :d="areaPath" fill="url(#areaGradient)" />

          <!-- 折线 -->
          <path
              :d="linePath"
              fill="none"
              stroke="#1890ff"
              stroke-width="3"
              stroke-linecap="round"
              stroke-linejoin="round"
              filter="url(#shadow)"
          />

          <!-- 数据点 -->
          <g v-for="(point, index) in points" :key="'dot-' + index">
            <!-- 外圈 -->
            <circle
                :cx="point.x"
                :cy="point.y"
                r="6"
                fill="#1890ff"
                opacity="0"
                class="dot-area"
                @mouseenter="showTooltip($event, point)"
                @mouseleave="hideTooltip"
            />
            <!-- 内圈 -->
            <circle
                :cx="point.x"
                :cy="point.y"
                r="4"
                fill="#1890ff"
                stroke="#fff"
                stroke-width="2.5"
                class="data-point"
            />
          </g>
        </svg>

        <!-- X轴标签 -->
        <div class="x-labels">
          <span
              v-for="(point, index) in points"
              :key="'label-' + index"
              class="x-label"
              :class="{
              'hidden': !point.showLabel,
              'month-start': point.isMonthStart
            }"
              :style="{
              left: (point.x / svgWidth * 100) + '%',
              transform: `translateX(-50%) ${activeDateRange === '30days' ? 'rotate(-45deg)' : ''}`
            }"
          >{{ point.label }}</span>
        </div>

        <!-- 悬浮提示 -->
        <div
            class="chart-tooltip"
            v-if="tooltip.visible"
            :style="{ left: tooltip.x + 'px', top: tooltip.y + 'px' }"
        >
          <div class="tooltip-date">{{ tooltip.date }}</div>
          <div class="tooltip-value">{{ tooltip.count }} 单</div>
        </div>
      </div>
      <div v-else class="empty-chart">暂无数据</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const props = defineProps<{
  orderTrend: Array<{ date: string; orderCount: number }>
  activeDateRange: string
  setDateRange: (range: string) => void
}>()

// SVG 画布尺寸
const svgWidth = 700
const svgHeight = 260
const padding = { top: 20, right: 30, bottom: 35, left: 45 }
const chartWidth = svgWidth - padding.left - padding.right
const chartHeight = svgHeight - padding.top - padding.bottom

// 悬浮提示
const tooltip = ref({
  visible: false,
  x: 0,
  y: 0,
  date: '',
  count: 0
})

// 最大值
const maxCount = computed(() => {
  if (props.orderTrend.length === 0) return 1
  return Math.max(...props.orderTrend.map(item => item.orderCount))
})

// Y轴刻度标签
const getYLabel = (index: number) => {
  const value = (maxCount.value / 4) * index
  if (value >= 1000) return (value / 1000).toFixed(1) + 'k'
  return Math.round(value).toString()
}

// 获取星期几
const getWeekDay = (dateStr: string): string => {
  const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const date = new Date(dateStr)
  return weekDays[date.getDay()]
}

// 格式化日期标签
const formatDateLabel = (dateStr: string, index: number, total: number): { label: string; showLabel: boolean; isMonthStart: boolean } => {
  const [year, month, day] = dateStr.split('-')
  const monthInt = parseInt(month)
  const dayInt = parseInt(day)

  let label = ''
  let showLabel = true
  let isMonthStart = false

  if (total <= 7) {
    // 7天模式：显示 "10月25日 周三"
    const weekDay = getWeekDay(dateStr)
    label = `${monthInt}月${dayInt}日\n${weekDay}`
  } else {
    // 30天模式：智能显示
    if (index === 0) {
      // 第一天显示完整
      label = `${monthInt}月${dayInt}日`
      isMonthStart = true
    } else if (index > 0) {
      const prevMonth = props.orderTrend[index - 1].date.substring(5, 7)
      if (month !== prevMonth) {
        // 月份变化时显示月份
        label = `${monthInt}月${dayInt}日`
        isMonthStart = true
      } else if (index % 4 === 0) {
        // 每4天显示一次日期
        label = `${dayInt}日`
      } else {
        // 其他日期不显示
        showLabel = false
      }
    }
  }

  return { label, showLabel, isMonthStart }
}

// 数据点计算
const points = computed(() => {
  const data = props.orderTrend
  if (data.length === 0) return []

  return data.map((item, index) => {
    const x = padding.left + (index / Math.max(data.length - 1, 1)) * chartWidth
    const ratio = maxCount.value > 0 ? item.orderCount / maxCount.value : 0
    const y = padding.top + chartHeight - ratio * chartHeight

    const { label, showLabel, isMonthStart } = formatDateLabel(item.date, index, data.length)

    return {
      x,
      y,
      label,
      showLabel,
      isMonthStart,
      date: item.date,
      count: item.orderCount
    }
  })
})

// 折线路径
const linePath = computed(() => {
  if (points.value.length === 0) return ''
  return points.value.map((p, i) =>
      `${i === 0 ? 'M' : 'L'} ${p.x} ${p.y}`
  ).join(' ')
})

// 面积路径
const areaPath = computed(() => {
  if (points.value.length === 0) return ''
  const first = points.value[0]
  const last = points.value[points.value.length - 1]
  const baseY = padding.top + chartHeight

  return `M ${first.x} ${baseY} L ${first.x} ${first.y} ` +
      points.value.slice(1).map(p => `L ${p.x} ${p.y}`).join(' ') +
      ` L ${last.x} ${baseY} Z`
})

// 工具提示
const showTooltip = (event: MouseEvent, point: any) => {
  const rect = (event.target as HTMLElement).closest('.chart-svg')?.getBoundingClientRect()
  if (!rect) return

  tooltip.value = {
    visible: true,
    x: event.clientX - rect.left - 60,
    y: point.y - 50,
    date: point.date,
    count: point.count
  }
}

const hideTooltip = () => {
  tooltip.value.visible = false
}
</script>

<style scoped lang="scss">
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

    h3 {
      font-size: 17px;
      font-weight: 600;
      margin: 0;
      color: #262626;
    }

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

        &:hover, &.active {
          color: #1890ff;
          background: #e6f7ff;
        }
      }
    }
  }

  .chart-content {
    position: relative;
    min-height: 260px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
}

.line-chart {
  width: 100%;
  position: relative;

  .chart-svg {
    width: 100%;
    height: 260px;
    display: block;

    .y-label {
      font-size: 11px;
      fill: #bfbfbf;
      user-select: none;
    }

    .dot-area {
      cursor: pointer;
      transition: opacity 0.2s;

      &:hover {
        opacity: 1;
      }
    }

    .data-point {
      transition: r 0.2s, fill 0.2s;
      pointer-events: none;
    }
  }

  .x-labels {
    position: relative;
    height: 35px;
    margin-top: 4px;
    padding: 0 10px;

    .x-label {
      position: absolute;
      font-size: 11px;
      color: #8c8c8c;
      white-space: nowrap;
      text-align: center;
      transition: color 0.2s;

      &.hidden {
        visibility: hidden;
      }

      &.month-start {
        color: #262626;
        font-weight: 500;
        font-size: 12px;
      }
    }
  }

  .chart-tooltip {
    position: absolute;
    background: rgba(0, 0, 0, 0.8);
    color: #fff;
    padding: 8px 12px;
    border-radius: 6px;
    font-size: 13px;
    pointer-events: none;
    z-index: 10;
    white-space: nowrap;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);

    .tooltip-date {
      color: #bfbfbf;
      font-size: 12px;
      margin-bottom: 2px;
    }

    .tooltip-value {
      font-weight: 600;
      font-size: 14px;
    }
  }
}

.empty-chart {
  color: #bfbfbf;
  font-size: 15px;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>