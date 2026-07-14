import axios from 'axios'
import type { AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

const service: AxiosInstance = axios.create({
    baseURL: '',
    timeout: 10000
})

let isRefreshing = false
let pendingRequests: Array<(token: string) => void> = []

service.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
        const token = localStorage.getItem('token')
        if (token) {
            config.headers['Authorization'] = `Bearer ${token}`
        }
        return config
    },
    (error) => {
        return Promise.reject(error)
    }
)

service.interceptors.response.use(
    (response: AxiosResponse) => {
        const res = response.data

        if (res.code && res.code !== 200 && res.code !== 1) {
            if (res.code === 401) {
                handleUnauthorized()
                return Promise.reject(new Error(res.msg || '未登录'))
            }

            if (res.code === 403) {
                ElMessage.error(res.msg || '没有权限')
                return Promise.reject(new Error(res.msg || '没有权限'))
            }

            ElMessage.error(res.msg || '请求失败')
            return Promise.reject(new Error(res.msg || 'Error'))
        }

        if (res.data && res.data.token) {
            localStorage.setItem('token', res.data.token)
        }

        return response
    },
    (error) => {
        if (error.response) {
            const status = error.response.status
            const data = error.response.data

            switch (status) {
                case 401:
                    handleUnauthorized()
                    break
                case 403:
                    ElMessage.error(data?.msg || '没有权限访问')
                    break
                case 500:
                    ElMessage.error(data?.msg || '服务器内部错误')
                    break
                default:
                    ElMessage.error(data?.msg || `请求失败(${status})`)
            }
        } else if (error.code === 'ECONNABORTED') {
            ElMessage.error('请求超时，请稍后重试')
        } else {
            ElMessage.error('网络连接异常，请检查网络')
        }

        return Promise.reject(error)
    }
)

function handleUnauthorized() {
    if (isRefreshing) return

    isRefreshing = true
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')

    ElMessage({
        type: 'warning',
        message: '登录已过期，请重新登录',
        duration: 2000,
        onClose: () => {
            const currentPath = window.location.hash.replace('#', '') || '/'
            if (currentPath !== '/login') {
                window.location.href = '/#/login'
            }
        }
    })

    setTimeout(() => {
        isRefreshing = false
    }, 2000)
}

export default service
