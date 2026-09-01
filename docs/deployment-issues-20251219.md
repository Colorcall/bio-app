# 服务器部署问题记录 (2025-12-19)

## 概述

本次部署过程中遇到的问题及解决方案记录。

---

## 问题1：批量上传图片超时

### 现象
批量上传大文件（如100MB的zip包）时，前端报超时错误。

### 原因
1. **前端axios超时配置过短**：默认只有30秒
2. **Nginx代理超时配置不足**：默认60秒

### 解决方案

#### 前端修改 (`src/config/axios/config.ts`)
```typescript
// 修改前
request_timeout: 30000,  // 30秒

// 修改后
request_timeout: 600000,  // 10分钟
```

#### Nginx配置
```nginx
proxy_connect_timeout 600s;
proxy_send_timeout 600s;
proxy_read_timeout 600s;
send_timeout 600s;
client_max_body_size 500m;
```

---

## 问题2：上传成功但图片加载失败

### 现象
图片上传成功，但前端列表显示"加载失败"。

### 原因
1. **文件存储配置指向芋道测试服务器**：`test.yudao.iocoder.cn`（七牛云）
2. **存储配置的domain包含端口号**：`http://59.110.221.78:48080`，但前端通过80端口访问

### 解决方案

#### 修改文件存储配置（数据库）
```sql
-- 设置本地数据库存储为主存储
UPDATE infra_file_config SET master = b'1', 
  config = '{"@class":"cn.iocoder.yudao.module.infra.framework.file.core.client.db.DBFileClientConfig","domain":"http://59.110.221.78"}' 
WHERE id = 4;

-- 取消七牛云主存储
UPDATE infra_file_config SET master = b'0' WHERE id = 22;
```

#### 修复已有图片URL（去掉端口号）
```sql
UPDATE bio_plants SET leaf_image_url = REPLACE(leaf_image_url, ':48080', '') WHERE leaf_image_url LIKE '%:48080%';
-- 对其他图片字段执行相同操作
UPDATE infra_file SET url = REPLACE(url, ':48080', '') WHERE url LIKE '%:48080%';
```

---

## 问题3：Nginx代理返回404

### 现象
后端内部能访问图片（返回200），但通过Nginx代理访问返回404。

### 原因
Nginx配置中的静态资源缓存规则拦截了API请求：
```nginx
# 这个规则会匹配所有.jpg/.png等文件，包括API路径中的图片
location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2|ttf|eot)$ {
    expires 1y;
    add_header Cache-Control "public, immutable";
}
```

### 解决方案
移除静态资源缓存规则，或确保API代理规则优先级更高：

```nginx
server {
    listen 80;
    server_name we.nrbio.site 59.110.221.78;

    root /root/workspace/biodiversity/deploy_package/dist;
    index index.html;

    client_max_body_size 500m;
    proxy_connect_timeout 600s;
    proxy_send_timeout 600s;
    proxy_read_timeout 600s;
    send_timeout 600s;

    # 后端API代理 - 必须优先匹配
    location /admin-api/ {
        proxy_pass http://127.0.0.1:48080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        client_max_body_size 500m;
        proxy_connect_timeout 600s;
        proxy_send_timeout 600s;
        proxy_read_timeout 600s;
        proxy_buffering off;
        proxy_request_buffering off;
    }

    location /app-api/ {
        proxy_pass http://127.0.0.1:48080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        client_max_body_size 500m;
    }

    # 前端路由
    location / {
        try_files $uri $uri/ /index.html;
    }

    gzip on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;
}
```

---

## 总结

| 问题 | 原因 | 解决方案 |
|------|------|----------|
| 批量上传超时 | 前端30秒超时 | 修改为600秒 |
| 图片加载失败 | 存储配置指向测试服务器 | 切换到本地数据库存储 |
| Nginx返回404 | 静态资源规则拦截API | 移除静态资源规则 |

---

## 修改的文件

1. `yudao-ui/yudao-ui-admin-vue3/src/config/axios/config.ts` - 前端超时配置
2. 服务器 `/etc/nginx/sites-available/biodiversity` - Nginx配置
3. 数据库 `infra_file_config` 表 - 文件存储配置
