import { ElMessage, ElMessageBox } from 'element-plus'

export interface ActionConfig {
  deleteApi?: (id: number) => Promise<any>
  toggleStatusApi?: (id: number, status: number) => Promise<any>
  customActions?: Record<string, Function>
}

export function useActions(config: ActionConfig) {
  const handleDelete = async (id: number, name: string) => {
    if (!config.deleteApi) return

    try {
      await ElMessageBox.confirm(`确定要删除「${name}」吗？`, '删除确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })

      await config.deleteApi(id)
      ElMessage.success('删除成功')
      return true
    } catch (error) {
      if (error !== 'cancel') {
        ElMessage.error('删除失败')
        console.error(error)
      }
      return false
    }
  }

  const handleToggleStatus = async (id: number, currentStatus: number, name: string) => {
    if (!config.toggleStatusApi) return

    const newStatus = currentStatus === 1 ? 0 : 1
    const statusText = newStatus === 1 ? '启用' : '禁用'

    try {
      await ElMessageBox.confirm(
          `确定要${statusText}「${name}」吗？`,
          `${statusText}确认`,
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
      )

      await config.toggleStatusApi(id, newStatus)
      ElMessage.success(`${statusText}成功`)
      return true
    } catch (error) {
      if (error !== 'cancel') {
        ElMessage.error(`${statusText}失败`)
        console.error(error)
      }
      return false
    }
  }

  return {
    handleDelete,
    handleToggleStatus,
    ...config.customActions
  }
}
