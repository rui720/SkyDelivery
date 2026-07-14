import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { CategoryFormData } from '@/types/categoryType.ts'
import { addCategory, updateCategory, getCategoryDetail } from '@/api/categoryApi.ts'

export function useCategoryForm(onSuccess: () => void) {
    const dialogVisible = ref(false)
    const dialogTitle = ref('新增分类')
    const isEdit = ref(false)
    const submitLoading = ref(false)

    const formData = reactive<CategoryFormData>({
        name: '',
        type: 1,
        sort: 0,
        status: 1
    })

    const rules: FormRules = {
        name: [
            { required: true, message: '请输入分类名称', trigger: 'blur' },
            { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
        ],
        type: [
            { required: true, message: '请选择分类类型', trigger: 'change' }
        ]
    }

    const resetForm = () => {
        formData.id = undefined
        formData.name = ''
        formData.type = 1
        formData.sort = 0
        formData.status = 1
    }

    const openAdd = () => {
        dialogTitle.value = '新增分类'
        isEdit.value = false
        resetForm()
        dialogVisible.value = true
    }

    const openEdit = async (id: number) => {
        dialogTitle.value = '编辑分类'
        isEdit.value = true

        try {
            const res = await getCategoryDetail(id)
            Object.assign(formData, res.data.data)
            dialogVisible.value = true
        } catch (error) {
            ElMessage.error('获取分类详情失败')
            console.error(error)
        }
    }

    const submit = async (formRef: FormInstance | undefined) => {
        if (!formRef) return

        try {
            await formRef.validate()
            submitLoading.value = true

            if (isEdit.value) {
                await updateCategory(formData)
                ElMessage.success('编辑成功')
            } else {
                await addCategory(formData)
                ElMessage.success('新增成功')
            }

            dialogVisible.value = false
            onSuccess()
        } catch (error) {
            ElMessage.error(isEdit.value ? '编辑失败' : '新增失败')
            console.error(error)
        } finally {
            submitLoading.value = false
        }
    }

    const closeDialog = () => {
        dialogVisible.value = false
        resetForm()
    }

    return {
        dialogVisible,
        dialogTitle,
        isEdit,
        submitLoading,
        formData,
        rules,
        openAdd,
        openEdit,
        submit,
        closeDialog
    }
}
