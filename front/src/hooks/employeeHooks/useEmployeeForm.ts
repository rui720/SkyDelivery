// composables/employee/useEmployeeForm.ts
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { EmployeeDetail, EmployeeFormData } from '@/types/employeeType.ts'
import { getEmployeeDetail, addEmployee, updateEmployee } from '@/api/employeeApi.ts'

export function useEmployeeForm(onSuccess: () => void) {
    // ========== 弹窗状态 ==========
    const dialogVisible = ref(false)
    const dialogTitle = ref('新增员工')
    const isEdit = ref(false)
    const submitLoading = ref(false)

    // ========== 表单数据 ==========
    const formData = reactive<EmployeeFormData>({
        name: '',
        username: '',
        password: '',
        phone: '',
        sex: '男',
        idNumber: '',
        status: 1,
        role: 2
    })

    // ========== 表单校验规则 ==========
    const formRules: FormRules = {
        name: [
            { required: true, message: '请输入姓名', trigger: 'blur' },
            { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
        ],
        username: [
            { required: true, message: '请输入用户名', trigger: 'blur' },
            { pattern: /^[a-zA-Z0-9_]{4,16}$/, message: '4-16位字母数字下划线', trigger: 'blur' }
        ],
        phone: [
            { required: true, message: '请输入手机号', trigger: 'blur' },
            { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
        ],
        sex: [
            { required: true, message: '请选择性别', trigger: 'change' }
        ]
    }

    // ========== 方法 ==========

    const resetForm = () => {
        Object.assign(formData, {
            id: undefined,
            name: '',
            username: '',
            password: '',
            phone: '',
            sex: '男',
            idNumber: '',
            status: 1,
            role: 2
        })
    }

    const openAdd = () => {
        dialogTitle.value = '新增员工'
        isEdit.value = false
        resetForm()
        dialogVisible.value = true
    }

    const openEdit = async (id: number) => {
        dialogTitle.value = '编辑员工'
        isEdit.value = true

        try {
            const res = await getEmployeeDetail(id)
            const detail = res.data.data as EmployeeDetail

            Object.assign(formData, {
                id: detail.id,
                name: detail.name,
                username: detail.username,
                password: '',
                phone: detail.phone,
                sex: detail.sex,
                idNumber: detail.idNumber || '',
                status: detail.status,
                role: detail.role ?? 1
            })

            dialogVisible.value = true
        } catch (error) {
            ElMessage.error('获取员工详情失败')
            console.error(error)
        }
    }

    const submit = async (formRef: FormInstance | undefined) => {
        if (!formRef) return

        try {
            await formRef.validate()

            submitLoading.value = true

            const submitData = { ...formData }

            if (isEdit.value && !submitData.password) {
                delete submitData.password
            }

            if (isEdit.value && formData.id) {
                await updateEmployee(submitData)
                ElMessage.success('编辑成功')
            } else {
                await addEmployee(submitData)
                ElMessage.success('新增成功')
            }

            dialogVisible.value = false
            onSuccess()
        } catch (error) {
            if (error !== false) {
                ElMessage.error(isEdit.value ? '编辑失败' : '新增失败')
            }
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
        formRules,
        openAdd,
        openEdit,
        submit,
        closeDialog
    }
}