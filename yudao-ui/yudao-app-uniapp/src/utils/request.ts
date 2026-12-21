import { useAuthStore } from '@/store/auth';
import { buildAdminApiUrl, buildAskApiUrl } from '@/config';

interface RequestOptions {
  url: string;
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  data?: any;
  header?: any;
  timeout?: number;
  service?: 'ask';
  // Requests during sign-in must not reuse, replace or expire the last account.
  loginContext?: { tenantId?: number; token?: string };
  silent?: boolean;
}

export class RequestBusinessError extends Error {
  constructor(public readonly code: number, message: string) {
    super(message);
  }
}

export function request<T = any>(options: RequestOptions): Promise<T> {
  const authStore = useAuthStore();
  let fullUrl: string;
  try {
    fullUrl = options.service === 'ask' ? buildAskApiUrl(options.url) : buildAdminApiUrl(options.url);
  } catch (error) {
    const message = error instanceof Error ? error.message : '后端地址配置错误';
    if (!options.silent) uni.showToast({ title: message, icon: 'none', duration: 3500 });
    return Promise.reject(error);
  }

  // 构建默认请求头
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...options.header
  };

  const session = options.loginContext ?? authStore;
  if (session.tenantId) headers['tenant-id'] = String(session.tenantId);
  if (options.service === 'ask' && session.tenantId) headers.tenant_id = String(session.tenantId);
  if (session.token) headers['Authorization'] = 'Bearer ' + session.token;

  return new Promise((resolve, reject) => {
    uni.request({
      url: fullUrl,
      method: options.method || 'GET',
      timeout: options.timeout ?? 20000,
      data: options.data,
      header: headers,
      success: (res) => {
        const { statusCode, data } = res;
        
        if (options.service === 'ask') {
          // Keep a Bio AI authentication failure separate from the collection session.
          const result = data as any;
          if (statusCode >= 200 && statusCode < 300 && result?.code === 0) {
            resolve(result.data as T);
          } else {
            const code = typeof result?.code === 'number' && result.code ? result.code : statusCode;
            const msg = code === 401 ? '问答登录已过期，请重新登录。' : code === 403 ? '当前账号无权使用生物 AI。'
              : code === 404 ? '暂时找不到 Ask 服务或对话，请核对历史记录。'
              : '生物 AI 暂时无法回答，请稍后再试。';
            reject(new RequestBusinessError(code, msg));
          }
          return;
        }
        if (statusCode >= 200 && statusCode < 300) {
          const result = data as any;
          
          // 芋道后端返回统一 CommonResult 结构
          if (result?.code === 0) {
            resolve(result.data as T);
          } else if (result?.code === 401) {
            if (options.loginContext) {
              reject(new RequestBusinessError(401, result.msg || '登录未完成，请重试'));
              return;
            }
            // 令牌失效/到期，清空登录状态并路由至登录页
            // A late response from the previous login must not clear a newer session.
            if (headers.Authorization && headers.Authorization !== `Bearer ${authStore.token}`) {
              reject(new RequestBusinessError(401, '登录已变更，请重新操作'));
              return;
            }
            authStore.clearAuth();
            uni.showToast({
              title: '登录已失效，请重新登录',
              icon: 'none',
              duration: 2000
            });
            setTimeout(() => {
              if (authStore.token) return;
              uni.reLaunch({
                url: '/pages/login/login'
              });
            }, 1500);
            reject(new Error(result.msg || 'Unauthorized'));
          } else {
            if (typeof result?.code !== 'number') {
              reject(new Error('服务返回格式异常，请核对请求结果。'));
              return;
            }
            // 业务级非 0 报错（如密码错误、样地不存在等）
            if (!options.silent) uni.showToast({
              title: result.msg || '请求执行失败',
              icon: 'none',
              duration: 2500
            });
            reject(new RequestBusinessError(result.code, result.msg || '请求执行失败'));
          }
        } else {
          const message = statusCode === 404
            ? '当前后端未提供此接口，请检查是否连接了配套后端（404）'
            : `请求未成功（HTTP ${statusCode}），请稍后重试`;
          if (!options.silent) uni.showToast({
            title: message,
            icon: 'none'
          });
          reject(new Error(message));
        }
      },
      fail: (err) => {
        // 网络请求完全失败，极大概率是野外调查信号全无
        if (!options.silent) uni.showToast({
          title: '网络连接失败，请检查网络后重试',
          icon: 'none',
          duration: 3500
        });
        reject(err);
      }
    });
  });
}

// 语法糖快捷封装
request.get = <T = any>(url: string, data?: any, options?: Omit<RequestOptions, 'url' | 'method' | 'data'>) => 
  request<T>({ url, method: 'GET', data, ...options });

request.post = <T = any>(url: string, data?: any, options?: Omit<RequestOptions, 'url' | 'method' | 'data'>) => 
  request<T>({ url, method: 'POST', data, ...options });

request.put = <T = any>(url: string, data?: any, options?: Omit<RequestOptions, 'url' | 'method' | 'data'>) => 
  request<T>({ url, method: 'PUT', data, ...options });

request.delete = <T = any>(url: string, data?: any, options?: Omit<RequestOptions, 'url' | 'method' | 'data'>) => 
  request<T>({ url, method: 'DELETE', data, ...options });
