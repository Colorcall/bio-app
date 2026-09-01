/**
 * API 配置文件
 * 
 * 当前：使用静态数据
 * 将来：配置真实API端点
 */

// API 基础URL - 统一使用相对路径通过nginx代理

// 物种API（管理接口）- controller.admin包，需要/admin-api前缀
export const API_BASE_URL = "/admin-api/portal";  // 通过nginx代理

// 网站配置API（公开接口）- controller.portal包，无前缀
export const NEWS_API_BASE_URL = "/portal";  // 通过nginx代理（无/admin-api前缀）

// 文件服务器URL - 用于图片等静态资源
export const FILE_SERVER_URL = "";

/**
 * 处理图片URL - 自动拼接文件服务器地址
 * @param imageUrl 数据库中的图片URL（可能是相对路径或完整URL）
 * @returns 完整的图片访问URL
 */
export const getImageUrl = (imageUrl: string | undefined | null): string => {
  if (!imageUrl) {
    return ''; // 返回空字符串，ImageWithFallback会显示占位图
  }
  
  // 如果已经是完整的HTTP(S) URL，直接返回
  if (imageUrl.startsWith('http://') || imageUrl.startsWith('https://')) {
    return imageUrl;
  }
  
  // 如果是data:开头的base64图片，直接返回
  if (imageUrl.startsWith('data:')) {
    return imageUrl;
  }
  
  // 如果以/开头，认为是服务器相对路径，拼接文件服务器地址
  if (imageUrl.startsWith('/')) {
    return `${FILE_SERVER_URL}${imageUrl}`;
  }
  
  // 其他情况（可能是相对路径），也拼接文件服务器地址
  return `${FILE_SERVER_URL}/${imageUrl}`;
};

// API 端点配置
export const API_ENDPOINTS = {
  // 新闻相关
  news: {
    list: "/news/portal/list",
    detail: (id: string) => `/news/portal/get/${id}`,
    create: "/news/create",
    update: (id: string) => `/news/update/${id}`,
    delete: (id: string) => `/news/delete/${id}`,
  },
  
  // 物种相关 - 对接Portal API
  species: {
    // 分页查询（支持type筛选：animal/plant/fungi）
    page: "/species/page",
    // 物种详情
    detail: (id: number, type: string) => `/species/get?id=${id}&type=${type}`,
    // 按分类查询（birds/mammals/plants/insects/amphibians/fungi）
    byCategory: "/species/list-by-category",
    // 推荐物种（首页展示）
    featured: "/species/featured",
  },
  
  // 用户认证（将来使用）
  auth: {
    login: "/auth/login",
    logout: "/auth/logout",
    register: "/auth/register",
    profile: "/auth/profile",
  },
};

// 是否使用模拟数据（开发环境）
// 设置为false以使用真实API
export const USE_MOCK_DATA = false;

// API 请求配置
export const API_CONFIG = {
  timeout: 10000, // 10秒超时
  headers: {
    "Content-Type": "application/json",
  },
};
