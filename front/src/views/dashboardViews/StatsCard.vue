<template>
  <div class="stat-card" :class="{ 'alert-card': alert }">
    <div class="stat-icon" :class="type">
      <slot name="icon">{{ icon }}</slot>
    </div>
    <div class="stat-info">
      <div class="stat-label">{{ title }}</div>
      <div class="stat-value">
        <template v-if="prefix">{{ prefix }}</template>
        {{ displayValue }}
        <template v-if="suffix">{{ suffix }}</template>
      </div>
      <div v-if="subtitle" class="stat-subtitle">{{ subtitle }}</div>
      <div class="stat-trend" :class="trend > 0 ? 'up' : 'down'" v-if="trend !== undefined && trend !== null">
        {{ trend > 0 ? '↑' : '↓' }} {{ Math.abs(trend) }}%
        <span class="trend-label">{{ trendLabel }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  title: string
  value: string | number
  trend?: number
  type: string
  icon?: string
  prefix?: string
  suffix?: string
  subtitle?: string       // 副标题，如“较昨日 +12%”
  alert?: boolean         // 是否高亮预警
  trendLabel?: string     // 趋势旁边的说明，如“vs 昨日”
}>()

const displayValue = computed(() => {
  if (typeof props.value === 'number') {
    // 如果是小数则保留两位，否则显示整数
    return Number.isInteger(props.value) ? props.value : props.value.toFixed(2)
  }
  return props.value
})
</script>

<style scoped lang="scss">
.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  display: flex;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.3s;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  &.alert-card {
    border-left: 4px solid #f5222d;
    background: #fff1f0;
    animation: pulse 2s infinite;
  }

  .stat-icon {
    width: 64px;
    height: 64px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 32px;
    margin-right: 16px;

    // 原有类型保留
    &.revenue { background: #e6f7ff; }
    &.orders { background: #fff7e6; }
    &.users { background: #f0f5ff; }
    &.rate { background: #f6ffed; }
    // 新增类型
    &.average { background: #f0f5ff; }      // 客单价
    &.real-income { background: #e6fffb; }  // 实收
    &.alert-warning { background: #fff1f0; } // 待处理
  }

  .stat-info {
    flex: 1;

    .stat-label {
      font-size: 15px;
      color: #8c8c8c;
      margin-bottom: 8px;
    }

    .stat-value {
      font-size: 32px;
      font-weight: 600;
      color: #262626;
      margin-bottom: 4px;
      line-height: 1.2;
    }

    .stat-subtitle {
      font-size: 13px;
      color: #8c8c8c;
      margin-bottom: 6px;
    }

    .stat-trend {
      font-size: 14px;
      display: flex;
      align-items: center;
      gap: 4px;

      &.up { color: #52c41a; }
      &.down { color: #f5222d; }

      .trend-label {
        font-size: 12px;
        color: #8c8c8c;
        margin-left: 6px;
      }
    }
  }
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(245, 34, 45, 0.2); }
  70% { box-shadow: 0 0 0 6px rgba(245, 34, 45, 0); }
  100% { box-shadow: 0 0 0 0 rgba(245, 34, 45, 0); }
}
</style>