<template>
  <div class="rider-management">
    <CommonSearchBar
      v-model="searchForm"
      :fields="searchFields"
      :show-default-buttons="true"
      @search="handleSearch"
      @reset="handleReset"
    >
      <template #buttons>
        <el-button type="primary" @click="handleCreate">新增骑手</el-button>
      </template>
    </CommonSearchBar>

    <el-card class="data-table" shadow="never">
      <el-table :data="riderList" style="width: 100%" v-loading="loading">
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'warning' : 'danger'" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sex" label="性别" width="70" />
        <el-table-column label="当前位置" min-width="200">
          <template #default="{ row }">
            <span v-if="row.currentLng && row.currentLat">
              {{ row.currentLng.toFixed(6) }}, {{ row.currentLat.toFixed(6) }}
            </span>
            <span v-else class="text-gray">离线</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalOrders" label="完成订单" width="100" />
        <el-table-column prop="createTime" label="注册时间" width="180">
          <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
            <el-button
              v-if="row.status !== 0"
              :type="row.status === 3 ? 'success' : 'danger'"
              link
              @click="handleToggleStatus(row)"
            >
              {{ row.status === 3 ? '启用' : '禁用' }}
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="formVisible" :title="isEdit ? '编辑骑手' : '新增骑手'" width="500px">
      <el-form :model="form" label-width="80px" ref="formRef" :rules="formRules">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" :placeholder="isEdit ? '不填则不修改' : '请输入密码'" show-password />
        </el-form-item>
        <el-form-item label="性别" prop="sex">
          <el-select v-model="form.sex" placeholder="请选择性别" style="width:100%">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>
        <el-form-item label="身份证号" prop="idNumber">
          <el-input v-model="form.idNumber" placeholder="请输入身份证号" maxlength="18" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="handleFormSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRiderPage, updateRiderStatus, createRider, updateRider, deleteRider } from '@/api/riderApi'
import CommonSearchBar from '@/components/common/SearchBar/index.vue'
import CommonPagination from '@/components/common/Pagination/index.vue'
import type { SearchField } from '@/types/common'

const loading = ref(false)
const riderList = ref<any[]>([])

const searchForm = reactive({ keyword: '', status: '' })
const searchFields: SearchField[] = [
  { prop: 'keyword', label: '姓名/手机号', type: 'input', placeholder: '搜索' },
  { prop: 'status', label: '状态', type: 'select', placeholder: '全部', options: [
    { label: '空闲', value: 1 }, { label: '配送中', value: 2 }, { label: '禁用', value: 3 }
  ]}
]

const pagination = reactive({ current: 1, size: 10, total: 0 })

const getStatusText = (status: number) => {
  const map: Record<number, string> = { 0: '离线', 1: '空闲', 2: '配送中', 3: '禁用' }
  return map[status] || '未知'
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

let searchTimer: ReturnType<typeof setTimeout> | null = null
watch(searchForm, () => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { handleSearch() }, 300)
}, { deep: true })

const loadData = async () => {
  loading.value = true
  try {
    const params: any = {
      page: pagination.current,
      pageSize: pagination.size
    }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = Number(searchForm.status)
    const res = await getRiderPage(params)
    if (res.data?.code === 200) {
      riderList.value = res.data.data?.records || []
      pagination.total = res.data.data?.total || 0
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.current = 1; loadData() }
const handleReset = () => { searchForm.keyword = ''; searchForm.status = '' }
const handleSizeChange = () => { pagination.current = 1; loadData() }

const handleToggleStatus = async (row: any) => {
  const newStatus = row.status === 3 ? 1 : 3
  const action = newStatus === 3 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}骑手 ${row.name}？`, '确认', { type: 'warning' })
    await updateRiderStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    loadData()
  } catch {}
}

// 新增/编辑
const formVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<any>(null)

const form = ref({ username: '', name: '', phone: '', password: '', sex: '', idNumber: '' })

const formRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{2,50}$/, message: '用户名只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}

const handleCreate = () => {
  isEdit.value = false
  editingId.value = null
  form.value = { username: '', name: '', phone: '', password: '', sex: '', idNumber: '' }
  formRules.password = [{ required: true, message: '请输入密码', trigger: 'blur' }]
  formVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  editingId.value = row.id
  form.value = {
    username: row.username,
    name: row.name,
    phone: row.phone,
    password: '',
    sex: row.sex || '',
    idNumber: row.idNumber || ''
  }
  formRules.password = [] // 编辑时密码可选
  formVisible.value = true
}

const handleFormSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const data: any = {
      username: form.value.username,
      name: form.value.name,
      phone: form.value.phone,
      sex: form.value.sex || undefined,
      idNumber: form.value.idNumber || undefined
    }
    if (form.value.password) data.password = form.value.password

    if (isEdit.value && editingId.value) {
      // 编辑时如果密码为空，不传 password
      if (!data.password) delete data.password
      await updateRider(editingId.value, data)
      ElMessage.success('修改成功')
    } else {
      await createRider(data)
      ElMessage.success('新增成功')
    }
    formVisible.value = false
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

// 删除
const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除骑手 ${row.name}？删除后不可恢复。`, '确认删除', {
      type: 'warning',
      confirmButtonText: '确定删除',
      confirmButtonClass: 'el-button--danger'
    })
    await deleteRider(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch {}
}

onMounted(() => { loadData() })
</script>

<style scoped lang="scss">
.rider-management {
  padding: 0;
}
.data-table {
  margin-top: 16px;
  border-radius: 8px;
}
.text-gray {
  color: #999;
}
</style>