# 记账 App（期末课程设计）

Vue 3 + Vite 5 前端，Spring Boot 2.7.18 + MyBatis + MySQL 后端。界面沿用 `记账UI设计规范.md` 定稿的移动端形态：底部弹层全宽贴底、顶部 26px 圆角、桌面端居中 468px 卡片。

## 目录

```
ledger-app/
├── backend/                 Spring Boot 服务（默认端口 8080）
│   └── src/main/
│       ├── java/com/iooi/ledger/
│       │   ├── controller/  BillController、CategoryController、AiController
│       │   ├── service/     BillService（汇总、分类统计）、AiParseRouter + Rule/LlmAiParseService（一句话解析）
│       │   ├── mapper/      MyBatis 接口
│       │   ├── entity/      Bill、Category
│       │   ├── dto/         BillForm、MonthSummary、CatGroup
│       │   └── common/      统一响应 R、异常处理
│       └── resources/
│           ├── application.yml / -h2.yml / -mysql.yml
│           └── db/          schema 与 data 脚本（H2 与 MySQL 各一份）
└── frontend/                Vue 3 工程（开发端口 5175）    ├── public/icons/        86 个 PNG 图标，命名 <subKey>.png / lv1_<catKey>.png
    └── src/
        ├── components/      TopBar、BudgetCard、RecordList、TabBar、ComposeBar、ComposeSheet、
        │                    AiSheet、SideDrawer、ChatPage、MePage、ProfilePage、
        │                    BillDetailSheet、DatePicker、PickSheet、StatPage、BudgetCalendar、
        │                    BudgetPage、LedgerSheet、NewBook、BookSwitch、CatManageSheet、
        │                    TagManageSheet、AssetSheet、AccountDetail、AddAccountSheet、
        │                    GoalSheet、SchedSheet、SettingSheet、IoSheet、DtPage
        ├── store/ledger.js  状态、分组、预算、分类统计、跨账本联动、localStorage 账单缓存与离线兜底
        ├── api/index.js     接口封装
        ├── data/            分类表、离线种子数据
        └── styles/app.css   全部样式（由原型整段抽出）
```

## 测试

接口与前端 e2e 的用例清单、运行结果和发现的问题都记在 `TEST-REPORT.md`。接口用例是 `.tools/apitest.ps1`，前端 e2e 在 `.tools/shot/check1~check10.js`，跑之前确保 8080 与 5175 都在。

## 启动

后端默认走 H2 内存库，启动即建表灌数据，不用装 MySQL。JDK 21 已验证通过，Spring Boot 2.7.18 同样支持 JDK 11/17。

### Windows 一键跑（推荐）

双击 `start.bat`：它会清掉 8080/5175 上的旧进程、拉起后端和前端、15 秒后自动打开 http://localhost:5175 。关掉弹出的两个黑窗口即停服务，也可以双击 `stop.bat` 只释放端口。

`start.bat` 会自己找 JDK、Maven（PATH 里没有就用 IDEA 内置那份）、npm（PATH 里没有就用本机的 Node 目录），路径不匹配时改脚本开头几个变量即可。

### Windows 手动

```powershell
# 1. 后端：命令行没装 Maven 时，直接用 IDEA 内置的那份
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
$mvn = "C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.4\plugins\maven\lib\maven3\bin\mvn.cmd"
cd C:\Users\bam\Doubao\chats\2026-12-07\new-chat\ledger-app\backend
& $mvn spring-boot:run

# 2. 前端（另开一个终端）
cd C:\Users\bam\Doubao\chats\2026-12-07\new-chat\ledger-app\frontend
npm install
npm run dev
```

`%USERPROFILE%\.m2\settings.xml` 已配好阿里云镜像，依赖从 `maven.aliyun.com` 拉，不用等中央仓库。

用 IDEA 的话更省事：打开 `ledger-app/backend` 当 Maven 工程，Project SDK 选 21，在 `LedgerApplication` 上直接运行。

### macOS / Linux

```bash
export JAVA_HOME=/path/to/jdk-21
cd backend && mvn spring-boot:run

cd frontend && npm install && npm run dev
```

打开 http://localhost:5175 ，`/api` 已代理到 8080。端口写在 `vite.config.js` 的 `server.port`（用 5175 是为了避开本机以前占用 5173 的项目），`server.host` 开了双栈，`127.0.0.1` 和 `localhost` 都能进。

切 MySQL（两种系统通用）：先建库 `ledger`，再

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

连接串在 `application-mysql.yml`，默认 `root/root`，脚本用 `db/schema-mysql.sql`、`db/data-mysql.sql`。

## 一句话记账的 AI 配置

`application.yml` 里的 `ai` 段就是全部开关，改完重启后端生效：

| 键 | 当前值 | 说明 |
| --- | --- | --- |
| `ai.provider` | `llm` | `llm` 走火山方舟，`rule` 只走本地关键词表（离线、零延迟） |
| `ai.ark.api-key` | `${ARK_API_KEY:}` | 从环境变量 `ARK_API_KEY` 读取；未配置时 `llm` 失败会自动回落到规则表 |
| `ai.ark.model` | `doubao-seed-evolving` | 要填带日期后缀的调用名，产品名会 404；现用的是 500 万 token 资源包（有效到 2027-01-09） |
| `ai.ark.base-url` | `https://ark.cn-beijing.volces.com/api/v3` | 代码里拼 `/chat/completions` |
| `ai.ark.timeout-ms` | `10000` | 超时即放弃，自动交给规则表 |

请求体固定带 `response_format=json_object`、`thinking=disabled`、`max_tokens=200`。关掉思维链是关键：同一句话从 3.8 秒降到 1.2 秒，字段结果一致。问答那条（`/ai/ask`）另外把 `max_tokens` 放到 300、`temperature` 放到 0.8，文案才不像模板。

分类枚举每次都从 `category` 表现查后拼进提示词，加一级/二级分类不用改提示词；模型只负责挑 `catKey`/`subKey` 和抽金额，中文名由后端按枚举回填，避免它自己编。`catKey` 传中文名、只传二级名都能被 `normalize()` 兜回来；真给了不存在的分类才抛异常，`AiParseRouter` 接住后回落规则表，前端面板不会报错。

任一环节失败（key 失效、欠费、限流、超时、返回非 JSON）都只打一条 `WARN ... 改用规则兜底`，功能不受影响。演示前想彻底不依赖网络，把 `ai.provider` 改成 `rule` 即可。

## 接口

统一返回 `{code,msg,data}`，`code=0` 为成功。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/bills?year=2026&month=12` | 某月账单列表 |
| GET | `/api/bills/range?from=2026-01-01&to=2026-12-31` | 日期区间账单，统计页与预算日历用 |
| GET | `/api/bills/summary?year&month` | 收入、支出、结余、笔数、预算剩余、日均 |
| GET | `/api/bills/category-stat?year&month` | 分类统计 |
| GET | `/api/bills/months` | 有记录的月份 |
| POST | `/api/bills` | 新增 |
| PUT | `/api/bills/{id}` | 修改 |
| DELETE | `/api/bills/{id}` | 删除 |
| GET | `/api/categories?ledger=1` | 分类表（pay 11 组 / inc 6 组）；带 ledger 时 pay 只返回该账本绑定的分类，inc 始终全量 |
| POST | `/api/ai/parse` | 一句话解析成「分类 + 子类 + 金额」 |
| GET | `/api/ledgers` | 账本列表，含 `icon`、`budget`、`cats[]` |
| POST | `/api/ledgers` | 新建账本，body `{"name":"健身","icon":"bk_gym","budget":2000,"catBudgets":[{"catKey":"canyin","amount":600}]}` |
| PUT | `/api/ledgers/{id}` | 改名 / 换图标 / 改预算 / 重设分类预算，只传要改的字段 |
| DELETE | `/api/ledgers/{id}` | 删除账本（默认账本、里面还有账单都会被拒绝） |

`amount` 存带符号金额：支出为负、收入为正。

## 异常处理

业务层只做一件事：发现问题就 `throw new BizException("人话提示")`。`GlobalExceptionHandler` 接住后包成 `{code:500,msg}`，前端 axios 拦截器把 `msg` 塞进 `Error.message`，页面 `catch` 后 toast 出来——所以界面上那句话就是后端写的那句，中间没有第二套错误码映射。参数校验失败（`@Valid`）和兜底异常也走同一个出口，兜底会额外打一条 `ERROR unexpected error` 日志。

**账本 id 的读写分开**：读接口（账单列表、汇总、预算总览）拿到不存在的账本 id 就回落到默认账本，页面不至于空白；写接口（改账本预算、改分类预算、记一笔、批量导入）走 `LedgerService.require()`，账本不存在直接报「账本不存在或已删除」，否则一本账刚被删，另一处的写就会把数据落到总账本上。

**删除保护**：外键还被人引用时不允许直接删，必须先改绑到别的对象。

| 对象 | 拦截条件 | 提示 |
| --- | --- | --- |
| 账户 | `bill.account = 该账户名` 的笔数 > 0 | 这个账户下还有 N 笔账，先改账户再删 |
| 二级分类 | 该二级分类下的账单笔数 > 0 | 这个分类下还有 N 笔账，先改分类再删 |
| 账本 | 账本下的账单数 > 0；默认账本额外单独拦 | 这个账本里还有账单，先清空再删 / 默认账本删不了 |

删账本时会连它的 `budget_cat` 一起清掉，不留悬空的分类预算。

账户这条是实际踩过坑之后确认的：账单只存账户名字符串，早期演示数据里写的是「银行卡」，而账户表里叫「工商银行 (6893)」，两者对不上，`countByAccount` 数出来是 0，拦截等于没生效，账户删掉之后那批账单就成了孤儿（点开详情能显示名字，但找不到账户、没有图标）。

**账户名的兜底**：`BillService.verifiedAccount()` 统一做校验——名字必须在 `account` 表里精确存在，否则和「不关联已有账户」一样存 `null`。这样导入带陌生账户名的 JSON 不会报错（不影响其它行），那几笔会存成未关联，详情页显示灰色「未选择」，不参与任何账户余额；导入接口另外返回 `unmatched` 计数，前端在结果里用一行橙字说明有几条的账户名没对上。

其余常见提示：金额 ≤ 0（记账面板就地拦）、分类名超过 8 个字、二级分类重名、账户/分类/账单已删除、账本名为空或超 20 字、AI 解析拿到不存在的分类（内部接住后回落规则表，前端不报错）。

## 已实现

- **四个页面齐了**：记账（record）、助手（chat）、我的（me）、用户信息（profile），顶栏按钮和底部 Tab 随页切换，`profile` 页隐藏顶栏与 Tab、用页面内返回键
- 首页：月预算卡片（环形进度、今日可用）、预算/收支切换、分类预算展开、按日分组的流水
- 记账：支出/收入切换、一级九宫格 + 二级子类、自绘数字键盘（两位小数）、备注、日期账户账本三项、再记一笔、**计入预算开关**（关掉后这笔只进支出总额，不占月预算额度）
- AI 记账面板：三个提示词、一句话记账（走 `/api/ai/parse`）、与手动记账互切
- 助手页：聊天气泡、发送消息；带金额直接落成账单并回执，问「餐饮花了多少 / 本月账单」用本地聚合回答，其它问题给能力说明
- 我的页：用户卡与标签、账本管理、数据与偏好（**导出 JSON 真能下文件**、导入逐条校验，坏行只跳过自己）
- 用户信息页：账号资料、开始记账日期、默认账本、退出登录
- 侧边抽屉：本月记录/收入/连续天数概览、8 格快捷操作（新增记录、导入 JSON、导出数据、AI 小结、重复检查等真能用）、记账设置 4 行
- **账单详情**：点任意一条打开，能改分类（一级九宫格 + 二级）、金额、账户、日期时间、备注、计入预算，保存走 `PUT /api/bills/{id}`，也能直接删；长按记录弹「编辑 / 再记一笔 / 删除」
- **日期时间选择**：月历翻页、今天与选中态、时间按小时/5 分钟步进，记账面板和账单详情共用
- **分类与账户选择层**：11 个一级分类 → 二级 5 列网格、返回上一级，账户可选微信 / 支付宝 / 工商银行 / 现金 / 信用卡
- **统计页**：月 / 年 / 自定义三种粒度，KPI、环形占比（支出收入可切）、分类明细与占比条（看本月支出时右侧多一列「预算 ¥x」，超支标红）、按日或按月的柱状走势、单笔排行、分类收支对照表；点排行里的任一笔直接进详情
- **预算日历**：点顶部月份打开，12 个格显示各月收支与预算进度，选中即切月
- **记账明细全屏页**：首页「记录明细」进去，月份翻页、今天回本月、分类筛选、日历筛选（每格显示当天支出、金额越大颜色越深）、支/收/结余汇总、按日分组、点任意一笔进详情
- **首页搜索**：顶栏放大镜进明细页并展开搜索框，按备注 / 分类 / 子类 / 账户 / 金额过滤，搜索时日历让位，清空即复原
- **多账本**：顶栏账本名打开切换层，可切换、进「账本管理」；两个账本数据完全隔离，记账与统计都按当前账本走。每本账有独立图标（`/icons/books/bk_*.png`，共 20 套用途图标）、月预算、可用分类与分类预算，账本管理页里点卡片展开就能改名 / 换图标 / 两步删除，卡片上的预算条与「分类预算 N 项 · 预算管理 ›」直达预算页
- **预算只有一套数**：账本的 `ledger.budget` 是唯一来源，首页那张卡、预算管理页、账本管理页、设置页读写的都是它；`budget_cat` 是分类预算，首页展开的分类预算、预算页的列表、新建账本时填的分类预算共用一个表。首页收支视角的「净资产」从账户流水算，不再是月结余
- **新建账本引导**：一屏面板。顶部 20 个用途图标分两行、横向滑动（选中项自动把名字填成「健身账本」这类，可改）；中间字段卡填名称与月预算；下面「分类预算」默认为空、可整块跳过，点「+ 添加」从分类图标墙里挑一个，成行填金额、可单独移除，标题右侧实时显示合计（超过月预算标红）；底部一次创建，建完直接切到新账本
- **账单配图**：详情里选图，前端压到长边 900 / 质量 0.72 存 dataURL，可预览、可移除
- **语音记账**：AI 面板麦克风按钮，调浏览器语音识别（Edge / Chrome），识别结果直接走一句话记账
- **首页交互**：按日分组增量加载（首屏 3 天，滑到底续补 3 天），本月滑完再按月份往上接，滑到哪个月才拉哪个月，一进首页不碰历史数据；滚动后右下角「回到顶部」
- 删除：记录行 480ms 长按后确认删除
- **localStorage 本地保存**：当前账单按月镜像到 `ledger.bills.<账本ID>.<年-月>`，同时保存当前账本、主题和 AI 对话；后端接口断线时首页从 localStorage 恢复账单并显示「后端未连接」提示

## 当前版本补充

旧版 README 的「未实现」清单已过时，下面这些能力在当前版本已实现：

- **登录与多用户**：支持注册、账号登录、退出登录、博客账号绑定与演示账号；数据按用户隔离，账本用于同一用户内的分账管理。
- **账户管理**：资产页可新增 / 编辑 / 删除账户，16 套图标、四类账户（资金 / 信用 / 充值 / 理财），余额 = 初始余额 + 全部流水；账户下有账单时拒绝删除（见「异常处理」）。
- **首页日期头吸顶**：按日分组滚动时由 `.day-head` 吸顶；旧原型中的 `.day-float` 已不再使用。

## 说明

- 演示口径：月预算 3000 元，库里有 2025-07 至 2026-12 共 18 个月、1845 笔演示流水（月均支出约 2900，12 月至 13 号 ¥886.14、预算剩 ¥2,113.86）。空库首次启动不预置账单，只有分类、三个账户（微信 / 支付宝 / 现金）、3000 预算这些基础数据；要演示流水就重跑 `.tools\data3.js`（会先清空再灌，执行前先 `GET /api/bills/range` 备份）
- 图标引用统一走 `/icons/...`，新增分类要同时改 `src/data/categories.js`、`db/data-h2.sql`、`db/data-mysql.sql`
- 账本图标清单在 `src/utils/bookIcons.js`（20 项，key 与文件名对应），换图只需替换 `public/icons/books/` 下的同名 PNG；账本没存 icon 或图丢了，`BookIcon` 会退化成首字色块

