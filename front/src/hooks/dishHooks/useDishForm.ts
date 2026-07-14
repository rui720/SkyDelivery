import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { DishDetail, DishFormData } from '@/types/dishType.ts'
import { getDishDetail, addDish, updateDish } from '@/api/dishApi.ts'

export function useDishForm(onSuccess: () => void) {
    const dialogVisible = ref(false)
    const dialogTitle = ref('新增菜品')
    const isEdit = ref(false)
    const submitLoading = ref(false)

    const formData = reactive<DishFormData>({
        name: '',
        categoryId: undefined as any,
        price: 0,
        image: '',
        description: '',
        status: 1,
        flavors: []
    })

    const formRules: FormRules = {
        name: [
            { required: true, message: '请输入菜品名称', trigger: 'blur' },
            { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
        ],
        categoryId: [
            { required: true, message: '请选择分类', trigger: 'change' }
        ],
        price: [
            { required: true, message: '请输入价格', trigger: 'blur' },
            { type: 'number', min: 0.01, message: '价格必须大于0', trigger: 'blur' }
        ],
        image: [
            { required: true, message: '请上传菜品图片', trigger: 'change' }
        ]
    }

    const resetForm = () => {
        Object.assign(formData, {
            id: undefined,
            name: '',
            categoryId: undefined,
            price: 0,
            image: '',
            description: '',
            status: 1,
            flavors: []
        })
    }

    const openAdd = () => {
        dialogTitle.value = '新增菜品'
        isEdit.value = false
        resetForm()
        dialogVisible.value = true
    }

    const openEdit = async (id: number) => {
        dialogTitle.value = '编辑菜品'
        isEdit.value = true

        try {
            const res = await getDishDetail(id)
            const detail = res.data.data as DishDetail

            // 将签名 URL 转回相对路径，避免回传时存入数据库
            let image = detail.image || ''
            if (image.startsWith('http')) {
                try {
                    image = new URL(image).pathname.replace(/^\//, '')
                } catch { /* 保留原值 */ }
            }

            Object.assign(formData, {
                id: detail.id,
                name: detail.name,
                categoryId: detail.categoryId,
                price: detail.price,
                image,
                description: detail.description || '',
                status: detail.status,
                flavors: detail.flavors || []
            })

            dialogVisible.value = true
        } catch (error) {
            ElMessage.error('获取菜品详情失败')
            console.error(error)
        }
    }

    const submit = async (formRef: FormInstance | undefined) => {
        if (!formRef) return

        try {
            await formRef.validate()

            submitLoading.value = true

            if (isEdit.value) {
                await updateDish(formData)
                ElMessage.success('编辑成功')
            } else {
                await addDish(formData)
                ElMessage.success('新增成功')
            }

            dialogVisible.value = false
            onSuccess()
        } catch (error: any) {
            // 处理 Element Plus 表单验证错误（格式：{field: [{message: '...'}]}）
            if (error && typeof error === 'object' && !error.response) {
                const firstField = Object.values(error as Record<string, any>)[0]
                const firstMsg = Array.isArray(firstField) ? firstField[0]?.message : undefined
                if (firstMsg) {
                    ElMessage.error(firstMsg)
                } else {
                    ElMessage.error(isEdit.value ? '编辑失败' : '新增失败')
                }
            } else if (error?.response?.data?.msg) {
                // 后端返回的业务错误
                ElMessage.error(error.response.data.msg)
            } else if (error?.message) {
                // 普通错误
                ElMessage.error(error.message)
            } else {
                ElMessage.error(isEdit.value ? '编辑失败' : '新增失败')
            }
            console.error('[DishForm] 提交失败:', error?.response?.data || error)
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
        formRules,
        openAdd,
        openEdit,
        submit,
        closeDialog
    }
}