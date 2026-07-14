import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { SetmealFormData } from '@/types/setmealType.ts'
import { addSetmeal, updateSetmeal, getSetmealDetail } from '@/api/setmealApi.ts'

export function useSetmealForm(onSuccess: () => void) {
    const dialogVisible = ref(false)
    const dialogTitle = ref('新增套餐')
    const isEdit = ref(false)
    const submitLoading = ref(false)

    const formData = reactive<SetmealFormData>({
        name: '',
        categoryId: undefined as any,
        price: 0,
        image: '',
        description: '',
        status: 1,
        setmealDishes: [],
        discount: 0
    })

    const rules: FormRules = {
        name: [
            { required: true, message: '请输入套餐名称', trigger: 'blur' },
            { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
        ],
        categoryId: [
            { required: true, message: '请选择分类', trigger: 'change' }
        ],
        image: [
            { required: true, message: '请上传套餐图片', trigger: 'change' }
        ],
        price: [
            { required: true, message: '请输入价格', trigger: 'blur' }
        ]
    }

    // 追踪新上传的图片路径，用于取消时清理 OSS
    let pendingImageCleanup: string | null = null
    // 编辑模式下，记录数据库中原始的图片路径（用于区分"新上传"和"原有图"）
    let originalImage: string | null = null

    // 监听 image 变化：一旦设为相对路径（新上传），记入待清理列表
    // 若 image 被清空（用户点了删除），清除待清理记录（已由 ImagePicker handleDelete 直接删除）
    watch(() => formData.image, (newVal) => {
        if (newVal && !newVal.startsWith('http://') && !newVal.startsWith('https://')) {
            // 只有非原始图片的路径才视为新上传（避免编辑时原始图片被误清理）
            if (newVal !== originalImage) {
                pendingImageCleanup = newVal
            }
        } else if (!newVal) {
            pendingImageCleanup = null
        }
    })

    const resetForm = () => {
        formData.id = undefined
        formData.name = ''
        formData.categoryId = undefined
        formData.price = 0
        formData.image = ''
        formData.description = ''
        formData.status = 1
        formData.setmealDishes = []
        formData.discount = undefined
        originalImage = null
    }

    const openAdd = () => {
        pendingImageCleanup = null
        originalImage = null
        dialogTitle.value = '新增套餐'
        isEdit.value = false
        resetForm()
        dialogVisible.value = true
    }

    const openEdit = async (id: number) => {
        pendingImageCleanup = null
        originalImage = null
        dialogTitle.value = '编辑套餐'
        isEdit.value = true

        try {
            const res = await getSetmealDetail(id)
            const data = res.data.data
            // 将签名 URL 转回相对路径，避免回传时存入数据库
            if (data.image && data.image.startsWith('http')) {
                try {
                    data.image = new URL(data.image).pathname.replace(/^\//, '')
                } catch { /* 保留原值 */ }
            }
            // 在 Object.assign 之前记录原始图片，这样 watch 不会被触发
            originalImage = data.image || null
            Object.assign(formData, data)
            dialogVisible.value = true
        } catch (error) {
            ElMessage.error('获取套餐详情失败')
            console.error(error)
        }
    }

    const submit = async (formRef: FormInstance | undefined) => {
        if (!formRef) return

        try {
            await formRef.validate()

            // 计算最终价格
            const totalPrice = formData.setmealDishes?.reduce((total, dish) => {
                const dishPrice = dish.price || 0
                const copies = dish.copies || 1
                return total + (dishPrice * copies)
            }, 0) || 0

            const discount = formData.discount || 0
            const finalPrice = Math.max(totalPrice - discount, 0)

            // 设置计算出的价格
            const submitData = {
                ...formData,
                price: finalPrice
            }

            submitLoading.value = true

            if (isEdit.value) {
                await updateSetmeal(submitData)
                // 提交成功 → 新图片已写入数据库，不需要在 closeDialog 中清理
                pendingImageCleanup = null
                ElMessage.success('编辑成功')
            } else {
                await addSetmeal(submitData)
                // 新增成功 → 新图片已写入数据库，不需要清理
                pendingImageCleanup = null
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
        // 清理本次打开期间新上传的图片（取消时不应该留下孤儿文件）
        if (pendingImageCleanup) {
            const keyToDelete = pendingImageCleanup
            pendingImageCleanup = null
            import('@/utils/request').then(({ default: request }) => {
                request.delete('/api/common/image?key=' + encodeURIComponent(keyToDelete)).catch(() => {})
            })
        }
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