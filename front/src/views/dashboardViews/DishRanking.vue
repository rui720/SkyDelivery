<template>
  <div class="ranking-card">
    <div class="ranking-header">
      <div class="ranking-tabs">
        <span
            :class="{ active: activeTab === 'sales' }"
            @click="switchTab('sales')"
        >销量排行</span>
        <span
            :class="{ active: activeTab === 'bad' }"
            @click="switchTab('bad')"
        >差评排行</span>
      </div>
      <span class="more" @click="$emit('viewMore', activeTab)">查看更多 →</span>
    </div>
    <div class="ranking-list">
      <div class="ranking-item" v-for="item in currentList" :key="item.id || item.rank">
        <div class="rank-number" :class="getRankClass(item.rank)">{{ item.rank }}</div>
        <div class="rank-name">{{ item.name }}</div>
        <div class="rank-value">
          {{ activeTab === 'sales' ? item.sales + '份' : item.badReviews + '条' }}
        </div>
      </div>
      <div v-if="currentList.length === 0" class="empty-tip">暂无数据</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'

const props = defineProps<{
  saleList: any[]       // 销量排行数据，每项 { rank, name, sales, ... }
  badList?: any[]       // 差评排行数据，每项 { rank, name, badReviews, ... }
}>()

defineEmits<{
  viewMore: [tab: string]
}>()

const activeTab = ref<'sales' | 'bad'>('sales')

const currentList = computed(() => {
  if (activeTab.value === 'bad') {
    return props.badList || []
  }
  return props.saleList
})

const switchTab = (tab: 'sales' | 'bad') => {
  activeTab.value = tab
}

const getRankClass = (rank: number) => {
  if (rank === 1) return 'gold'
  if (rank === 2) return 'silver'
  if (rank === 3) return 'bronze'
  return ''
}
</script>

<style scoped lang="scss">
.ranking-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

  .ranking-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    .ranking-tabs {
      display: flex;
      gap: 20px;

      span {
        font-size: 16px;
        color: #8c8c8c;
        cursor: pointer;
        padding-bottom: 4px;
        border-bottom: 2px solid transparent;
        transition: all 0.2s;

        &:hover { color: #262626; }
        &.active {
          color: #1890ff;
          border-bottom-color: #1890ff;
          font-weight: 500;
        }
      }
    }

    .more {
      font-size: 14px;
      color: #1890ff;
      cursor: pointer;

      &:hover { opacity: 0.8; }
    }
  }

  .ranking-list {
    .ranking-item {
      display: flex;
      align-items: center;
      padding: 14px 0;
      border-bottom: 1px solid #f0f0f0;

      &:last-child { border-bottom: none; }

      .rank-number {
        width: 36px;
        height: 36px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 8px;
        font-weight: 600;
        font-size: 15px;
        margin-right: 14px;

        &.gold { background: linear-gradient(135deg, #ffd700, #ffb347); color: #fff; }
        &.silver { background: linear-gradient(135deg, #c0c0c0, #a0a0a0); color: #fff; }
        &.bronze { background: linear-gradient(135deg, #cd7f32, #b87333); color: #fff; }
        &:not(.gold):not(.silver):not(.bronze) { background: #f5f5f5; color: #8c8c8c; }
      }

      .rank-name {
        flex: 1;
        font-size: 15px;
        color: #262626;
      }

      .rank-value {
        font-size: 15px;
        font-weight: 500;
        color: #1890ff;
      }
    }

    .empty-tip {
      text-align: center;
      color: #bfbfbf;
      padding: 40px 0;
    }
  }
}
</style>