import { ElMessageBox, ElMessage } from 'element-plus'
import { deleteSetmeal, toggleSetmealStatus } from '@/api/setmealApi'

export function useSetmealActions(onSuccess: () => void) {
    const handleDelete = async (id: number, name: string) => {
        try {
            await ElMessageBox.confirm(`确定要删除套餐「${name}」吗？`, '删除确认', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })

            await deleteSetmeal(id)
            ElMessage.success('删除成功')
            onSuccess()
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error('删除失败')
                console.error(error)
            }
        }
    }

    const handleToggleStatus = async (id: number, currentStatus: number) => {
        const newStatus = currentStatus === 1 ? 0 : 1
        const statusText = newStatus === 1 ? '起售' : '停售'

        try {
            await ElMessageBox.confirm(`确定要${statusText}该套餐吗？`, `${statusText}确认`, {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })

            await toggleSetmealStatus(id, newStatus)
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