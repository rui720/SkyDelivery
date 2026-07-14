import { useCategoryList } from './useCategoryList'
import { useCategoryForm } from './useCategoryForm'
import { useCategoryActions } from './useCategoryActions'
import type { FormInstance } from 'element-plus'

export function useCategory() {
    const listModule = useCategoryList()
    const formModule = useCategoryForm(listModule.refresh)
    const actionsModule = useCategoryActions(listModule.refresh)

    const handleSubmit = async (formRef: FormInstance | undefined) => {
        await formModule.submit(formRef)
    }

    return {
        searchForm: listModule.searchForm,
        pagination: listModule.pagination,
        categoryList: listModule.categoryList,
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
