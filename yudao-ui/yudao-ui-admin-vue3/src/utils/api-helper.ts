/**
 * API Response Helper Utilities
 *
 * Standardized response handling and error boundaries for API calls
 */

import { ElMessage } from 'element-plus'
import type { CommonResult } from '@/api/bio-ai/types'

export interface ApiResponseOptions {
  showSuccessMessage?: boolean
  showErrorMessage?: boolean
  successMessage?: string
  errorMessage?: string
  silent?: boolean
}

/**
 * Standardized API response handler
 */
export function handleApiResponse<T>(
  response: CommonResult<T>,
  options: ApiResponseOptions = {}
): T | null {
  const {
    showSuccessMessage = false,
    showErrorMessage = true,
    successMessage,
    errorMessage,
    silent = false
  } = options

  if (response.code === 0) {
    if (showSuccessMessage && !silent) {
      ElMessage.success(successMessage || response.msg || '操作成功')
    }
    return response.data
  } else {
    if (showErrorMessage && !silent) {
      ElMessage.error(errorMessage || response.msg || '操作失败')
    }
    return null
  }
}

/**
 * Safe API wrapper with error boundary
 */
export async function safeApiCall<T>(
  apiCall: () => Promise<CommonResult<T>>,
  options: ApiResponseOptions = {}
): Promise<{ data: T | null; error: Error | null; success: boolean }> {
  try {
    const response = await apiCall()
    const data = handleApiResponse(response, options)
    return {
      data,
      error: null,
      success: response.code === 0
    }
  } catch (error) {
    const err = error as Error
    if (!options.silent && options.showErrorMessage !== false) {
      ElMessage.error(options.errorMessage || err.message || '网络请求失败')
    }
    return {
      data: null,
      error: err,
      success: false
    }
  }
}

/**
 * Extract data from various API response formats
 */
export function extractApiData(response: any, defaultData: any = []): any {
  if (!response) return defaultData

  // Handle standard CommonResult format
  if (typeof response === 'object' && 'code' in response) {
    if (response.code === 0) {
      return response.data?.results || response.data || defaultData
    }
    return defaultData
  }

  // Handle direct array response
  if (Array.isArray(response)) {
    return response
  }

  // Handle object with results property
  if (typeof response === 'object' && response.results) {
    return response.results
  }

  // Handle object with data property
  if (typeof response === 'object' && response.data) {
    return response.data
  }

  return defaultData
}

/**
 * Validate API response structure
 */
export function validateApiResponse(response: any): boolean {
  if (!response) return false

  // Check if it's a valid CommonResult
  if (typeof response === 'object' && 'code' in response) {
    return typeof response.code === 'number' && typeof response.msg === 'string'
  }

  // Check if it's a valid array
  if (Array.isArray(response)) {
    return true
  }

  // Check if it's a valid object with expected properties
  if (typeof response === 'object') {
    return true
  }

  return false
}
