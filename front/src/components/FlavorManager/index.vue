<template>
  <el-dialog
      v-model="visible"
      title="口味管理"
      width="600px"
      :close-on-click-modal="false"
      @close="handleClose"
      @opened="initSortable"
  >
    <div class="flavor-manager">
      <div class="flavor-toolbar">
        <el-button type="primary" size="small" :icon="Plus" @click="handleAdd">新增口味</el-button>
        <el-button
            type="danger"
            size="small"
            :icon="Delete"
            :disabled="selectedIds.length === 0"
            @click="handleBatchDelete"
        >
          批量删除 ({{ selectedIds.length }})
        </el-button>
      </div>

      <el-table
          ref="tableRef"
          :data="flavorList"
          style="width: 100%"
          @selection-change="handleSelectionChange"
          max-height="420"
          size="small"
          row-key="sortKey"
      >
        <el-table-column type="selection" width="45" />
        <el-table-column label="拖拽排序" width="72" align="center" class-name="drag-handle-cell">
          <template #default>
            <el-icon class="drag-handle" :size="20">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
                <circle cx="9" cy="6" r="1.5"/>
                <circle cx="15" cy="6" r="1.5"/>
                <circle cx="9" cy="12" r="1.5"/>
                <circle cx="15" cy="12" r="1.5"/>
                <circle cx="9" cy="18" r="1.5"/>
                <circle cx="15" cy="18" r="1.5"/>
              </svg>
            </el-icon>
          </template>
        </el-table-column>
        <el-table-column label="口味名称" min-width="220">
          <template #default="{ row }">
            <el-input
                v-model="row.name"
                size="small"
                placeholder="请输入口味名称"
                :class="{ 'is-modified': row._modified }"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="flavor-empty" v-if="flavorList.length === 0">
        <el-empty description="暂无口味数据，点击上方「新增口味」添加" />
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">关闭</el-button>
      <el-button type="primary" @click="handleSave" :loading="saving">保存更改</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import { Plus, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Sortable from 'sortablejs'
import { getFlavorList, addFlavor, updateFlavor, deleteFlavor, batchDeleteFlavors, batchSortFlavors } from '@/api/flavorApi'
import type { FlavorItem } from '@/api/flavorApi'

interface FlavorRow extends FlavorItem {
  _new?: boolean
  _modified?: boolean
  _deleted?: boolean
  sortKey: string
}

const props = withDefaults(defineProps<{
  visible: boolean
}>(), {
  visible: false
})

const emit = defineEmits<{
  (e: 'update:visible', visible: boolean): void
  (e: 'saved'): void
}>()

const visible = ref(props.visible)
const flavorList = ref<FlavorRow[]>([])
const selectedIds = ref<number[]>([])
const saving = ref(false)
const loading = ref(false)
const tableRef = ref()

let sortableInstance: Sortable | null = null

watch(() => props.visible, (val) => {
  visible.value = val
  if (val) loadFlavors()
})

watch(visible, (val) => {
  emit('update:visible', val)
})

const loadFlavors = async () => {
  loading.value = true
  try {
    const res = await getFlavorList()
    flavorList.value = (res.data.data || []).map((f: any) => ({
      ...f,
      _new: false,
      _modified: false,
      sortKey: `existing-${f.id}`
    }))
    await nextTick()
    initSortable()
  } catch (e) {
    console.error('加载口味列表失败', e)
  } finally {
    loading.value = false
  }
}

// 拖拽中滚轮滚动处理
let dragging = false
let wheelHandler: ((e: WheelEvent) => void) | null = null

const initSortable = async () => {
  destroySortable()
  await nextTick()

  const el = tableRef.value?.$el?.querySelector('.el-table__body-wrapper tbody')
  if (!el) return

  sortableInstance = new Sortable(el, {
    handle: '.drag-handle-cell',
    animation: 200,
    easing: 'cubic-bezier(0.4, 0, 0.2, 1)',
    ghostClass: 'sortable-ghost',
    scroll: false,
    onStart: () => {
      dragging = true
      // 在 document 级别监听滚轮，拖拽中滚动表格容器
      wheelHandler = (e: WheelEvent) => {
        const wrapper = tableRef.value?.$el?.querySelector('.el-table__body-wrapper')
        if (!wrapper) return
        // 即使鼠标不在 wrapper 上，只要拖拽中，就滚动
        wrapper.scrollTop += e.deltaY
        e.preventDefault()
        e.stopPropagation()
      }
      document.addEventListener('wheel', wheelHandler, { passive: false, capture: true })
    },
    onEnd: () => {
      dragging = false
      removeWheelHandler()

      flavorList.value.forEach((row) => {
        if (!row._new) row._modified = true
      })
    }
  })
}

const removeWheelHandler = () => {
  if (wheelHandler) {
    document.removeEventListener('wheel', wheelHandler, { capture: true })
    wheelHandler = null
  }
}

const destroySortable = () => {
  removeWheelHandler()
  if (sortableInstance) {
    sortableInstance.destroy()
    sortableInstance = null
  }
}

const handleSelectionChange = (selection: FlavorRow[]) => {
  selectedIds.value = selection.map(s => s.id).filter((id): id is number => id != null)
}

const handleAdd = () => {
  const fakeId = `new-${Date.now()}`
  flavorList.value.push({
    name: '',
    sort: flavorList.value.length,
    _new: true,
    _modified: false,
    sortKey: fakeId
  })
}

const handleDelete = async (row: FlavorRow) => {
  if (row._new) {
    flavorList.value = flavorList.value.filter(f => f !== row)
    return
  }

  try {
    await ElMessageBox.confirm(`确定要删除口味「${row.name}」吗？`, '确认删除', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
    // 立即删除
    await deleteFlavor(row.id!)
    flavorList.value = flavorList.value.filter(f => f !== row)
    ElMessage.success('删除成功')
  } catch (e) {
    // 取消
  }
}

const handleBatchDelete = async () => {
  if (selectedIds.value.length === 0) return

  try {
    await ElMessageBox.confirm(
        `确定要删除选中的 ${selectedIds.value.length} 个口味吗？`,
        '确认批量删除',
        { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
    )
    await batchDeleteFlavors(selectedIds.value)
    ElMessage.success('批量删除成功')
    await loadFlavors()
  } catch (e) {
    // 取消
  }
}

const handleSave = async () => {
  saving.value = true
  try {
    const list = flavorList.value

    // 1. 新增口味
    const newOnes = list.filter(r => r._new && r.name.trim())
    for (const row of newOnes) {
      await addFlavor({ name: row.name.trim() })
    }

    // 2. 更新已修改名称的口味
    const modifiedOnes = list.filter(r => r.id && r._modified && r.name.trim())
    for (const row of modifiedOnes) {
      await updateFlavor({ id: row.id!, name: row.name.trim() })
    }

    // 3. 更新排序（全部重新编号）
    const sortUpdates = list
        .filter(r => r.id)
        .map((row, index) => ({ id: row.id!, sort: index }))
    if (sortUpdates.length > 0) {
      await batchSortFlavors(sortUpdates)
    }

    ElMessage.success('口味已保存')
    emit('saved')
    visible.value = false
  } catch (e) {
    // 错误由全局处理
  } finally {
    saving.value = false
  }
}

const handleClose = () => {
  destroySortable()
  visible.value = false
}
</script>

<style scoped lang="scss">
.flavor-manager {
  min-height: 200px;
}

.flavor-toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}

.drag-handle {
  cursor: grab;
  color: #999;
  transition: color 0.2s;

  &:hover {
    color: #409eff;
  }

  &:active {
    cursor: grabbing;
  }
}

.flavor-empty {
  padding: 40px 0;
}

:deep(.el-table) {
  .sortable-ghost {
    opacity: 0.5;
    background: #e6f7ff;
  }

  .drag-handle-cell {
    cursor: grab;
    user-select: none;

    &:active {
      cursor: grabbing;
    }

    .cell {
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }

  .drag-handle {
    display: inline-flex;
    align-items: center;
    color: #999;
    transition: color 0.2s;
    pointer-events: none;

    &:hover {
      color: #409eff;
    }
  }
}

:deep(.el-dialog) {
  border-radius: 12px;

  .el-dialog__header {
    background: #f5f7fa;
    padding: 16px 20px;
    margin: 0;
    border-bottom: 1px solid #e8e8e8;
  }

  .el-dialog__body {
    padding: 16px 20px;
  }

  .el-dialog__footer {
    padding: 12px 20px;
    border-top: 1px solid #e8e8e8;
  }
}
</style>