<template>
  <div class="profile-page">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card class="profile-card" shadow="never">
          <div class="profile-header">
            <div class="avatar-wrap">
              <div class="avatar-text">{{ avatarText }}</div>
            </div>
            <div class="profile-meta">
              <h3 class="profile-name">{{ userStore.userName }}</h3>
              <span class="profile-username">@{{ userStore.userInfo?.username }}</span>
              <el-tag
                  :type="roleTagType"
                  size="small"
                  class="role-tag"
              >{{ roleLabel }}</el-tag>
            </div>
          </div>
          <div class="profile-info-list">
            <div class="info-item">
              <span class="info-label">手机号</span>
              <span class="info-value">{{ userStore.userInfo?.phone || '未设置' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">性别</span>
              <span class="info-value">{{ sexLabel }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">身份证号</span>
              <span class="info-value">{{ userStore.userInfo?.idNumber || '未设置' }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card class="form-card" shadow="never">
          <el-tabs v-model="activeTab">
            <el-tab-pane label="基本信息" name="info">
              <el-form
                ref="infoFormRef"
                :model="infoForm"
                :rules="infoRules"
                label-width="100px"
                class="profile-form"
              >
                <el-form-item label="姓名" prop="name">
                  <el-input v-model="infoForm.name" placeholder="请输入姓名" maxlength="20" />
                </el-form-item>
                <el-form-item label="手机号" prop="phone">
                  <el-input v-model="infoForm.phone" placeholder="请输入手机号" maxlength="11" />
                </el-form-item>
                <el-form-item label="性别" prop="sex">
                  <el-radio-group v-model="infoForm.sex">
                    <el-radio value="1">男</el-radio>
                    <el-radio value="2">女</el-radio>
                  </el-radio-group>
                </el-form-item>
                <el-form-item label="身份证号" prop="idNumber">
                  <el-input v-model="infoForm.idNumber" placeholder="请输入身份证号" maxlength="18" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="handleUpdateInfo" :loading="infoLoading">保存修改</el-button>
                  <el-button @click="resetInfoForm">重置</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="修改密码" name="password">
              <el-form
                ref="pwdFormRef"
                :model="pwdForm"
                :rules="pwdRules"
                label-width="100px"
                class="profile-form"
              >
                <el-form-item label="旧密码" prop="oldPassword">
                  <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入旧密码" show-password />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码" show-password />
                </el-form-item>
                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="handleChangePassword" :loading="pwdLoading">修改密码</el-button>
                  <el-button @click="resetPwdForm">重置</el-button>
                </el-form-item>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getUserInfoApi, updateProfileApi, changePasswordApi } from '@/api/authApi'

const userStore = useUserStore()

const activeTab = ref('info')
const infoFormRef = ref<FormInstance>()
const pwdFormRef = ref<FormInstance>()
const infoLoading = ref(false)
const pwdLoading = ref(false)

const avatarText = computed(() => {
  const name = userStore.userName
  return name && name !== '未登录' ? name.charAt(0) : '?'
})

const sexLabel = computed(() => {
  const sex = userStore.userInfo?.sex
  if (sex === '1') return '男'
  if (sex === '2') return '女'
  return '未设置'
})

const roleLabel = computed(() => {
  const r = userStore.role
  if (r === 0) return '超级管理员'
  if (r === 1) return '管理员'
  if (r === 2) return '普通员工'
  return '未知'
})

const roleTagType = computed(() => {
  const r = userStore.role
  if (r === 0) return 'danger'
  if (r === 1) return 'warning'
  return 'info'
})

const infoForm = ref({
  name: '',
  phone: '',
  sex: '1',
  idNumber: ''
})

const pwdForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const infoRules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  idNumber: [
    { pattern: /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/, message: '请输入正确的身份证号', trigger: 'blur' }
  ]
}

const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== pwdForm.value.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const loadUserInfo = async () => {
  try {
    const res = await getUserInfoApi()
    if (res.data?.code === 200 && res.data?.data) {
      const data = res.data.data
      userStore.setUserInfo({
        id: data.id,
        username: data.username,
        name: data.name,
        phone: data.phone || '',
        sex: data.sex || '1',
        idNumber: data.idNumber || '',
        role: data.role ?? 1
      })
      infoForm.value = {
        name: data.name || '',
        phone: data.phone || '',
        sex: data.sex || '1',
        idNumber: data.idNumber || ''
      }
    }
  } catch {
    console.warn('获取用户信息失败')
  }
}

const handleUpdateInfo = async () => {
  if (!infoFormRef.value) return
  await infoFormRef.value.validate(async (valid) => {
    if (!valid) return
    infoLoading.value = true
    try {
      const res = await updateProfileApi(infoForm.value)
      if (res.data?.code === 200) {
        ElMessage.success('个人信息修改成功')
        await loadUserInfo()
      } else {
        ElMessage.error(res.data?.msg || '修改失败')
      }
    } catch {
      ElMessage.error('修改失败，请稍后重试')
    } finally {
      infoLoading.value = false
    }
  })
}

const handleChangePassword = async () => {
  if (!pwdFormRef.value) return
  await pwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    pwdLoading.value = true
    try {
      const res = await changePasswordApi({
        oldPassword: pwdForm.value.oldPassword,
        newPassword: pwdForm.value.newPassword
      })
      if (res.data?.code === 200) {
        ElMessage.success('密码修改成功，请重新登录')
        userStore.logout()
        window.location.href = '/login'
      } else {
        ElMessage.error(res.data?.msg || '修改失败')
      }
    } catch {
      ElMessage.error('修改失败，请稍后重试')
    } finally {
      pwdLoading.value = false
    }
  })
}

const resetInfoForm = () => {
  infoForm.value = {
    name: userStore.userInfo?.name || '',
    phone: userStore.userInfo?.phone || '',
    sex: userStore.userInfo?.sex || '1',
    idNumber: userStore.userInfo?.idNumber || ''
  }
  infoFormRef.value?.clearValidate()
}

const resetPwdForm = () => {
  pwdForm.value = {
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  }
  pwdFormRef.value?.clearValidate()
}

onMounted(() => {
  loadUserInfo()
})
</script>

<style scoped lang="scss">
.profile-page {
  padding: 0;
}

.profile-card {
  border-radius: 12px;

  .profile-header {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 30px 0 20px;
  }

  .avatar-wrap {
    width: 80px;
    height: 80px;
    border-radius: 50%;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 16px;
  }

  .avatar-text {
    font-size: 36px;
    font-weight: 600;
    color: #fff;
  }

  .profile-meta {
    text-align: center;
  }

  .profile-name {
    font-size: 20px;
    font-weight: 600;
    color: #333;
    margin: 0 0 4px;
  }

  .profile-username {
  font-size: 14px;
  color: #909399;
}

.role-tag {
  margin-top: 8px;
}

.profile-info-list {
    margin-top: 20px;
    border-top: 1px solid #f0f0f0;
    padding-top: 16px;
  }

  .info-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 0;
    border-bottom: 1px solid #f5f5f5;

    &:last-child {
      border-bottom: none;
    }
  }

  .info-label {
    font-size: 14px;
    color: #999;
  }

  .info-value {
    font-size: 14px;
    color: #333;
  }
}

.form-card {
  border-radius: 12px;

  .profile-form {
    max-width: 500px;
    padding-top: 20px;
  }
}
</style>
