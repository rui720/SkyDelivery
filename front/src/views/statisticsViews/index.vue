<template>
  <div class="statistics-page">
    <el-card class="filter-card" shadow="never">
      <el-form :model="filterForm" inline class="filter-form">
        <el-form-item label="日期范围">
          <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              clearable
              @change="onFilterChange"
          />
        </el-form-item>

        <el-form-item label="类型">
          <el-select
              v-model="filterForm.type"
              placeholder="全部"
              clearable
              @change="onFilterChange"
          >
            <el-option label="全部" :value="0" />
            <el-option label="菜品" :value="1" />
            <el-option label="套餐" :value="2" />
          </el-select>
        </el-form-item>

        <el-form-item label="分类">
          <el-select
              v-model="filterForm.categoryId"
              placeholder="全部分类"
              clearable
              filterable
              @change="onFilterChange"
          >
            <el-option
                v-for="cat in categoryList"
                :key="cat.id"
                :label="cat.name"
                :value="cat.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="搜索">
          <el-input
              v-model="filterForm.keyword"
              placeholder="商品名称"
              clearable
              @keyup.enter="onFilterChange"
              @clear="onFilterChange"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="onFilterChange">查询</el-button>
          <el-button @click="exportExcel">导出Excel</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="content-card" shadow="never">
      <div class="content-header">
        <div class="header-left">
          <el-radio-group v-model="displayMode" @change="onDisplayModeChange">
            <el-radio-button value="single">单品对比</el-radio-button>
            <el-radio-button value="multiple">整体趋势</el-radio-button>
          </el-radio-group>

          <el-radio-group
              v-if="displayMode === 'single'"
              v-model="singleSortField"
              @change="onSingleSortChange"
              style="margin-left: 16px"
          >
            <el-radio-button value="salesCount">按销量</el-radio-button>
            <el-radio-button value="totalAmount">按金额</el-radio-button>
          </el-radio-group>

          <el-radio-group
              v-if="displayMode === 'multiple'"
              v-model="multipleChartField"
              style="margin-left: 16px"
          >
            <el-radio-button value="totalSales">销量趋势</el-radio-button>
            <el-radio-button value="totalAmount">金额趋势</el-radio-button>
          </el-radio-group>
        </div>

        <div class="header-right">
          <el-radio-group v-model="viewType" size="small">
            <el-radio-button value="chart">
              <el-icon><TrendCharts /></el-icon> 图表
            </el-radio-button>
            <el-radio-button value="table">
              <el-icon><Grid /></el-icon> 表格
            </el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <div class="content-body">
        <div v-if="viewType === 'chart'" class="chart-wrapper">
          <div ref="chartRef" class="chart-container"></div>
        </div>

        <div v-else class="table-wrapper">
          <el-table
              v-if="displayMode === 'single'"
              :data="sortedDishList"
              stripe
              border
              style="width: 100%"
          >
            <el-table-column type="index" label="排名" width="70" align="center" />
            <el-table-column prop="name" label="名称" min-width="180" />
            <el-table-column prop="categoryName" label="分类" width="120" />
            <el-table-column prop="salesCount" label="销量" width="100" align="right" sortable />
            <el-table-column prop="totalAmount" label="总金额" width="130" align="right" sortable>
              <template #default="{ row }">
                <span class="amount-text">¥{{ row.totalAmount?.toFixed(2) }}</span>
              </template>
            </el-table-column>
          </el-table>

          <el-table
              v-else
              :data="dailyList"
              stripe
              border
              style="width: 100%"
          >
            <el-table-column prop="date" label="日期" width="130" />
            <el-table-column prop="totalSales" label="总销量" width="100" align="right" sortable />
            <el-table-column prop="totalAmount" label="总金额" width="130" align="right" sortable>
              <template #default="{ row }">
                <span class="amount-text">¥{{ row.totalAmount?.toFixed(2) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="validOrders" label="有效订单" width="110" align="right" sortable />
            <el-table-column prop="cancelledOrders" label="取消订单" width="110" align="right" sortable />
            <el-table-column prop="completionRate" label="完成率" width="110" align="center">
              <template #default="{ row }">
                <el-progress
                    :percentage="Number(row.completionRate) || 0"
                    :stroke-width="14"
                    :text-inside="true"
                    :color="getCompletionColor(Number(row.completionRate) || 0)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { TrendCharts, Grid } from '@element-plus/icons-vue'
import { getStatisticsData } from '@/api/statisticsApi'
import { getCategoryList } from '@/api/categoryApi'

interface DishStatistics {
  name: string
  categoryName: string
  salesCount: number
  totalAmount: number
}

interface DailyStatistics {
  date: string
  totalSales: number
  totalAmount: number
  validOrders: number
  cancelledOrders: number
  completionRate: number
}

interface CategoryItem {
  id: number
  name: string
}

const filterForm = reactive({
  type: 0,
  categoryId: null as number | null,
  keyword: ''
})
const getDefaultDateRange = (): [string, string] => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 6)
  const fmt = (d: Date) => {
    const y = d.getFullYear()
    const m = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    return `${y}-${m}-${day}`
  }
  return [fmt(start), fmt(end)]
}

const dateRange = ref<[string, string] | null>(getDefaultDateRange())
const displayMode = ref<'single' | 'multiple'>('single')
const viewType = ref<'chart' | 'table'>('chart')
const singleSortField = ref<'salesCount' | 'totalAmount'>('salesCount')
const multipleChartField = ref<'totalSales' | 'totalAmount'>('totalSales')

const dishList = ref<DishStatistics[]>([])
const dailyList = ref<DailyStatistics[]>([])
const categoryList = ref<CategoryItem[]>([])
const chartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null

const sortedDishList = computed(() => {
  const list = [...dishList.value]
  const field = singleSortField.value
  return list.sort((a, b) => {
    const va = a[field] || 0
    const vb = b[field] || 0
    return vb - va
  })
})

const getCompletionColor = (rate: number): string => {
  if (rate >= 90) return '#67c23a'
  if (rate >= 70) return '#e6a23c'
  return '#f56c6c'
}

const fetchCategories = async () => {
  try {
    const res = await getCategoryList({})
    const data = res.data?.data || res.data || []
    categoryList.value = Array.isArray(data) ? data : []
  } catch (e) {
    categoryList.value = []
  }
}

const fetchData = async () => {
  try {
    const params: any = {
      mode: displayMode.value
    }
    if (dateRange.value && dateRange.value[0]) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    if (filterForm.type && filterForm.type !== 0) {
      params.type = filterForm.type
    }
    if (filterForm.categoryId) {
      params.categoryId = filterForm.categoryId
    }
    if (filterForm.keyword) {
      params.keyword = filterForm.keyword
    }

    const res = await getStatisticsData(params)
    const data = res.data?.data || {}

    if (displayMode.value === 'single') {
      dishList.value = data.dishList || []
    } else {
      dailyList.value = data.dailyList || []
    }

    if (viewType.value === 'chart') {
      await nextTick()
      renderChart()
    }
  } catch (e) {
    console.error('获取统计数据失败:', e)
  }
}

const renderChart = () => {
  if (!chartRef.value) {
    console.warn('图表容器未找到')
    return
  }

  // 如果图表实例已存在，先销毁
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }

  // 重新初始化图表实例
  chartInstance = echarts.init(chartRef.value)

  if (displayMode.value === 'single') {
    renderBarChart()
  } else {
    renderLineChart()
  }
}

const renderBarChart = () => {
  if (!chartInstance) return

  const data = sortedDishList.value
  const field = singleSortField.value
  const names = data.map(d => d.name)
  const values = data.map(d => d[field] || 0)

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params: any) => {
        const p = params[0]
        const item = data[p.dataIndex]
        return `<strong>${p.name}</strong><br/>
                分类：${item.categoryName}<br/>
                销量：${item.salesCount}<br/>
                金额：¥${item.totalAmount?.toFixed(2)}`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: names,
      axisLabel: {
        rotate: names.length > 10 ? 45 : 0,
        interval: 0,
        fontSize: 12
      }
    },
    yAxis: {
      type: 'value',
      name: field === 'salesCount' ? '销量' : '金额(元)'
    },
    dataZoom: names.length > 15 ? [{
      type: 'slider',
      start: 0,
      end: 50,
      bottom: '5%'
    }] : [],
    series: [{
      type: 'bar',
      data: values,
      barMaxWidth: 50,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#1890ff' },
          { offset: 1, color: '#69c0ff' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#40a9ff' },
            { offset: 1, color: '#91d5ff' }
          ])
        }
      }
    }]
  }

  chartInstance.setOption(option, true)
}

const renderLineChart = () => {
  if (!chartInstance) return

  const data = dailyList.value
  const dates = data.map(d => d.date)
  const field = multipleChartField.value
  const values = data.map(d => d[field] || 0)

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      formatter: (params: any) => {
        const p = params[0]
        const item = data[p.dataIndex]
        return `<strong>${item.date}</strong><br/>
                总销量：${item.totalSales}<br/>
                总金额：¥${item.totalAmount?.toFixed(2)}<br/>
                有效订单：${item.validOrders}<br/>
                取消订单：${item.cancelledOrders}<br/>
                完成率：${item.completionRate}%`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '10%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: {
        rotate: dates.length > 15 ? 45 : 0,
        fontSize: 12,
        interval: dates.length > 15 ? Math.ceil(dates.length / 15) - 1 : 'auto' as any
      },
      axisTick: {
        alignWithLabel: false,
        interval: 0
      }
    },
    yAxis: {
      type: 'value',
      name: field === 'totalSales' ? '销量' : '金额(元)'
    },
    dataZoom: dates.length > 30 ? [{
      type: 'slider',
      start: 0,
      end: 50,
      bottom: '5%'
    }] : [],
    series: [{
      type: 'line',
      data: values,
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: {
        width: 3,
        color: '#1890ff'
      },
      itemStyle: {
        color: '#1890ff',
        borderWidth: 2,
        borderColor: '#fff'
      },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(24,144,255,0.3)' },
          { offset: 1, color: 'rgba(24,144,255,0.02)' }
        ])
      }
    }]
  }

  chartInstance.setOption(option, true)
}

const onFilterChange = () => {
  fetchData()
}

const onDisplayModeChange = () => {
  fetchData()
}

const onSingleSortChange = () => {
  if (viewType.value === 'chart') {
    nextTick(() => renderChart())
  }
}

const exportExcel = () => {
  let csvContent = ''
  let filename = ''

  if (displayMode.value === 'single') {
    const data = sortedDishList.value
    csvContent = '排名,名称,分类,销量,总金额\n'
    data.forEach((item, index) => {
      csvContent += `${index + 1},${item.name},${item.categoryName},${item.salesCount},${item.totalAmount?.toFixed(2)}\n`
    })
    filename = '单品统计'
  } else {
    const data = dailyList.value
    csvContent = '日期,总销量,总金额,有效订单,取消订单,完成率\n'
    data.forEach(item => {
      csvContent += `${item.date},${item.totalSales},${item.totalAmount?.toFixed(2)},${item.validOrders},${item.cancelledOrders},${item.completionRate}%\n`
    })
    filename = '趋势统计'
  }

  const BOM = '\uFEFF'
  const blob = new Blob([BOM + csvContent], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${filename}_${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
}

const handleResize = () => {
  chartInstance?.resize()
}

watch(viewType, async (val) => {
  if (val === 'chart') {
    await nextTick()
    setTimeout(() => {
      renderChart()
    }, 100)
  }
})

watch(multipleChartField, () => {
  if (viewType.value === 'chart' && displayMode.value === 'multiple') {
    nextTick(() => renderChart())
  }
})

watch(dateRange, () => {
  onFilterChange()
})

watch(() => filterForm.type, () => {
  onFilterChange()
})

watch(() => filterForm.categoryId, () => {
  onFilterChange()
})

watch(() => filterForm.keyword, () => {
  onFilterChange()
})

onMounted(async () => {
  await fetchCategories()
  await fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  chartInstance = null
})
</script>

<style scoped lang="scss">
.statistics-page {
  animation: fadeIn 0.3s ease;
}

.filter-card {
  margin-bottom: 20px;

  :deep(.el-card__body) {
    padding: 20px;
  }

  .filter-form {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    :deep(.el-form-item) {
      margin-bottom: 0;
    }

    :deep(.el-form-item__label) {
      font-size: 14px;
      color: #606266;
      font-weight: 500;
    }
  }
}

.content-card {
  :deep(.el-card__body) {
    padding: 20px;
  }
}

.content-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }
}

.content-body {
  min-height: 400px;
}

.chart-wrapper {
  width: 100%;

  .chart-container {
    width: 100%;
    height: 450px;
  }
}

.table-wrapper {
  width: 100%;
}

.amount-text {
  color: #f56c6c;
  font-weight: 600;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
