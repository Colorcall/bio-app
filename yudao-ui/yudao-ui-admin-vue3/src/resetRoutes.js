// 此文件用于重置路由和权限信息
// 在开发环境下，当路由或权限出现问题时，可以直接运行此脚本

// 获取所有localStorage键
const allKeys = Object.keys(localStorage);

// 清除与路由和权限相关的缓存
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
keysToRemove.forEach(key => console.log(` - ${key}`));

// 执行删除
keysToRemove.forEach(key => localStorage.removeItem(key));

console.log('\n缓存已清理。');
console.log('请刷新页面重新登录系统。');
