/**
 * 全局环境配置（集中管理后端地址，避免在业务代码里硬编码 127.0.0.1）
 *
 * 背景：原先 utils/request.ts 直接写死 http://127.0.0.1:48080，
 * 在 H5 dev 下靠 vite 代理可以正常，但真机 / 微信小程序 / 生产构建时
 * 127.0.0.1 指向的是手机本身，必然请求失败。这里按环境集中配置。
 *
 * 使用约定：
 * - H5 开发：走 vite.config.ts 的 proxy（相对路径 /admin-api、/ai-api），无需关心此处地址；
 * - App / 小程序 开发调试：把 DEV_LAN_IP 改成"运行后端那台电脑"的局域网 IP（手机与电脑同一 WiFi）；
 * - 生产：PROD 区块指向前端服务器 B 的 Nginx（参见《前后端分离部署方案》），由 Nginx 反代到后端 A。
 */

export interface EnvConfig {
  /** Java 后端基础地址（不含 /admin-api 前缀） */
  baseUrl: string;
  /** Python AI 微服务基础地址 */
  aiBaseUrl: string;
}

/**
 * 真机 / 小程序调试时使用的开发机局域网 IP。
 * 例如电脑 ipconfig 查到 192.168.1.100，则改成该值；手机需与电脑处于同一局域网。
 */
const DEV_LAN_IP = '192.168.1.100';

/** 生产环境前端服务器（Nginx）地址，详见《前后端分离部署方案》服务器B */
const PROD_HOST = 'http://47.94.80.222';

const DEV_CONFIG: EnvConfig = {
  baseUrl: `http://${DEV_LAN_IP}:48080`,
  aiBaseUrl: `http://${DEV_LAN_IP}:5000`,
};

const PROD_CONFIG: EnvConfig = {
  // 生产由 Nginx 统一在 /admin-api 反代到后端，故 baseUrl 直接用 Nginx 域名
  baseUrl: PROD_HOST,
  // 生产 AI 服务由 Nginx 的 /ai-api 反代到 :8000
  aiBaseUrl: `${PROD_HOST}/ai-api`,
};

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

export const envConfig: EnvConfig = isProduction() ? PROD_CONFIG : DEV_CONFIG;

/** 是否生产环境（供业务/调试使用） */
export const IS_PROD: boolean = isProduction();
