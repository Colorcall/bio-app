/**
 * App 后端地址配置。
 *
 * 地址只从 Vite 环境变量读取，避免把服务器 IP、域名或密钥写进源码。
 * H5 开发仍使用 vite proxy；App/小程序调试和所有生产包使用这里的地址。
 */

export interface EnvConfig {
  /** Java 后端基础地址（不含 /admin-api 前缀） */
  baseUrl: string;
}

function normalizeBaseUrl(value: string | undefined): string {
  return (value || '').trim().replace(/\/+$/, '');
}

/**
 * 判断当前是否生产环境。
 * uni-app(vite) 下 import.meta.env.MODE 在 build 时为 'production'，dev 时为 'development'。
 * 做了兜底，环境变量缺失时默认按开发处理，避免误连生产。
 */
function isProduction(): boolean {
  try {
    // @ts-ignore uni-app 不同平台对 import.meta 支持差异，做安全访问
    const mode = import.meta?.env?.MODE;
    if (mode) return mode === 'production';
  } catch (e) {
    /* ignore */
  }
  // 兜底：环境变量缺失时默认按开发处理，避免误连生产
  return false;
}

/** 是否生产环境（供业务/调试使用） */
export const IS_PROD: boolean = isProduction();

const DEV_CONFIG: EnvConfig = {
  baseUrl: normalizeBaseUrl(import.meta.env.VITE_APP_DEV_API_BASE_URL || 'http://127.0.0.1:48081'),
};

const PROD_CONFIG: EnvConfig = {
  baseUrl: normalizeBaseUrl(import.meta.env.VITE_APP_API_BASE_URL),
};

export const envConfig: EnvConfig = IS_PROD ? PROD_CONFIG : DEV_CONFIG;

/**
 * 生成芋道后端接口地址。生产构建必须显式配置 HTTPS 域名，避免安装包误连旧 IP。
 */
function buildServiceUrl(path: string, prefix: '/admin-api' | '/ai-api/v1'): string {
  const apiPath = path.startsWith('/') ? path : `/${path}`;

  // #ifdef H5
  if (!IS_PROD) {
    return `${prefix}${apiPath}`;
  }
  // #endif

  if (!envConfig.baseUrl) {
    throw new Error('尚未配置正式后端域名，请设置 VITE_APP_API_BASE_URL');
  }
  if (IS_PROD && !envConfig.baseUrl.startsWith('https://')) {
    throw new Error('正式后端地址必须使用 HTTPS');
  }
  if (/\/admin-api$/i.test(envConfig.baseUrl)) {
    throw new Error('后端基础地址不能包含 /admin-api');
  }
  return `${envConfig.baseUrl}${prefix}${apiPath}`;
}

export const buildAdminApiUrl = (path: string) => buildServiceUrl(path, '/admin-api');
// Bio AI uses the same trusted host and login as the web Ask page.
export const buildAskApiUrl = (path: string) => buildServiceUrl(path, '/ai-api/v1');
