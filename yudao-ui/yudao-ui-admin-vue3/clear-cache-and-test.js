/**
 * 植物监测模块测试脚本
 * 用于清除缓存并测试API接口
 */

console.log('===== 植物监测模块测试脚本 =====');
console.log('此脚本用于解决植物监测模块操作按钮不显示问题\n');

// 1. 清理本地缓存步骤
console.log('步骤1: 清理本地存储缓存');
console.log('请在浏览器控制台执行以下代码:');
console.log(`
// 清除与路由和权限相关的缓存
const allKeys = Object.keys(localStorage);
const keysToRemove = allKeys.filter(key => 
  key.includes('role_routers') || 
  key.includes('permission') || 
  key.includes('route') || 
  key.includes('menu') ||
  key.includes('token') ||
  key.includes('userInfo')
);

// 输出要删除的键
console.log('将删除以下缓存键:');
keysToRemove.forEach(key => console.log(\` - \${key}\`));

// 执行删除
keysToRemove.forEach(key => localStorage.removeItem(key));
console.log('缓存已清理，请重新登录系统');
`);

// 2. API路径检查
console.log('\n步骤2: 验证API路径');
console.log('确认以下API路径已正确配置:');
console.log('- 植物搜索: /plant/bio/plant/search');
console.log('- 监测点位列表: /plant/site/simple-list');
console.log('- 树木层监测: /plant/monitor/tree/**');
console.log('- 灌木层监测: /plant/monitor/shrub/**');
console.log('- 草本层监测: /plant/monitor/herb/**');

// 3. 权限检查
console.log('\n步骤3: 验证权限配置');
console.log('确认当前登录用户拥有以下权限:');
console.log('- plant:monitor-record:query');
console.log('- plant:monitor-record:create');
console.log('- plant:monitor-record:update');
console.log('- plant:monitor-record:delete');
console.log('- plant:monitor-record:export');
console.log('- plant:monitor-record:import');

console.log('\n步骤4: 验证权限状态');
console.log('在浏览器控制台执行以下代码检查权限:');
console.log(`
// 从Pinia存储中获取权限集合
import { useUserStore } from '@/store/modules/user'
const userStore = useUserStore();

// 检查所有plant模块权限
console.log('当前用户权限:');
const plantPermissions = [...userStore.permissions].filter(p => p.startsWith('plant:'));
plantPermissions.forEach(p => console.log(\` - \${p}\`));

// 检查特定权限
const requiredPermissions = [
  'plant:monitor-record:query',
  'plant:monitor-record:create',
  'plant:monitor-record:update',
  'plant:monitor-record:delete',
  'plant:monitor-record:export',
  'plant:monitor-record:import'
];

console.log('\\n权限检查结果:');
requiredPermissions.forEach(p => {
  console.log(\` - \${p}: \${userStore.permissions.has(p) ? '✓ 已授权' : '✗ 未授权'}\`);
});
`);

// 5. 网络请求检查
console.log('\n步骤5: 监控网络请求');
console.log('请打开浏览器开发者工具的网络面板，筛选XHR请求');
console.log('确认以下请求正常返回(无404错误):');
console.log('- GET /plant/site/simple-list');
console.log('- GET /plant/monitor/tree/page 或 /plant/monitor/shrub/page 或 /plant/monitor/herb/page');

console.log('\n===== 测试完成后 =====');
console.log('如果以上步骤都没有问题但按钮仍不显示，请尝试以下操作:');
console.log('1. 重启开发服务器(npm run dev)');
console.log('2. 清除浏览器全部缓存并硬刷新(Ctrl+Shift+R)');
console.log('3. 检查浏览器控制台是否有其他错误信息');
