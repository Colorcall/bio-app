# 生物多样性系统 · 移动端 App（yudao-app-uniapp）

基于 **uni-app (Vue 3 + TypeScript + Pinia)** 的野外生物多样性监测移动端，面向一线调查员，复用管理后台同一套后端 API（`yudao-module-bio` / `yudao-module-animal` / `yudao-module-webgis`）与 AI 微服务（`bio-ai-service`）。

支持平台：H5 / Android / iOS / 微信小程序。

## 目录结构

```
src/
├── api/            # 按后端模块组织的接口封装（animal / infra ...）
├── config/         # 全局环境配置（后端地址按环境切换）★
├── pages/          # 页面（index 首页 / login / plant / animal）
├── store/          # Pinia 状态（auth 登录态 + 多租户 tenant-id）
├── utils/          # request.ts 统一请求封装（注入 tenant-id / token）
├── manifest.json   # uni-app 应用配置
└── pages.json      # 页面路由配置
```

## 环境配置（重要）

后端地址**统一在 `src/config/index.ts` 管理**，不要再在业务代码里硬编码 `127.0.0.1`：

- **H5 开发**：走 `vite.config.ts` 的 proxy（相对路径 `/admin-api`、`/ai-api`），无需改地址。
- **App / 小程序 调试**：把 `config/index.ts` 中的 `DEV_LAN_IP` 改成"运行后端那台电脑"的局域网 IP（手机与电脑同一 WiFi），否则 `127.0.0.1` 会指向手机本身导致请求失败。
- **生产**：`PROD_HOST` 指向前端服务器 B 的 Nginx（参见根目录《前后端分离部署方案》），由 Nginx 反代到后端 A。

多租户：登录时选择机构，`request.ts` 自动在请求头注入 `tenant-id`，数据隔离由后端保证。

## 启动

```bash
npm install
npm run dev:h5         # H5（默认端口 5176，走 vite proxy 到 127.0.0.1:48080）
npm run dev:mp-weixin  # 微信小程序（需先配置 config/index.ts 的 DEV_LAN_IP）
npm run dev:app        # App
```

## 修改记录（Modify Description）

| 日期 | 修改内容 | 影响文件 |
|------|----------|----------|
| 2026-06-05 | 新增集中式环境配置，消除 `request.ts` 中硬编码的 `127.0.0.1`，修复真机/小程序/生产环境请求必然失败的问题；后端地址按 dev/prod 自动切换 | `src/config/index.ts`（新增）、`src/utils/request.ts` |
| 2026-06-05 | 动物监测列表页打通真实后端接口：`bird`/`mammal` 改为调用 `/animal/bird-monitor/page`、`/animal/mammal-monitor/page` 拉取监测事件，展开行调用子表接口加载物种明细；移除原 mock 数据；`fish`/`amphibian`/`reptile` 暂以"建设中"占位 | `src/pages/animal/record-list.vue`、`src/api/animal/bird-monitor.ts`、`src/api/animal/mammal-monitor.ts` |
| 2026-06-05 | 落地离线采集主线：新增离线存储工具（App 用 plus.sqlite，H5/小程序降级 uni Storage）；采集页改为离线优先（无网/异常自动暂存），首页离线计数、待同步队列、一键同步、清缓存全部改为真实读写；修复 `file.ts` 硬编码地址；`process.env`→`import.meta.env`，新增 `env.d.ts` | `src/utils/offline.ts`（新增）、`src/pages/animal/record.vue`、`src/pages/index/index.vue`、`src/api/infra/file.ts`、`src/env.d.ts`（新增） |
| 2026-06-05 | 引入 `@dcloudio/uni-ui` 并配置 easycom，把功能性 emoji（导航/状态/箭头/同步/搜索）替换为 uni-icons 矢量图标，跨端渲染一致；物种品类彩色图标暂保留 | `package.json`、`src/pages.json`、`src/pages/index/index.vue` |
| 2026-06-05 | 底部导航由 3 Tab 改为 **5 Tab**（首页/物种/调查/地图/我的）：新增首页（问候概览+离线同步）、物种与地图占位页；原"同步"内容并入首页 | `src/pages/index/index.vue` |
