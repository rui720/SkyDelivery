import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

export interface FormConfig<T> {
  initialData: T
  addApi?: (data: T) => Promise<any>
  updateApi?: (data: T) => Promise<any>
  getDetailApi?: (id: number) => Promise<any>
  rules?: FormRules
}

export function useForm<T extends Record<string, any>>(config: FormConfig<T>) {
  const dialogVisible = ref(false)
  const dialogTitle = ref('新增')
  const isEdit = ref(false)
  const submitLoading = ref(false)
  const formData = reactive<T>({ ...config.initialData } as T)

  const resetForm = () => {
    Object.keys(config.initialData).forEach(key => {
      formData[key] = config.initialData[key]
    })
  }

  const openAdd = () => {
    dialogTitle.value = '新增'
    isEdit.value = false
    resetForm()
    dialogVisible.value = true
  }

  const openEdit = async (id: number) => {
    dialogTitle.value = '编辑'
    isEdit.value = true

    if (config.getDetailApi) {
      try {
        const res = await config.getDetailApi(id)
        Object.keys(res.data).forEach(key => {
          if (key in formData) {
            formData[key] = res.data[key]
          }
        })
        dialogVisible.value = true
      } catch (error) {
        ElMessage.error('获取详情失败')
        console.error(error)
      }
    } else {
      dialogVisible.value = true
    }
  }

  const submit = async (formRef: FormInstance | undefined) => {
    if (!formRef) return

    try {
      await formRef.validate()
      submitLoading.value = true

      if (isEdit.value && config.updateApi) {
        await config.updateApi(formData)
        ElMessage.success('编辑成功')
      } else if (!isEdit.value && config.addApi) {
        await config.addApi(formData)
        ElMessage.success('新增成功')
      }

      dialogVisible.value = false
      return true
    } catch (error) {
      ElMessage.error(isEdit.value ? '编辑失败' : '新增失败')
      console.error(error)
      return false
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
    openAdd,
    openEdit,
    submit,
    closeDialog
  }
}
