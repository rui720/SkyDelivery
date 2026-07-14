// composables/employee/index.ts
import { useEmployeeList } from './useEmployeeList'
import { useEmployeeForm } from './useEmployeeForm'
import { useEmployeeActions } from './useEmployeeActions'
import { useEmployeeSelection } from './useEmployeeSelection'
import type { FormInstance } from 'element-plus'

export function useEmployee() {
    // 列表模块
    const listModule = useEmployeeList()

    // 表单模块（依赖刷新回调）
    const formModule = useEmployeeForm(listModule.refresh)

    // 操作模块（依赖刷新回调）
    const actionsModule = useEmployeeActions(listModule.refresh)

    // 选择模块（依赖刷新回调）
    const selectionModule = useEmployeeSelection(listModule.refresh)

    // 包装提交方法，供主页面直接调用
    const handleSubmit = async (formRef: FormInstance | undefined) => {
        await formModule.submit(formRef)
    }

    return {
        // 列表相关
        searchForm: listModule.searchForm,
        pagination: listModule.pagination,
        employeeList: listModule.employeeList,
        loading: listModule.loading,
        handleSearch: listModule.handleSearch,
        handleReset: listModule.handleReset,
        handlePageChange: listModule.handlePageChange,
        handleSizeChange: listModule.handleSizeChange,
        refresh: listModule.refresh,

        // 表单相关
        dialogVisible: formModule.dialogVisible,
        dialogTitle: formModule.dialogTitle,
        isEdit: formModule.isEdit,
        submitLoading: formModule.submitLoading,
        formData: formModule.formData,
        formRules: formModule.formRules,
        openAdd: formModule.openAdd,
        openEdit: formModule.openEdit,
        closeDialog: formModule.closeDialog,
        handleSubmit,  // ✅ 添加这一行

        // 操作相关
        handleDelete: actionsModule.handleDelete,
        handleResetPassword: actionsModule.handleResetPassword,
        handleToggleStatus: actionsModule.handleToggleStatus,

        // 选择相关
        selectedCount: selectionModule.selectedCount,
        updateSelection: selectionModule.updateSelection,
        clearSelection: selectionModule.clearSelection,
        handleBatchDelete: selectionModule.handleBatchDelete
    }
}