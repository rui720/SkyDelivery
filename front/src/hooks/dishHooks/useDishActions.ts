import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteDish, toggleDishStatus } from '@/api/dishApi.ts'

export function useDishActions(onSuccess: () => void) {
    const handleDelete = async (id: number, name: string) => {
        try {
            await ElMessageBox.confirm(`确定要删除菜品「${name}」吗？`, '删除确认', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })

            await deleteDish(id)
            ElMessage.success('删除成功')
            onSuccess()
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error('删除失败')
                console.error(error)
            }
        }
    }

    const handleToggleStatus = async (id: number, currentStatus: number, name: string) => {
        const newStatus = currentStatus === 1 ? 0 : 1
        const statusText = newStatus === 1 ? '起售' : '停售'

        try {
            await ElMessageBox.confirm(
                `确定要${statusText}菜品「${name}」吗？`,
                `${statusText}确认`,
                {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }
            )

            await toggleDishStatus(id, newStatus)
            ElMessage.success(`${statusText}成功`)
            onSuccess()
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error(`${statusText}失败`)
                console.error(error)
            }
        }
    }

    return {
        handleDelete,
        handleToggleStatus
    }
}
