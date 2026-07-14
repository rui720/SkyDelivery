import { useSetmealList } from './useSetmealList'
import { useSetmealForm } from './useSetmealForm'
import { useSetmealActions } from './useSetmealActions'
import type { FormInstance } from 'element-plus'

export function useSetmeal() {
    const listModule = useSetmealList()
    const formModule = useSetmealForm(listModule.refresh)
    const actionsModule = useSetmealActions(listModule.refresh)

    const handleSubmit = async (formRef: FormInstance | undefined) => {
        await formModule.submit(formRef)
    }

    return {
        searchForm: listModule.searchForm,
        pagination: listModule.pagination,
        setmealList: listModule.setmealList,
        loading: listModule.loading,
        handleSearch: listModule.handleSearch,
        handleReset: listModule.handleReset,
        handlePageChange: listModule.handlePageChange,
        handleSizeChange: listModule.handleSizeChange,
        refresh: listModule.refresh,

        dialogVisible: formModule.dialogVisible,
        dialogTitle: formModule.dialogTitle,
        isEdit: formModule.isEdit,
        submitLoading: formModule.submitLoading,
        formData: formModule.formData,
        rules: formModule.rules,
        openAdd: formModule.openAdd,
        openEdit: formModule.openEdit,
        closeDialog: formModule.closeDialog,
        handleSubmit,

        handleDelete: actionsModule.handleDelete,
        handleToggleStatus: actionsModule.handleToggleStatus
    }
}
