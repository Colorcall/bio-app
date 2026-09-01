/**
 * 统一的HTTP请求工具
 * 自动添加租户ID等通用header
 */

import { getTenantId } from './tenant';

export interface RequestOptions extends RequestInit {
  timeout?: number;
}

/**
 * 发送HTTP请求，自动添加租户ID header
 * @param url 请求URL
 * @param options 请求选项
 * @returns Promise<Response>
 */
export const request = async (
  url: string,
  options: RequestOptions = {}
): Promise<Response> => {
  const { timeout = 10000, headers = {}, ...restOptions } = options;
  
  // 自动添加租户ID
  const tenantId = getTenantId();
  const requestHeaders = {
    'Content-Type': 'application/json',
    'tenant-id': tenantId,
    ...headers,
  };

  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), timeout);

  try {
    const response = await fetch(url, {
      ...restOptions,
      headers: requestHeaders,
      signal: controller.signal,
    });
    clearTimeout(timeoutId);
    return response;
  } catch (error) {
    clearTimeout(timeoutId);
    throw error;
  }
};

/**
 * 发送JSON请求并解析响应
 * @param url 请求URL
 * @param options 请求选项
 * @returns Promise<T>
 */
export const requestJSON = async <T = any>(
  url: string,
  options: RequestOptions = {}
): Promise<T> => {
  const response = await request(url, options);

  if (!response.ok) {
    throw new Error(`HTTP error! status: ${response.status}`);
  }

  const result = await response.json();
  
  // 处理后端统一响应格式 { code: 0, data: ..., msg: ... }
  if (result.code !== undefined && result.code !== 0) {
    throw new Error(result.msg || 'API请求失败');
  }

  return result.data !== undefined ? result.data : result;
};
