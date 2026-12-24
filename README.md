# Tally 记账应用

Tally 是一个个人记账 Web 应用，移动端优先、同时适配桌面端。使用 Vue 3 + Spring Boot 构建，支持多用户、多个账本、预算管理、资产账户、攒钱计划、定时记账、标签、AI 一句话记账和账单导入导出。

在线体验：[tally.bambird.top](https://tally.bambird.top)

## 功能概览

### 首页与记账

- **首页**：月预算卡片、今日可用金额、预算/收支视角切换、分类预算展开、按日分组的账单流水
- **日期吸顶**：账单按日期分组，滚动时日期组头吸顶
- **按需加载**：首屏只加载当前月最近几天，向下滚动继续补日期、跨月自动接上一月，不一次性拉取全部历史
- **快捷记账**：悬浮记账按钮打开底部面板，支持支出/收入切换、一级分类九宫格、二级分类、自绘数字键盘、备注、账户、账本、日期时间、标签多选和账单配图
- **计入预算/计入收支**：单笔账单可分别控制是否占用预算、是否计入收支统计
- **账单详情**：点击任意账单可编辑金额、分类、账户、日期、备注、标签和配图；删除使用站内二次确认弹窗
- **搜索与明细页**：支持按备注、分类、子分类、账户和金额搜索；明细页支持月份切换、日历筛选、分类筛选和收支汇总
- **回到顶部**：首页滚动后显示回顶按钮

### AI 记账与助手

- **AI 一句话记账**：输入自然语言，例如「午饭 25 块」，调用 `/api/ai/parse` 解析分类、子类和金额并生成账单
- **语音输入**：支持浏览器语音识别（Edge / Chrome）直接转成一句话记账
- **AI 助手页**：聊天气泡、消息发送；带金额的消息可直接落账并返回回执卡片，统计类问题使用本地聚合回答
- **AI 开关**：可在设置页关闭 AI 功能；演示账号默认禁用 AI
- **失败兜底**：大模型调用失败时自动回落到本地规则解析，不影响手动记账

### 预算、统计与预算日历

- **预算管理**：按账本维护月预算、一级分类预算和未分类预算，展示已用、剩余、分类预算与超支状态
- **动态日预算**：支持「月预算剩余 ÷ 剩余天数」和固定日均两种口径，可在设置中切换
- **图表统计**：支持周 / 月 / 年视图，包含收入/支出 KPI、环形占比、分类明细、预算对照、趋势图、单笔排行和分类收支表
- **预算日历**：年度 12 个月总览，显示各月支出、收入或预算使用进度，可切换月份
- **收支日历**：明细页按天展示支出、收入和结余，支持回到本月

### 多账本、分类与标签

- **多账本**：支持切换账本、新建账本、改名、更换图标、设置月预算和分类预算；账本数据相互隔离
- **账本管理**：20 套账本图标，账本卡片可展开编辑和删除；默认账本不可删除，有账单的账本拒绝删除
- **分类管理**：预置支出 11 组、收入 8 组分类，支持新增、改名、删除二级分类；有账单引用的分类拒绝删除
- **标签管理**：支持新建、改色、改名、删除标签，并可按标签查看关联账单
- **分类详情/标签详情**：可查看该分类或标签下的账单列表

### 资产与账户

- **资产页**：展示净资产、总资产、总负债和资产走势；净资产 = 资产 − 负债
- **账户管理**：支持新增、编辑、删除账户，内置 16 套账户图标，按资金 / 信用 / 充值 / 理财分组
- **账户余额**：余额 = 初始余额 + 全部流水；账户下有账单时拒绝删除
- **账户详情**：展示账户余额及该账户下的账单明细

### 攒钱计划与定时记账

- **攒钱计划**：新建、编辑、删除目标，支持存入/取出、目标进度、截止日期（不可选择过去日期）和桌面端左右双栏编辑
- **定时记账**：支持按月设置 1–28 号自动生成账单，可启用/停用、立即执行、查看下次执行日期、编辑和删除

### 多用户与账号

- **账号体系**：注册、账号密码登录、退出登录、账号资料展示；后端提供个人资料与修改密码接口
- **演示账号**：一键创建临时演示账号并自动灌入演示数据，24 小时后由系统清理
- **博客账号关联**：可选接入 Halo 博客账号登录/绑定；默认关闭，不影响本地独立使用
- **数据隔离**：账单、账本、预算、分类、标签、账户、目标、定时任务和设置均按用户隔离
- **新手引导**：首次注册后可设置账本名称、账本图标、月预算和动态日预算口径

### 主题、导入导出与其他

- **深色模式**：跟随系统 / 浅色 / 深色三档，覆盖登录页、首页、弹层、详情页、管理页和桌面端
- **导入导出**：按日期范围导出 CSV 或 JSON；导入 JSON 时逐条校验，返回成功/失败数量及错误明细
- **完整恢复字段**：JSON 导出包含账单 ID、所属账本（ID + 名称）、创建时间、计入收支、标签、计入预算等字段，重新导入时尽量原样保留；导入标签不存在时自动补建标签管理项
- **数据重置**：支持清空全部账单，或重置账单与配置数据
- **帮助与协议**：内置帮助中心、用户协议、隐私政策、隐私政策摘要、AI 内容标识公告和个人信息收集清单
- **SPA 路由**：支持独立 URL、页面标题同步、浏览器前进后退、刷新恢复和 404 页面
- **离线兜底**：接口断开时首页可从 localStorage 恢复当月账单并显示「后端未连接」提示
- **响应式布局**：移动端底部弹层与桌面端居中浮层两套适配，支持键盘操作和焦点锁定

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 前端 | Vue 3.5、Vite 5.4、Axios、原生 CSS |
| 后端 | Java 11+（JDK 21 已验证）、Spring Boot 2.7.18、MyBatis 2.3.2 |
| 默认数据库 | H2 文件库（`backend/data/ledger.mv.db`） |
| 可选数据库 | MySQL 8（`mysql` profile） |
| 可选账号源 | PostgreSQL / Halo（只读校验博客账号） |
| 认证 | JWT + HttpOnly Cookie，兼容 `Authorization: Bearer` |
| AI | 火山方舟（可配置模型），失败自动回落本地规则解析 |

## 目录结构

```text
ledger-app/
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/iooi/ledger/
│       │   ├── auth/          JWT、密码哈希、Halo 博客账号
│       │   ├── common/        统一响应、异常处理、种子数据、演示账号清理
│       │   ├── config/        拦截器、跨域、AI 配置
│       │   ├── controller/    认证、账单、预算、分类、标签、账户、账本、攒钱、定时、设置、AI
│       │   ├── service/       业务逻辑
│       │   ├── mapper/        MyBatis 接口
│       │   ├── entity/ dto/   实体与传输对象
│       └── resources/
│           ├── application*.yml
│           └── db/            H2 / MySQL 建表与种子脚本
├── frontend/
│   ├── package.json
│   ├── vite.config.js
│   ├── public/icons/          分类、账户、账本和抽屉图标
│   └── src/
│       ├── components/        页面与弹层组件
│       ├── store/             ledger.js / auth.js / theme.js
│       ├── api/index.js       接口封装
│       ├── data/ utils/       分类、协议文档与工具
│       ├── router.js          路由、标题与历史记录
│       └── styles/app.css     全站样式
├── screenshots/               界面截图
├── start.bat / stop.bat       Windows 一键启动/停止
├── TEST-REPORT.md             测试记录
└── UI设计规范.md              界面设计约定
```

## 本地启动

### 环境要求

- Node.js 18+
- JDK 11+（推荐 JDK 21）
- Maven 3.8+（或使用 IntelliJ IDEA 内置 Maven）

### 启动后端（默认 H2）

```bash
cd backend
mvn spring-boot:run
```

默认端口 `8080`，首次启动会初始化分类模板和本地初始账号：

- 用户名：`bam`
- 密码：`Tally@2026`
- 本地 H2 数据文件：`backend/data/ledger.mv.db`（已加入 `.gitignore`）

也可以直接在登录页注册新账号。部署到公网前请修改初始账号密码，并设置独立的 `TALLY_JWT_SECRET`。

### 启动前端

```bash
cd frontend
npm install
npm run dev
```

打开 `http://localhost:5175`，开发服务器会把 `/api` 代理到 `http://127.0.0.1:8080`。

### Windows 一键启动

双击 `start.bat`，脚本会自动查找本机 JDK、Maven 和 npm，启动前后端并打开 `http://localhost:5175`；`stop.bat` 用于释放端口。

### 切换到 MySQL

先创建数据库：

```sql
CREATE DATABASE ledger DEFAULT CHARSET utf8mb4;
```

按需修改 `backend/src/main/resources/application-mysql.yml` 中的连接地址、账号和密码，然后运行：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

建表脚本为 `db/schema-mysql.sql`，如数据库已有数据，可将 `spring.sql.init.mode` 改为 `never`。

### 构建生产包

```bash
cd frontend && npm run build
cd ../backend && mvn -q -DskipTests package
```

前端产物在 `frontend/dist`，后端产物为 `backend/target/ledger-1.0.0.jar`。

## 配置项

配置文件位于 `backend/src/main/resources/application.yml`，常用项如下：

| 配置项 | 默认值 / 说明 |
| --- | --- |
| `server.port` | `8080` |
| `spring.profiles.active` | `h2`（可切换为 `mysql`） |
| `ai.provider` | `llm`；设置为 `rule` 时只使用本地关键词规则 |
| `ai.ark.api-key` | `${ARK_API_KEY:}`，从环境变量 `ARK_API_KEY` 读取 |
| `ai.ark.model` | `doubao-seed-evolving` |
| `ai.ark.base-url` | `https://ark.cn-beijing.volces.com/api/v3` |
| `ai.ark.timeout-ms` | `10000` |
| `tally.jwt-secret` | `${TALLY_JWT_SECRET:tally-local-dev-only-change-me}`，生产环境务必覆盖 |
| `tally.token-ttl` | `604800`（7 天，单位秒） |
| `tally.halo.enabled` | `false`，启用博客账号登录时设为 `true` |
| `tally.halo.url` | Halo PostgreSQL 连接串 |
| `tally.halo.username` | 只读数据库用户名 |
| `tally.halo.password` | `${TALLY_HALO_PASSWORD:}`，从环境变量读取 |

生产部署建议至少设置 `ARK_API_KEY` 和 `TALLY_JWT_SECRET` 两项环境变量。

## 主要接口

统一返回结构为 `{ code, msg, data }`，`code = 0` 表示成功；除登录相关接口外，请求需要携带登录 Cookie 或 `Authorization: Bearer <token>`。

| 分组 | 接口 |
| --- | --- |
| 认证 | `POST /api/auth/register`、`/login`、`/halo`、`/ticket`、`/demo`、`/logout`；`GET /api/auth/me`；`PUT /api/auth/profile`、`/ai`；`POST /api/auth/password`、`/onboard`、`/bind`、`/unbind` |
| 首屏聚合 | `GET /api/bootstrap` |
| 账单 | `GET /api/bills`、`/summary`、`/category-stat`、`/months`、`/range`、`/export`；`POST /api/bills`、`/import`；`PUT /api/bills/{id}`；`DELETE /api/bills/{id}` |
| 分类 | `GET /api/categories`；`POST /api/categories`；`PUT /api/categories/{subKey}`；`DELETE /api/categories/{subKey}` |
| 标签 | `GET /api/tags`；`POST /api/tags`；`PUT /api/tags/{id}`；`DELETE /api/tags/{id}` |
| 账户 | `GET /api/accounts`；`POST /api/accounts`；`PUT /api/accounts/{id}`；`DELETE /api/accounts/{id}` |
| 账本 | `GET /api/ledgers`；`POST /api/ledgers`；`PUT /api/ledgers/{id}`；`DELETE /api/ledgers/{id}` |
| 预算 | `GET /api/budgets`；`PUT /api/budgets/ledger`、`/cat` |
| 攒钱计划 | `GET /api/goals`；`POST /api/goals`；`PUT /api/goals/{id}`；`POST /api/goals/{id}/deposit`；`DELETE /api/goals/{id}` |
| 定时记账 | `GET /api/schedules`；`POST /api/schedules`；`PUT /api/schedules/{id}`；`POST /api/schedules/{id}/run`；`DELETE /api/schedules/{id}` |
| 设置 | `GET /api/settings`；`PUT /api/settings` |
| 数据 | `POST /api/data/clear-bills`、`/reset` |
| AI | `POST /api/ai/parse`、`/ask` |

账单金额采用带符号存储：支出为负，收入为正。

## 数据与异常约定

- 后端业务异常统一抛出 `BizException`，由 `GlobalExceptionHandler` 包装为 `{ code, msg }`；前端直接展示后端返回的中文提示。
- 删除保护：有账单引用的账户、二级分类、账本不允许删除；默认账本单独拦截。
- 账户名兜底：账单关联的账户名在账户表中不存在时，导入不报错，该条按未关联账户保存，并在导入结果返回 `unmatched` 数量。
- 账本兜底：导入优先按 `ledgerId` 匹配当前用户账本，匹配不到再按 `ledgerName`；都找不到时落到当前账本并在结果返回 `unmatchedLedger` 数量。
- 导入保留元数据：带 `id` 时保留原账单 ID（重复 ID 会报该行失败），带 `createdAt` 时保留创建时间，`countFlow` / `inBudget` 原样写入；标签按逗号拆分会自动补建不存在的标签管理项。
- 账本读写分离：不存在的账本 id 在读接口中回落到默认账本，写接口直接拒绝，避免数据写入错误账本。
- 导入导出：CSV 导出带 BOM，JSON 导入逐条校验，坏行不影响其他记录。
- 认证令牌优先放在 HttpOnly Cookie；命令行或自动化可用 `Authorization: Bearer`。

## 设计约定

- 移动端弹层全宽贴底、顶部 26px 圆角；桌面端居中浮层卡片，宽度约 468px
- 记账面板、账单详情、日期选择、分类/账户选择、导入导出和各类管理页保持同一套圆角、阴影和交互手感
- 汇总口径统一：首页、预算页、预算日历读取同一套预算数据；净资产由账户流水计算
- 图标使用 `public/icons/` 下的 WebP/PNG 资源；新增分类需同步 `src/data/categories.js` 和数据库种子脚本
- 账本图标清单在 `src/utils/bookIcons.js`，更换图标替换 `public/icons/books/` 下的同名文件即可

## 界面截图

| 首页 | 记账面板 |
| --- | --- |
| ![首页](screenshots/01-首页.png) | ![记账面板](screenshots/02-记账面板.png) |

| 侧边抽屉 | 桌面端面板 |
| --- | --- |
| ![侧边抽屉](screenshots/03-侧边抽屉.png) | ![桌面端面板](screenshots/04-桌面端面板.png) |

## 测试与文档

- `TEST-REPORT.md`：接口测试与前端端到端测试记录
- `UI设计规范.md`：界面视觉与交互约定
- `screenshots/`：主要页面截图
