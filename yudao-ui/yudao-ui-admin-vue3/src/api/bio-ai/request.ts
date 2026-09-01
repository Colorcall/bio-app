/**
 * Bio AI 专用请求实例
 * 
 * 使用相对路径，通过vite代理转发到Python后端
 */

import axios, { AxiosInstance, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { getAccessToken, getTenantId } from '@/utils/auth'

// 创建axios实例 - 使用相对路径以便通过vite代理
const bioAiRequest: AxiosInstance = axios.create({
  baseURL: '', // 空baseURL，使用相对路径
  timeout: 60000, // AI请求可能较长
  withCredentials: false
})

// 请求拦截器
bioAiRequest.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    config.headers = config.headers || {}
    // 添加token
    const token = getAccessToken()
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    
    // 添加租户ID
    const tenantId = getTenantId() || '1'
    const tenantIdStr = String(tenantId)
    config.headers['tenant-id'] = tenantIdStr
    config.headers['tenant_id'] = tenantIdStr
    
    return config
  },
  (error) => {
    console.error('Bio AI Request Error:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
bioAiRequest.interceptors.response.use(
  (response: AxiosResponse) => {
    // 对于blob类型响应，直接返回data（即Blob对象）
    if (response.config.responseType === 'blob') {
      return response.data
    }
    return response.data
  },
  async (error) => {
    console.error('Bio AI Response Error:', error)
    // 处理blob类型的错误响应
    if (error.response?.config?.responseType === 'blob' && error.response?.data instanceof Blob) {
      try {
        const text = await error.response.data.text()
        const json = JSON.parse(text)
        ElMessage.error(json.msg || json.detail || '请求失败')
      } catch {
        ElMessage.error('请求失败')
      }
    } else {
      const message = error.response?.data?.msg || error.response?.data?.detail || error.message || '请求失败'
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

// 封装常用请求方法
export const bioAiHttp = {
  get: <T = any>(url: string, params?: any, config?: any): Promise<T> => {
    return bioAiRequest.get(url, { params, ...config })
  },
  
  post: <T = any>(url: string, data?: any, config?: any): Promise<T> => {
    return bioAiRequest.post(url, data, config)
  },
  
  put: <T = any>(url: string, data?: any, config?: any): Promise<T> => {
    return bioAiRequest.put(url, data, config)
  },
  
  delete: <T = any>(url: string, params?: any, config?: any): Promise<T> => {
    return bioAiRequest.delete(url, { params, ...config })
  }
}

export default bioAiRequest
