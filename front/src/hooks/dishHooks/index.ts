import { useDishList } from './useDishList'
import { useDishForm } from './useDishForm'
import { useDishActions } from './useDishActions'
import type { FormInstance } from 'element-plus'

export function useDish() {
    const listModule = useDishList()
    const formModule = useDishForm(listModule.refresh)
    const actionsModule = useDishActions(listModule.refresh)

    const handleSubmit = async (formRef: FormInstance | undefined) => {
        await formModule.submit(formRef)
    }

    return {
        searchForm: listModule.searchForm,
        pagination: listModule.pagination,
        dishList: listModule.dishList,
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
        formRules: formModule.formRules,
        openAdd: formModule.openAdd,
        openEdit: formModule.openEdit,
        closeDialog: formModule.closeDialog,
        handleSubmit,

        handleDelete: actionsModule.handleDelete,
        handleToggleStatus: actionsModule.handleToggleStatus
    }
}
