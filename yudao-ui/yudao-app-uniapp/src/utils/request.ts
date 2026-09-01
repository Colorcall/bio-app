import { useAuthStore } from '@/store/auth';
import { envConfig } from '@/config';

// 后端基准地址统一来自 @/config（按环境切换），不再硬编码 127.0.0.1。
// H5 dev 仍走 vite proxy（相对路径）；App/小程序/生产使用 envConfig 的绝对地址。
const BASE_URL = envConfig.baseUrl;
const AI_BASE_URL = envConfig.aiBaseUrl;

interface RequestOptions {
  url: string;
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  data?: any;
  header?: any;
  isAiService?: boolean; // 标记是否发送给 Python FastAPI AI 服务
}

export function request<T = any>(options: RequestOptions): Promise<T> {
  const authStore = useAuthStore();
  
  // 基础地址选择
  const baseUrl = options.isAiService ? AI_BASE_URL : BASE_URL;
  let fullUrl = options.url;
  
  // #ifdef H5
  if (import.meta.env.MODE === 'development') {
    // 配合 vite.config.ts 的 proxy 代理
    fullUrl = options.isAiService ? `/ai-api${options.url}` : `/admin-api${options.url}`;
  } else {
    fullUrl = options.isAiService ? `${baseUrl}${options.url}` : `${baseUrl}/admin-api${options.url}`;
  }
  // #endif
  
  // #ifndef H5
  fullUrl = options.isAiService ? `${baseUrl}${options.url}` : `${baseUrl}/admin-api${options.url}`;
  // #endif

  // 构建默认请求头
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...options.header
  };

  // 注入租户标识 tenant-id（Yudao多租户核心）
  if (authStore.tenantId) {
    headers['tenant-id'] = authStore.tenantId.toString();
  }

  // 注入认证令牌 Bearer Token
  if (authStore.token) {
    headers['Authorization'] = `Bearer ${authStore.token}`;
  }

  return new Promise((resolve, reject) => {
    uni.request({
      url: fullUrl,
      method: options.method || 'GET',
      data: options.data,
      header: headers,
      success: (res) => {
        const { statusCode, data } = res;
        
        if (statusCode >= 200 && statusCode < 300) {
          const result = data as any;
          
          // 1. AI 智能微服务直接返回原始数据
          if (options.isAiService) {
            resolve(result as T);
            return;
          }

          // 2. 芋道主后端返回统一 CommonResult 结构
          if (result.code === 0) {
            resolve(result.data as T);
          } else if (result.code === 401) {
            // 令牌失效/到期，清空登录状态并路由至登录页
            authStore.clearAuth();
            uni.showToast({
              title: '登录已失效，请重新登录',
              icon: 'none',
              duration: 2000
            });
            setTimeout(() => {
              uni.reLaunch({
                url: '/pages/login/login'
              });
            }, 1500);
            reject(new Error(result.msg || 'Unauthorized'));
          } else {
            // 业务级非 0 报错（如密码错误、样地不存在等）
            uni.showToast({
              title: result.msg || '请求执行失败',
              icon: 'none',
              duration: 2500
            });
            reject(new Error(result.msg || 'Business Error'));
          }
        } else {
          uni.showToast({
            title: `网络请求状态异常: ${statusCode}`,
            icon: 'none'
          });
          reject(new Error(`HTTP status ${statusCode}`));
        }
      },
      fail: (err) => {
        // 网络请求完全失败，极大概率是野外调查信号全无
        uni.showToast({
          title: '网络连接失败，数据将自动切入本地离线暂存',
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
