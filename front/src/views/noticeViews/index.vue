<template>
  <div class="notice-management">
    <CommonSearchBar
      v-model="searchForm"
      :fields="searchFields"
      :show-default-buttons="true"
      @search="handleSearch"
      @reset="handleReset"
    >
      <template #right-buttons>
        <el-form-item>
          <el-button type="success" :icon="Plus" @click="openAdd">新增公告</el-button>
        </el-form-item>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table :data="noticeList" style="width: 100%" v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.type === 0 ? 'info' : 'warning'" size="small">
              {{ row.type === 0 ? '系统公告' : '活动公告' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="240">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button
              :type="row.status === 1 ? 'warning' : 'success'"
              link
              @click="handleToggleStatus(row)"
            >
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="formVisible" :title="isEdit ? '编辑公告' : '新增公告'" width="600px">
      <el-form :model="formData" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="formData.title" placeholder="请输入公告标题" maxlength="100" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-radio-group v-model="formData.type">
            <el-radio :value="0">系统公告</el-radio>
            <el-radio :value="1">活动公告</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="formData.content" type="textarea" :rows="6" placeholder="请输入公告内容" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="formData.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getNoticeList, createNotice, updateNotice, updateNoticeStatus, deleteNotice } from '@/api/noticeApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import type { SearchField } from '@/types/common'

const loading = ref(false)
const noticeList = ref<any[]>([])
const formVisible = ref(false)
const isEdit = ref(false)
const formData = ref({ id: undefined as number | undefined, title: '', content: '', type: 0, status: 1 })

const searchForm = reactive({
  keyword: '',
  type: '' as any,
  status: '' as any
})

const searchFields: SearchField[] = [
  { type: 'input', prop: 'keyword', label: '标题', placeholder: '搜索公告标题' },
  { type: 'select', prop: 'type', label: '类型', placeholder: '全部', options: [
    { label: '系统公告', value: 0 },
    { label: '活动公告', value: 1 }
  ]},
  { type: 'select', prop: 'status', label: '状态', placeholder: '全部', options: [
    { label: '上架', value: 1 },
    { label: '下架', value: 0 }
  ]}
]

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

let searchTimer: ReturnType<typeof setTimeout> | null = null
const triggerSearch = () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { handleSearch() }, 300)
}

watch(searchForm, () => { triggerSearch() }, { deep: true })

const loadData = async () => {
  loading.value = true
  try {
    const params: any = {}
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.type !== '' && searchForm.type !== null) params.type = searchForm.type
    if (searchForm.status !== '' && searchForm.status !== null) params.status = searchForm.status
    const res = await getNoticeList(params)
    if (res.data?.code === 200) {
      let list = res.data.data || []
      if (searchForm.keyword) {
        list = list.filter((n: any) => n.title.indexOf(searchForm.keyword) !== -1)
      }
      noticeList.value = list
      pagination.total = list.length
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.current = 1; loadData() }
const handleReset = () => { searchForm.keyword = ''; searchForm.type = ''; searchForm.status = '' }
const handleSizeChange = () => { pagination.current = 1; loadData() }

const openAdd = () => {
  isEdit.value = false
  formData.value = { id: undefined, title: '', content: '', type: 0, status: 1 }
  formVisible.value = true
}

const openEdit = (row: any) => {
  isEdit.value = true
  formData.value = { ...row }
  formVisible.value = true
}

const submitForm = async () => {
  if (!formData.value.title || !formData.value.content) {
    ElMessage.warning('请填写完整信息')
    return
  }
  try {
    if (isEdit.value && formData.value.id) {
      await updateNotice(formData.value.id, formData.value)
    } else {
      await createNotice(formData.value)
    }
    ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
    formVisible.value = false
    loadData()
  } catch (e) {
    console.error(e)
  }
}

const handleToggleStatus = async (row: any) => {
  const newStatus = row.status === 1 ? 0 : 1
  try {
    await updateNoticeStatus(row.id, newStatus)
    ElMessage.success(newStatus === 1 ? '已上架' : '已下架')
    loadData()
  } catch (e) {
    console.error(e)
  }
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定删除该公告？', '确认', { type: 'warning' })
    await deleteNotice(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch {}
}

onMounted(() => { loadData() })
</script>

<style scoped lang="scss">
.notice-management {
  animation: fadeIn 0.3s ease;
}
.data-table {
  margin-bottom: 20px;
  border-radius: 12px;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
