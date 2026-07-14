<template>
  <div class="order-tabs">
    <div
        class="tab-item"
        :class="{ active: activeTab === 'all' }"
        @click="$emit('switch', 'all')"
    >
      全部 <span class="badge">{{ statistics.total }}</span>
    </div>
    <div
        class="tab-item"
        :class="{ active: activeTab === 'pending' }"
        @click="$emit('switch', 'pending')"
    >
      待接单 <span class="badge warning">{{ statistics.pending }}</span>
    </div>
    <div
        class="tab-item"
        :class="{ active: activeTab === 'cooking' }"
        @click="$emit('switch', 'cooking')"
    >
      备餐中 <span class="badge">{{ statistics.cooking }}</span>
    </div>
    <div
        class="tab-item"
        :class="{ active: activeTab === 'pickup' }"
        @click="$emit('switch', 'pickup')"
    >
      待取餐 <span class="badge">{{ statistics.pickup }}</span>
    </div>
    <div
        class="tab-item"
        :class="{ active: activeTab === 'delivering' }"
        @click="$emit('switch', 'delivering')"
    >
      派送中 <span class="badge">{{ statistics.delivering }}</span>
    </div>
    <div
        class="tab-item"
        :class="{ active: activeTab === 'completed' }"
        @click="$emit('switch', 'completed')"
    >
      已完成 <span class="badge">{{ statistics.completed }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  activeTab: string,
  statistics: { total: number; pending: number; cooking: number; pickup: number; delivering: number; completed: number }
}>()

defineEmits(['switch'])
</script>

<style scoped lang="scss">
.order-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 20px;
  background: #fff;
  padding: 6px;
  border-radius: 12px;
  width: fit-content;
  flex-wrap: wrap;

  .tab-item {
    padding: 10px 22px;
    cursor: pointer;
    border-radius: 8px;
    transition: all 0.2s;
    font-size: 15px;
    color: #666;

    &:hover { background: #f5f5f5; }

    &.active {
      background: #1890ff;
      color: #fff;
      .badge { background: rgba(255, 255, 255, 0.2); color: #fff; }
    }

    .badge {
      margin-left: 6px;
      padding: 2px 8px;
      background: #f0f0f0;
      border-radius: 10px;
      font-size: 13px;
      color: #666;

      &.warning { background: #ff4d4f; color: #fff; }
    }
  }
}
</style>
