# 生物多样性系统 · 移动端 App（yudao-app-uniapp）

基于 **uni-app (Vue 3 + TypeScript + Pinia)** 的野外生物多样性监测移动端，面向一线调查员，复用管理后台同一套后端 API（植物、动物、环境、物种库和 WebGIS 模块）。本 App 只实现现有后端具备的数据能力，不包含动物痕迹与 AI 物种识别。

支持平台：H5 / Android / iOS / HarmonyOS NEXT / 微信小程序。

当前编译基线：uni-app 5.24（Vue 3），DCloud 核心依赖统一锁定为
`3.0.0-5020420260813003`，避免不同构建编号混用。

## 如何核对安装包版本

登录页底部显示平台、版本号、构建号和提交号。版本和构建号取自 `src/manifest.json`。在各端的 Git 工作区执行构建时，默认使用当前提交的前七位。采集端源文件或构建配置尚未提交时，会附加“本地修改”。复测时请把整行信息与设备系统版本一起记录。

从 Git 归档构建时，可以将归档所用提交的完整 SHA 写入环境变量 `BIO_APP_COMMIT`。不知道来源时请留空，登录页会标为“源码快照”。构建会拒绝无效提交号，或与当前 Git 工作区不匹配的提交号。构建号和提交号只用于识别代码来源，正式分发仍需配置各端应用标识、签名和接口。

## 三端共用的采集功能（3.4.0）

`app/common` 维护公共表单、离线存储、定位结果校验和同步逻辑。安卓、鸿蒙和 iOS 负责人分别使用 `app/android`、`app/harmony`、`app/ios`。各端连接同一套已配置的 HTTPS 接口，后端和数据库由服务端负责人统一维护。

已有仓库先保存本地改动，在仓库根目录运行以下命令。鸿蒙、iOS 负责人将示例里的 `app/android` 换成自己的分支。

```bash
git fetch origin
git switch app/android
git pull --ff-only origin app/android
```

公共改动先进入 `app/common`，再分别合入各端。分支有独立改动时，先审核差异并解决冲突，保留平台专用的权限、签名和适配代码。三端分别构建、签名和真机验证。分支更新不会更新已安装的 App。

### 断网采集与恢复

- 登录页的「离线试采」可进入动物 19 项、植物 5 项、环境 4 项。试采只保存在本设备，同一设备的其他人也能查看未导入的试采。点「保存试采」后，登录并在同步中心逐条确认导入，核对机构、账号和正式样地等资料。
- 正式表单和试采在输入后自动存草稿，切到后台或断网时也会尝试保存。系统回读成功后，表单显示「已存到手机」和时间。请等本次输入保存完成后再退出。系统强制终止应用时，尚未传递到应用的按键仍可能丢失。存储空间不足时保留页面，腾出空间后重试。未完成的草稿不会随同步操作提交。修改已有正式记录时，离线先保留草稿，恢复网络后再提交修改。
- 「仅保存到手机」将完整的新记录放入本机待同步列表。需要自动送审时，在同步中心逐条选择「联网后同步」并确认。应用在前台、原机构和账号有效、审核接口可访问时尝试一次。发送前可取消。服务暂不可用时，前台会在 2、5、10、20 和 30 秒后各检查一次可用性。创建请求发出后如果没有明确单号，到同步中心点「核验回执」。只有服务端明确查无记录且本人确认，才会用原编号和原内容重试。服务端须支持按 `clientRecordId` 去重，已有库的升级说明见下文。
- 正式表单中的业务附件随记录提交。标为「本机补充资料」的照片、定位或现场编号留在手机上，可在同步中心查看。采样时间早于本次请求、比当前时间晚或已超过 15 秒时保留原值。时间未知、设备计时异常、精度未知或误差超过 25 米时，先核对候选点和与原值的距离。正式坐标有匹配信息时，管理端可查看设备报告的采样时间、来源、精度及人工核对标记。手填或改动坐标后不会沿用其他坐标的说明。
- 录音时点「停止」并等待文件保存。按系统返回键会先请求停止录音，检查播放按钮和保存状态后再退出。拒绝授权或重录失败时保留原录音。照片和录音保存到应用持久目录，旧记录中已经消失的临时文件需补拍或补录。
- 首页按机构和账号列出已缓存、未下载和暂无数据的资料组。浏览时得到的完整资料会缓存。仅查看单个样地不会覆盖全部样方。出发前请在同步中心检查条数和时间。
- 同一应用存储内的旧草稿可继续打开，新副本写入成功后才清理对应旧草稿。独立 Android 预览包「野外监测·测试」与此工程的安装身份和存储可能不同。迁移验证前请保留原应用和未同步记录，避免卸载或清除数据。

### 公共功能回归

在本目录安装锁定的依赖，按下文配置环境变量。使用 Node 22.13 及以上版本可运行内存 SQLite 测试。

```bash
pnpm install --frozen-lockfile
pnpm type-check
node tests/shared-field.cjs
node tests/shared-field.cjs --sqlite
pnpm build:h5
node tests/shared-field-h5.cjs
pnpm build:app-android
pnpm build:app-ios
pnpm build:app-harmony
```

两套存储测试使用模拟的手机接口和合成记录。H5 用例需要本机可加载的 Playwright 和 Edge，可用 `UI_PLAYWRIGHT_PACKAGE`、`CHROME_CHANNEL` 指定其他安装位置和浏览器通道。用例读取 `dist/build/h5`，拦截网络请求并模拟回执。Android 与 iOS 资源输出共用目录，按顺序构建并分别留存产物。正式发布前，三端分别检查定位权限、相机、断网重开、账号切换和恢复网络后的单次提交，并在测试管理端核对单号。

### 共用后端升级和回归

三个客户端使用同一个服务地址。由后端负责人统一核对下文的审核库结构，先更新后端和管理端，再分发各端安装包。共用接口 `POST /admin-api/app/submission/receipt` 只查询原请求，不创建业务记录。服务端按当前登录人、所属机构和客户端记录号查找，并校验首次请求的内容摘要。正整数是有效回执，零表示未查到。遇到内容冲突、缺少摘要、旧版接口或网络错误时，本机保留记录供核对。

后端单测可在仓库根目录运行。独立 MySQL 并发测试默认跳过。需要运行时，在本机创建仅供本次测试的空库，库名为 `field_qa_` 加 12 位小写十六进制字符。启动支持 TLS 的 MySQL，使用五位端口和仅限该测试库的 `field_qa` 用户，设置 `FIELD_TEST_MYSQL_PORT`、`FIELD_TEST_MYSQL_DB` 和 `FIELD_TEST_MYSQL_PASSWORD` 环境变量。测试从仓库读取审核表建表语句，不读取应用的数据源配置。测试产生合成记录，每次使用新空库，完成后清理测试库。

```bash
mvn -pl yudao-server -am "-Dtest=AppDataSubmissionServiceImplTest,AppDataSubmissionMySqlTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dmaven.compiler.testRelease=17" "-Dmaven.compiler.testSource=17" "-Dmaven.compiler.testTarget=17" test
```

## 首页生态问答

Android、HarmonyOS 和 iOS 复用管理端「生物 AI → 询问 Bio AI」的 Ask 服务。登录后，点首页「生态问答」或输入问题即可提问。支持继续追问、查看同账号的历史对话、展开检索资料和复制回答。检索资料可能只是相关候选，采集判断请以审核过的资料为准。

- 接口使用同一服务域名下的 `POST /ai-api/v1/ask`、`GET /ai-api/v1/ask/threads` 和 `GET /ai-api/v1/ask/threads/{id}`。携带已有登录令牌和机构信息。第一期使用 `knowledge_chat`、`outputGoal=answer` 和 Wiki 检索，未开放报告生成或数据写入操作。
- 联调需要已提供上述路由的原 Bio AI 服务。仅运行 Java 后端或本仓库较早的 AI 服务无法提供 Ask。H5 开发代理将 `/ai-api` 转发到本机 8000 端口，原生调试地址和生产 HTTPS 域名均沿用 App 的后端配置。服务端负责核验账号、权限和机构。
- 断网时可搜索本机常见问题，点「暂存」保存待发问题。暂存按机构和账号隔离，最多 50 条。恢复联网后打开「暂存」手动发送。发送中断时，先到「历史」核对结果，再决定是否重试。请勿输入敏感信息。
- 在移动端项目目录运行 `node --test tests/eco-ask.cjs`，可离线检查接口格式、鉴权头、历史恢复和草稿隔离。

## 目录结构

```
src/
├── api/            # 按后端模块组织的接口封装（plant / animal / environment / bio / webgis ...）
├── config/         # 全局环境配置（后端地址按环境切换）★
├── pages/          # 页面（首页 / 植物 / 动物 / 环境 / 物种库 / GIS / 我的提交）
├── store/          # Pinia 状态（auth 登录态 + 多租户 tenant-id）
├── utils/          # request.ts 统一请求封装（注入 tenant-id / token）
├── manifest.json   # uni-app 应用配置
└── pages.json      # 页面路由配置
```

## 环境配置（重要）

后端地址统一通过环境变量管理，不要在业务代码里硬编码服务器地址。先复制 `.env.example` 为
`.env.local`，再按实际环境填写：

- **H5 开发**：走 `vite.config.ts` 的 `/admin-api` 代理，无需填写真机地址。
- **App / 小程序调试**：将 `VITE_APP_DEV_API_BASE_URL` 填为运行后端电脑的局域网地址，例如 `http://192.168.1.100:48081`；手机与电脑需处于同一局域网，并为后端配置相应监听地址。
- **生产**：将 `VITE_APP_API_BASE_URL` 填为正式 HTTPS 域名，例如 `https://api.example.com`，不要附加 `/admin-api`。

正式构建未填写域名、使用非 HTTPS 地址或错误附加 `/admin-api` 时，App 会阻止请求并显示配置错误，避免误连旧服务器。

多租户：登录时选择机构，`request.ts` 自动在请求头注入 `tenant-id`，数据隔离由后端保证。

## 已实现业务范围

- 植物监测：样地、样方、乔木、灌木、草本。
- 动物调查：鸟类、兽类、鱼类、两栖类、爬行类。
- 物种库：动物、植物及分类树查询。
- 环境监测：气象、水文、水质、监测站。
- GIS：地图设置、图层与数据源。H5 保留导入 SHP.zip/KML。Android 和 iOS 在视图层加载地图，支持管理图层和调查点。大比例尺底图缺失时可放大显示可用底图。发布前分别检查真实图层服务、设备权限和缩放效果。鸿蒙系统地图暂不支持这些业务叠加图层。
- 审核闭环：App 新增样地、样方和各类监测数据先进入待审核池，管理端审核通过后才写入正式业务表；驳回原因会显示在 App 的“我的提交”中。新建样地审核通过后，才能在该样地下提交新样方。

首次部署审核功能时，需要在业务数据库执行根目录的 `sql/app_submission_review.sql`，随后重启后端和管理端。该脚本创建审核数据表、管理菜单和权限；代码本身不会自动修改数据库。

已有审核库升级时，在替换后端运行包前执行 `sql/app_submission_client_record.sql`。客户端记录编号按机构及提交人去重。审核时更新资料不会改变原提交的重试凭证。

出发前在 App 首页的“同步中心”下载动物、植物名录、样地样方、鸟巢档案和巡护监测站。表单可使用已下载资料，并可将未填完的内容保存为草稿。已尝试发送但尚未收到确认的记录可在同步中心继续确认，附件进度会保留。草稿、待同步记录和下载资料保存在当前账号、机构使用的设备中。旧版暂存缺少归属时保留原数据，需人工核对归属。浏览器开发预览需要先加载 App 页面资源。

## 启动

先启动现有业务后端和管理端，再从移动端目录运行 H5。开发代理默认转发到本机的 `48081`，根据环境调整 `vite.config.ts`；端口被占用时可以使用 `pnpm dev:h5 --port 5178`。

管理端登录后通过「App 管理 → 数据审核」审核发来的数据。首次部署时给审核员分配对应菜单和权限。已有审核库需要执行上节的数据库升级，再更新后端。

```bash
pnpm install
pnpm dev:h5          # H5（默认端口 5176，走 vite proxy 到 127.0.0.1:48081）
pnpm dev:mp-weixin   # 微信小程序（需先填写 VITE_APP_DEV_API_BASE_URL）
pnpm dev:app         # Android / iOS App
pnpm dev:app-harmony # HarmonyOS 条件编译开发模式

# 提交代码前的基线检查
pnpm type-check
pnpm build:h5
pnpm build:app
pnpm build:app-harmony
```

## HarmonyOS NEXT 开发准备

1. 安装最新版 HBuilderX 与匹配的 DevEco Studio，并在 HBuilderX 中配置 DevEco Studio 路径。
2. 在 `src/manifest.json` 中填写 DCloud AppID，并在“鸿蒙 App 配置”中设置与 AppGallery Connect 一致的正式应用包名。
3. 在 HBuilderX 生成的工程核对 `src/harmony-configs` 中的前台定位、麦克风权限及用途文案。使用 HBuilderX 打开本项目，选择“运行到手机或模拟器 → 运行到鸿蒙”。
4. 首次运行时配置调试签名；发布前再配置正式签名、应用图标和启动图。
5. 若本地路径包含中文且鸿蒙原生工具链出现路径错误，请使用 HBuilderX 4.61+
   的自定义鸿蒙工程输出目录，将调试和发行工程输出到不含中文的短路径。

鸿蒙兼容策略：定位和地图使用 `uni.getLocation` 与系统 `map` 组件；离线记录使用
`uni Storage`。Android / iOS 使用 Leaflet 与 `plus.sqlite`。鸿蒙可同步地图设置、图层和
数据源配置，但由于系统地图组件限制，WMS/WMTS 等业务图层仅在 Android、iOS、H5 中预览。

生产发布前，必须在本地 `.env.local` 中填写有效的 HTTPS 后端域名。证书、私钥、密码、
地图密钥及 `.env.local` 都不得提交到 Git。

## 修改记录（Modify Description）

| 日期 | 修改内容 | 影响文件 |
|------|----------|----------|
| 2026-09-02 | 移除旧 AI 服务代理和硬编码 HTTP 生产 IP；新增本地环境模板与正式 HTTPS 校验；收紧相机权限说明 | `.env.example`、`src/config/index.ts`、`src/utils/request.ts`、`vite.config.ts`、`src/manifest.json` |
| 2026-09-02 | 完成植物五类监测、动物五类调查、环境四类数据、物种分类查询和 GIS 数据源加载；移除动物痕迹与 AI 识别入口 | `src/pages/plant`、`src/pages/animal`、`src/pages/environment`、`src/components/SpeciesLibrary.vue`、`src/pages/webgis/map.vue` |
| 2026-09-02 | 新增统一数据审核流程：App 新增数据进入待审核池，管理端可查看详情、通过或驳回，通过后写入对应正式业务表；新增“我的提交”进度查询 | `yudao-server/.../appsubmission`、`yudao-ui-admin-vue3/src/views/app/submission`、`src/pages/submission`、`sql/app_submission_review.sql` |
| 2026-06-05 | 新增集中式环境配置，消除 `request.ts` 中硬编码的 `127.0.0.1`，修复真机/小程序/生产环境请求必然失败的问题；后端地址按 dev/prod 自动切换 | `src/config/index.ts`（新增）、`src/utils/request.ts` |
| 2026-06-05 | 动物监测列表页打通真实后端接口：鸟类、兽类、鱼类、两栖类、爬行类均使用现有后端调查接口 | `src/pages/animal/record-list.vue`、`src/api/animal` |
| 2026-06-05 | 落地离线采集主线：新增离线存储工具（App 用 plus.sqlite，H5/小程序降级 uni Storage）；采集页改为离线优先（无网/异常自动暂存），首页离线计数、待同步队列、一键同步、清缓存全部改为真实读写；修复 `file.ts` 硬编码地址；`process.env`→`import.meta.env`，新增 `env.d.ts` | `src/utils/offline.ts`（新增）、`src/pages/animal/record.vue`、`src/pages/index/index.vue`、`src/api/infra/file.ts`、`src/env.d.ts`（新增） |
| 2026-06-05 | 引入 `@dcloudio/uni-ui` 并配置 easycom，把功能性 emoji（导航/状态/箭头/同步/搜索）替换为 uni-icons 矢量图标，跨端渲染一致；物种品类彩色图标暂保留 | `package.json`、`src/pages.json`、`src/pages/index/index.vue` |
| 2026-06-05 | 底部导航由 3 Tab 改为 **5 Tab**（首页/物种/调查/地图/我的），离线同步入口并入首页 | `src/pages/index/index.vue` |
