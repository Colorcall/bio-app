/**
 * 租户工具函数
 * 
 * 从URL参数获取租户ID，实现多租户完全隔离
 * 
 * 使用方式：
 * - 系统租户（默认）: http://localhost:3000
 * - 小北湖租户(ID=6): http://localhost:3000?tenantId=6
 * - 其他租户: http://localhost:3000?tenantId=xxx
 */

/**
 * 获取当前租户ID
 * 从URL参数 ?tenantId=xxx 读取
 * @returns 租户ID，默认为 '1'（系统租户）
 */
export const getTenantId = (): string => {
  const params = new URLSearchParams(window.location.search);
  const tenantId = params.get('tenantId');
  return tenantId || '1'; // 默认系统租户
};

/**
 * 初始化租户ID（保持接口兼容性）
 * @returns Promise<租户ID>
 */
export const initTenantId = async (): Promise<string> => {
  return getTenantId();
};
