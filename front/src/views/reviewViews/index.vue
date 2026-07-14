<template>
  <div class="review-management">
    <CommonSearchBar
      v-model="searchForm"
      :fields="searchFields"
      :show-default-buttons="true"
      @search="handleSearch"
      @reset="handleReset"
    />

    <el-card class="data-table" shadow="never">
      <el-table :data="reviewList" style="width: 100%" v-loading="loading" @row-click="openDetail">
        <el-table-column prop="userName" label="用户" width="90" />
        <el-table-column label="订单信息" width="220">
          <template #default="{ row }">
            <div class="order-info-cell">
              <div class="order-number" v-if="row.orderNumber">订单号：{{ row.orderNumber }}</div>
              <div class="order-amount" v-if="row.orderAmount">金额：¥{{ row.orderAmount }}</div>
              <div class="order-dishes" v-if="row.orderDishes && row.orderDishes.length">
                <span class="dish-tag" v-for="(dish, idx) in row.orderDishes" :key="idx">
                  {{ dish.name }}×{{ dish.number }}
                </span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="dishName" label="评价菜品" width="120" />
        <el-table-column label="评分" width="150">
          <template #default="{ row }">
            <el-rate v-model="row.rating" disabled :colors="['#F7BA2A', '#F7BA2A', '#F7BA2A']" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="180" show-overflow-tooltip />
        <el-table-column label="商家回复" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.reply">{{ row.reply }}</span>
            <el-tag v-else type="info" size="small">未回复</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评价时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="120">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="openReply(row)">
              {{ row.reply ? '修改回复' : '回复' }}
            </el-button>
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
      @page-change="loadData"
      @size-change="handleSizeChange"
    />

    <el-dialog v-model="detailVisible" title="评价详情" width="600px" class="detail-dialog">
      <div class="detail-content" v-if="currentReview">
        <div class="detail-section">
          <div class="detail-row">
            <span class="detail-label">用户：</span>
            <span>{{ currentReview.userName }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">评分：</span>
            <el-rate v-model="currentReview.rating" disabled :colors="['#F7BA2A', '#F7BA2A', '#F7BA2A']" />
          </div>
          <div class="detail-row">
            <span class="detail-label">评价内容：</span>
            <span>{{ currentReview.content || '无' }}</span>
          </div>
          <div class="detail-row" v-if="currentReview.images">
            <span class="detail-label">评价图片：</span>
            <div class="detail-images">
              <el-image
                v-for="(img, idx) in currentReview.images.split(',')"
                :key="idx"
                :src="img"
                :preview-src-list="currentReview.images.split(',')"
                :initial-index="idx"
                style="width: 80px; height: 80px; border-radius: 6px;"
                fit="cover"
              />
            </div>
          </div>
          <div class="detail-row">
            <span class="detail-label">评价时间：</span>
            <span>{{ formatDate(currentReview.createTime) }}</span>
          </div>
        </div>

        <div class="detail-section" v-if="currentReview.orderNumber || currentReview.orderAmount || (currentReview.orderDishes && currentReview.orderDishes.length)">
          <div class="section-title">订单信息</div>
          <div class="detail-row" v-if="currentReview.orderNumber">
            <span class="detail-label">订单号：</span>
            <span>{{ currentReview.orderNumber }}</span>
          </div>
          <div class="detail-row" v-if="currentReview.orderAmount">
            <span class="detail-label">订单金额：</span>
            <span class="amount-text">¥{{ currentReview.orderAmount }}</span>
          </div>
          <div class="detail-row" v-if="currentReview.orderDishes && currentReview.orderDishes.length">
            <span class="detail-label">订单菜品：</span>
            <div class="detail-dish-list">
              <el-tag v-for="(dish, idx) in currentReview.orderDishes" :key="idx" class="dish-tag-item">
                {{ dish.name }} × {{ dish.number }} ¥{{ dish.amount }}
              </el-tag>
            </div>
          </div>
        </div>

        <div class="detail-section" v-if="currentReview.reply">
          <div class="section-title">商家回复</div>
          <div class="reply-box">
            <p class="reply-text">{{ currentReview.reply }}</p>
            <p class="reply-time" v-if="currentReview.replyTime">回复时间：{{ formatDate(currentReview.replyTime) }}</p>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" @click="detailVisible = false; openReply(currentReview)">
          {{ currentReview?.reply ? '修改回复' : '回复' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="replyVisible" title="回复评价" width="500px">
      <div class="reply-review-info" v-if="currentReview">
        <p><strong>用户：</strong>{{ currentReview.userName }}</p>
        <p><strong>评分：</strong>
          <el-rate v-model="currentReview.rating" disabled />
        </p>
        <p><strong>评价内容：</strong>{{ currentReview.content }}</p>
        <div v-if="currentReview.orderDishes && currentReview.orderDishes.length" class="reply-order-info">
          <p><strong>订单菜品：</strong></p>
          <div class="reply-dish-list">
            <el-tag v-for="(dish, idx) in currentReview.orderDishes" :key="idx" class="dish-tag-item">
              {{ dish.name }} × {{ dish.number }} ¥{{ dish.amount }}
            </el-tag>
          </div>
          <p v-if="currentReview.orderAmount"><strong>订单金额：</strong>¥{{ currentReview.orderAmount }}</p>
        </div>
      </div>
      <el-input
        v-model="replyContent"
        type="textarea"
        :rows="4"
        placeholder="请输入回复内容"
        maxlength="500"
        show-word-limit
      />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReply">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getReviewList, replyReview } from '@/api/reviewApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import type { SearchField } from '@/types/common'

const loading = ref(false)
const reviewList = ref<any[]>([])
const pagination = reactive({ current: 1, size: 10, total: 0 })
const detailVisible = ref(false)
const replyVisible = ref(false)
const currentReview = ref<any>(null)
const replyContent = ref('')

const searchForm = reactive({ keyword: '', rating: '' as any, hasReply: '' as any })
const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '搜索', placeholder: '用户/菜品' },
  { type: 'select', prop: 'rating', label: '评分', placeholder: '全部', options: [
    { label: '5星', value: 5 }, { label: '4星', value: 4 },
    { label: '3星', value: 3 }, { label: '2星', value: 2 }, { label: '1星', value: 1 }
  ]},
  { type: 'select', prop: 'hasReply', label: '回复状态', placeholder: '全部', options: [
    { label: '已回复', value: 'true' }, { label: '未回复', value: 'false' }
  ]}
]

let searchTimer: ReturnType<typeof setTimeout> | null = null
watch(searchForm, () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { handleSearch() }, 300)
}, { deep: true })

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const loadData = async () => {
  loading.value = true
  try {
    const params: any = {
      page: pagination.current,
      size: pagination.size
    }
    if (searchForm.rating) params.rating = Number(searchForm.rating)
    if (searchForm.hasReply) params.hasReply = searchForm.hasReply === 'true'
    if (searchForm.keyword) params.dishName = searchForm.keyword
    const res = await getReviewList(params)
    if (res.data?.code === 200) {
      reviewList.value = res.data.data?.records || []
      pagination.total = res.data.data?.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.current = 1; loadData() }
const handleReset = () => { searchForm.keyword = ''; searchForm.rating = ''; searchForm.hasReply = '' }
const handleSizeChange = () => { pagination.current = 1; loadData() }

const openDetail = (row: any) => {
  currentReview.value = row
  detailVisible.value = true
}

const openReply = (row: any) => {
  currentReview.value = row
  replyContent.value = row.reply || ''
  replyVisible.value = true
}

const submitReply = async () => {
  if (!replyContent.value.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  try {
    await replyReview(currentReview.value.id, replyContent.value)
    ElMessage.success('回复成功')
    replyVisible.value = false
    loadData()
  } catch (e) {
    console.error(e)
  }
}

onMounted(() => { loadData() })
</script>

<style scoped lang="scss">
.review-management {
  padding: 0;
}
.data-table {
  margin-top: 16px;
  border-radius: 8px;

  :deep(.el-table__row) {
    cursor: pointer;
  }
}
.order-info-cell {
  .order-number {
    font-size: 12px;
    color: #909399;
    margin-bottom: 4px;
  }
  .order-amount {
    font-size: 13px;
    color: #e6a23c;
    font-weight: 600;
    margin-bottom: 4px;
  }
  .order-dishes {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
  .dish-tag {
    font-size: 11px;
    background: #f0f2f5;
    padding: 2px 6px;
    border-radius: 4px;
    color: #606266;
  }
}
.detail-content {
  .detail-section {
    margin-bottom: 20px;

    &:last-child {
      margin-bottom: 0;
    }
  }
  .section-title {
    font-size: 15px;
    font-weight: 600;
    color: #303133;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid #ebeef5;
  }
  .detail-row {
    display: flex;
    align-items: flex-start;
    margin-bottom: 12px;
    line-height: 1.6;
  }
  .detail-label {
    flex-shrink: 0;
    width: 80px;
    color: #909399;
    font-size: 14px;
  }
  .detail-images {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .amount-text {
    color: #e6a23c;
    font-weight: 600;
    font-size: 15px;
  }
  .detail-dish-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .dish-tag-item {
    font-size: 12px;
  }
  .reply-box {
    background: #f0f9eb;
    border-radius: 8px;
    padding: 12px 16px;
    border-left: 3px solid #67c23a;
  }
  .reply-text {
    font-size: 14px;
    color: #303133;
    margin: 0 0 8px 0;
    line-height: 1.6;
  }
  .reply-time {
    font-size: 12px;
    color: #909399;
    margin: 0;
  }
}
.reply-review-info {
  margin-bottom: 16px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
  p { margin: 8px 0; }
}
.reply-order-info {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #dcdfe6;
}
.reply-dish-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 8px 0;
}
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0 0;
}
</style>
