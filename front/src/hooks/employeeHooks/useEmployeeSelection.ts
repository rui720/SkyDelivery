// composables/employee/useEmployeeSelection.ts
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteEmployee } from '@/api/employeeApi.ts'

export function useEmployeeSelection(onSuccess: () => void) {
    const selectedIds = ref<number[]>([])
    const selectedCount = computed(() => selectedIds.value.length)

    const updateSelection = (ids: number[]) => {
        selectedIds.value = ids
    }

    const clearSelection = () => {
        selectedIds.value = []
    }

    const handleBatchDelete = async () => {
        if (selectedIds.value.length === 0) {
            ElMessage.warning('请先选择要删除的员工')
            return
        }

        try {
            await ElMessageBox.confirm(
                `确定要删除选中的 ${selectedIds.value.length} 名员工吗？`,
                '批量删除确认',
                {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }
            )

            await Promise.all(selectedIds.value.map(id => deleteEmployee(id)))

            ElMessage.success('批量删除成功')
            clearSelection()
            onSuccess()
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error('批量删除失败')
                console.error(error)
            }
        }
    }

    return {
        selectedIds,
        selectedCount,
        updateSelection,
        clearSelection,
        handleBatchDelete
    }
}