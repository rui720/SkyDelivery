// composables/employee/useEmployeeActions.ts
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteEmployee, resetEmployeePassword, toggleEmployeeStatus } from '@/api/employeeApi.ts'

export function useEmployeeActions(onSuccess: () => void) {
    /**
     * 删除员工
     */
    const handleDelete = async (id: number, name: string) => {
        try {
            await ElMessageBox.confirm(`确定要删除员工「${name}」吗？`, '删除确认', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            })

            await deleteEmployee(id)
            ElMessage.success('删除成功')
            onSuccess()
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error('删除失败')
                console.error(error)
            }
        }
    }

    /**
     * 重置密码
     */
    const handleResetPassword = async (id: number, name: string) => {
        try {
            const { value: newPassword } = await ElMessageBox.prompt(
                `请输入「${name}」的新密码`,
                '重置密码',
                {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    inputPattern: /^.{6,20}$/,
                    inputErrorMessage: '密码长度6-20位'
                }
            )

            if (newPassword) {
                await resetEmployeePassword(id, newPassword)
                ElMessage.success('密码重置成功')
            }
        } catch (error) {
            if (error !== 'cancel') {
                ElMessage.error('密码重置失败')
                console.error(error)
            }
        }
    }

    /**
     * 切换状态
     */
    const handleToggleStatus = async (id: number, currentStatus: number, name: string) => {
        const newStatus = currentStatus === 1 ? 0 : 1
        const statusText = newStatus === 1 ? '启用' : '禁用'

        try {
            await ElMessageBox.confirm(
                `确定要${statusText}员工「${name}」吗？`,
                `${statusText}确认`,
                {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }
            )

            await toggleEmployeeStatus(id, newStatus)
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
        handleResetPassword,
        handleToggleStatus
    }
}