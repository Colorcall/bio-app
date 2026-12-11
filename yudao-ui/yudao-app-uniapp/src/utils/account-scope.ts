import { useAuthStore } from '@/store/auth';

export function accountScope(): string {
  const auth = useAuthStore();
  return auth.token && auth.tenantId && auth.userInfo?.id
    ? `${auth.tenantId}:${auth.userInfo.id}`
    : '';
}

export function requireAccountScope(): string {
  const scope = accountScope();
  if (!scope) throw new Error('请先登录，再保存草稿或同步数据。');
  return scope;
}

export function assertAccountScope(scope: string): void {
  if (!scope || scope !== accountScope()) throw new Error('登录账号或机构已变更，请切回原账号。');
}
