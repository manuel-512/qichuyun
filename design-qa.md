# 产品界面设计 QA

## 基准与实现

- source visual truth: `design-reference/concepts/selected-login-light-atrium.png`
- implementation screenshot: `design-reference/implementation/login-desktop-1440x1024.png`
- comparison evidence: `design-reference/implementation/login-comparison.png`
- viewport: 1440 × 1024
- state: 默认密码登录
- browser: Microsoft Edge（Playwright `channel: msedge`）

## 对照结论

全屏并排对照覆盖了完整首屏，因此无需额外裁切局部对照。表单、品牌区和右侧氛围区均在同一视口中可见；交互状态另以独立截图验证：

- `login-sms-desktop.png`
- `login-app-panel-desktop.png`
- `login-register-desktop.png`
- `login-forgot-desktop.png`
- `login-mobile-390x844.png`

## 检查项

- typography: 标题层级、正文密度与参考稿一致，中文可读性良好。
- spacing: 左侧表单采用稳定单列节奏；右侧三张能力卡围绕中心品牌分布，无重叠或裁切。
- colors: 延续原项目紫色主色，辅以低饱和珊瑚色和薄荷色；背景光晕克制。
- assets: 使用项目真实 Logo 和现有图标库，没有 emoji、占位图或手绘 SVG。
- copy: 登录、短信、注册、找回密码、微信登录与下载入口均保留原业务语义。
- responsiveness: 1440 × 1024 与 390 × 844 均无横向或纵向页面滚动；移动端隐藏纯氛围区并保留完整登录能力。
- accessibility/interactions: 所有可操作元素使用 button/input 语义；密码/短信切换、验证码、记住我、忘记密码、注册、微信和 App 下载入口均保留。Edge 捕获的全部状态 console/page errors 均为 0。
- performance: 氛围视觉由 CSS 渐变、边框和现有小体积资源构成；移除了鼠标跟随、3D 视差和打字机运行时逻辑。模式切换过渡缩短至约 0.22 秒，并移除了表单旧的延迟入场动画。

## 可接受差异

- 实现使用真实彩色企业 Logo，而非概念稿中的单色紫色标志，这是品牌一致性约束。
- 右侧能力卡使用语义化 HTML 和现有图标，而非概念稿的装饰性线稿，以降低资源和维护成本。
- 验证码为后端动态内容，因此每次截图字形不同。

## 修正记录

- 修正 `.form-section` 为纵向布局，避免第三方登录入口与表单并排。
- 收紧移动端间距，确保 390 × 844 单视口完整呈现。
- 修复注册/找回密码切换时旧动画造成的短暂空白。
- 验证注册、找回密码、短信登录和 App 下载面板的最终稳定状态。

## 工作台与全局框架 QA

### 基准与实现

- source visual truth path: `design-reference/concepts/selected-02-today-workflow.png`
- implementation screenshot path: `design-reference/implementation/dashboard-desktop-1440x1024.png`
- viewport: 1440 × 1024
- state: 已登录、今日工作流默认“全部”筛选
- full-view comparison evidence: `design-reference/implementation/dashboard-comparison.png`
- focused region comparison evidence: `design-reference/implementation/dashboard-workflow-comparison.png`
- responsive evidence: `design-reference/implementation/dashboard-mobile-390x844.png`
- interaction evidence: `dashboard-ai-tab-desktop.png`、`dashboard-search-dialog-desktop.png`
- regression evidence: `shell-customer-list-desktop.png`、`shell-attendance-desktop.png`

### Findings

- P0/P1/P2: 无未解决项。
- fonts and typography: 采用项目现有中文字体栈，标题、数字、标签与正文形成清晰层级；小字号内容在局部对照中仍可辨识，无异常换行或截断。
- spacing and layout rhythm: 侧栏、64px 顶栏、34px 标签栏、五列数据卡、主工作流与右侧辅助栏关系稳定；1440px 与 390px 均无横向溢出。
- colors and tokens: 延续现有紫色品牌主色，状态色仅用于统计、风险和操作反馈；表面层级以低对比边框替代重阴影。
- image quality and assets: 使用项目真实 Logo 与 Element Plus/现有 SVG 图标组件；没有 emoji、占位图片、手绘 SVG 或假头像。
- copy and content: 保留真实统计、待办、AI 跟进、沉默客户、计划和快捷入口文案；未用概念稿中的假数据覆盖后端数据。
- interactions and accessibility: 工作流筛选、AI 刷新、风险天数、全局搜索、计划增删改、快捷跳转及侧栏路由仍连接原方法；按钮和输入保持语义化与焦点状态。
- responsive: 移动端折叠侧栏、统计卡两列、工作流单列；页面按业务内容自然滚动，未出现遮挡或裁切。
- regression: Edge 打开客户列表、考勤统计和工作台的全部捕获状态，console/page errors 均为 0；原权限菜单、标签页和业务图表正常渲染。

### 可接受差异

- 概念稿只展示三张统计卡，实现保留项目原有五张统计卡，避免隐藏出勤和薪资信息。
- 概念稿使用五条示例任务；实现严格展示接口当前返回的三条 AI 建议，待办和风险为空时显示真实空状态。
- 全局标签页继续保留，以维持现有多页工作方式；仅收敛了视觉重量。

### 本轮修正

- 将浮动玻璃侧栏改为稳定的扁平导航框架，但未改权限与路由生成逻辑。
- 工作台重排为统计概览、筛选式工作流、AI 建议、今日计划、客户风险和快捷入口。
- 全局搜索增加可点击搜索框与 `Ctrl K` 快捷键，继续复用原搜索弹窗和路由数据。
- 用真实数据与空状态替代概念稿示例内容，并验证代表性业务页未受布局调整影响。

## 客户管理页 QA

### 基准与实现

- source visual truth path: `design-reference/concepts/direction-02-customer-management.png`
- implementation screenshot path: `design-reference/implementation/customer-desktop-1440x1024.png`
- viewport: 1440 × 1024
- state: 已登录、默认客户视图、数据洞察收起
- full-view comparison evidence: `design-reference/implementation/customer-comparison.png`
- focused region comparison evidence: `design-reference/implementation/customer-table-comparison.png`
- responsive evidence: `design-reference/implementation/customer-mobile-390x844.png`
- interaction evidence: `customer-advanced-filters-desktop.png`、`customer-ledger-desktop.png`、`customer-insights-desktop.png`、`customer-add-dialog-desktop.png`、`customer-detail-dialog-desktop.png`

### Findings

- P0/P1/P2: 无未解决项。
- fonts and typography: 客户名称、联系人、行业、状态和辅助信息使用清晰的三级文字层级；表头与标签在局部对照中可辨识，无异常换行。
- spacing and layout rhythm: 首屏从“图表优先”调整为“客户操作优先”；标题、四项统计、基础筛选、管理工具、状态标签和列表形成稳定纵向节奏。
- colors and tokens: 复用工作台紫色品牌主色，橙色、绿色和红色仅保留给导出、导入、风险与删除等语义操作。
- image quality and assets: 公司图标使用 Element Plus 图标，真实厂房图片与图片预览逻辑保持原样；未增加占位图、emoji 或手绘 SVG。
- copy and content: 使用接口返回的 1,928 条真实客户及原始字段，不以概念稿示例客户覆盖业务数据。
- interactions and accessibility: 基础/高级筛选、客户状态筛选、客户视图/完整台账切换、数据洞察、导出、台账导入、变更日志、新增、详情、修改和删除入口均保留；全部使用现有方法及权限指令。
- responsiveness: 390px 下统计卡两列、筛选单列，表格允许组件内部横向查看；页面无横向文档溢出。
- regression: Edge 验证 7 个页面/状态，全部 table rows=10，console/page errors=0；新增和详情弹窗可正常打开，未执行任何写入或删除操作。

### 可接受差异

- 概念稿右侧包含“今日任务”和 AI 建议，但当前客户页没有对应稳定接口；为避免伪造业务状态，本轮不添加假数据侧栏。
- 概念稿仅展示精简字段；实现新增“客户视图”作为默认，同时保留可切换的“完整台账”，保证所有原字段继续可用。
- 四张分布图默认收起到“数据洞察”，降低首屏负担，但没有删除图表和统计逻辑。

### 本轮修正

- 新增客户页标题区、客户统计概览、基础/高级筛选切换和客户状态标签。
- 新增紧凑客户视图，同时完整保留原嵌套台账表格。
- 将危险的超级管理员测试清空入口收纳到“更多管理”，避免与日常操作并列。
- 验证移动端、洞察图表、筛选展开、完整台账、新增与详情弹窗。

## 全项目 UI 升级与回归 QA

### 范围与证据

- 页面清单与审计报告：`design-reference/full-ui-audit.md`
- 优化前截图：`design-reference/audit-before/`
- 全局规范落地截图：`design-reference/audit-after-global/`
- 最终回归截图：`design-reference/audit-final/`
- 六组全量前后对照：`design-reference/audit-final/comparison-01.png` 至 `comparison-06.png`
- 路由清单：`design-reference/audit-final/route-audit-manifest.json`
- 浏览器与视口：Microsoft Edge，1440 × 1024，当前管理员权限

### 覆盖结果

- 当前权限下 54 / 54 条动态及固定路由均成功打开。
- 登录回跳 0，404 跳转 0，浏览器 console/page error 0。
- 覆盖考勤 11 页、客户 8 页、销售与 AI 5 页、工资 4 页、系统管理 14 页、系统监控 6 页、开发工具 3 页，以及工作台、个人中心和通知页。
- 生产构建通过；未新增运行时图片、字体、动画库或重型视觉依赖。

### 设计一致性检查

- 统一品牌主色、页面底色、文字层级、卡片边框、圆角和轻量阴影。
- 统一 Element Plus 按钮、输入框、选择器、表格、分页、弹窗、抽屉、标签、空状态及焦点态。
- 统一标准 CRUD 页的筛选区、工具栏、表格和分页组合，并补充移动端单列规则。
- 销控、销售业绩、AI 销售副驾、考勤统计、地图、工资计算和工资报表保留业务图表与状态色，同时收敛外层容器和交互品牌色。
- 支持 `prefers-reduced-motion`；移除不必要的悬浮位移动画和全局渐变主按钮。

### 功能保护检查

- 未修改接口地址、请求参数、响应映射、数据模型和后端服务。
- 未修改路由结构、动态菜单、权限指令、角色判断和标签页机制。
- 未修改 Pinia 状态、表单校验、审批流程、业务计算或按钮事件。
- 回归过程只执行读取、筛选、路由切换和截图，不执行新增、修改、删除、审批、导入等写操作。

### 已知边界

- Druid、Swagger 等嵌入式或外部工具页仅统一宿主框架；第三方内容本身不做侵入式改造。
- 本轮验证覆盖当前管理员权限可访问路由；其他角色的可见菜单继续由现有权限体系决定。

## P0 页面专项设计稿落地 QA（2026-06-25）

### 范围

- 销控看板：`ruoyi-ui/src/views/system/building/index.vue`
- AI 厂房获客：`ruoyi-ui/src/views/agent/factoryLeads/index.vue`
- 销售跟进工作台：`ruoyi-ui/src/views/agent/sales/index.vue`
- 招商日报：`ruoyi-ui/src/views/system/salesDailyReport/index.vue`
- 跟进记录：`ruoyi-ui/src/views/system/follow/index.vue`
- 客户画像：`ruoyi-ui/src/views/system/customer/portrait/index.vue`
- 员工档案：`ruoyi-ui/src/views/system/employee/index.vue`

### 实施原则检查

- 未修改后端接口、请求参数、响应模型、权限指令、路由架构或业务状态流转。
- 页面结构只新增只读概览条/结论条/运营台头部；按钮事件、表单字段、表格数据源、抽屉弹窗和原方法保持原样。
- 样式全部限制在对应页面 scoped 范围内，延续全局紫色品牌、柔和灰底、白色卡片、轻阴影和低饱和状态色。
- 销控看板保留楼栋/楼层/房号/状态矩阵，不改成泛化大屏。
- 登录态真实 token 受限时，截图回归使用前端请求拦截 mock，只验证页面路由、布局、样式和渲染稳定性，不替代真实后端数据验收。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- P0 截图脚本：`design-reference/capture-p0-implementation.mjs`
- P0 截图目录：`design-reference/audit-p0-implementation/`
- P0 总览图：`design-reference/audit-p0-implementation/p0-contact-sheet.png`
- P0 manifest：`design-reference/audit-p0-implementation/p0-implementation-manifest.json`

### P0 回归结果

- `/building/board`：OK，console/page errors 0。
- `/factory-leads`：OK，console/page errors 0。
- `/sales-agent/workbench`：OK，console/page errors 0。
- `/salesDailyReport/dashboard`：OK，console/page errors 0。
- `/customer/follow`：OK，console/page errors 0。
- `/customer/portrait`：OK，console/page errors 0。
- `/system/employee`：OK，console/page errors 0。

### 结论

P0 页面专项 UI 优化已完成，生产构建通过，7/7 个 P0 页面截图回归成功。当前实现保留既有功能架构与业务逻辑，仅提升视觉层级、页面氛围、卡片质感和首屏阅读顺序。

final result: passed

## AI 销售副驾自由对话与上下文边界修正 QA（2026-06-26）

### 目标

修正 AI 销售副驾被“今日优先客户”隐性锁定的问题：小云默认应支持自由对话，用户可以直接询问销售策略、客户分析、话术生成和今日工作安排；只有当用户主动点击客户、带入推荐客户或选择通话时，才把客户/通话作为对话上下文。

### 本次调整

- 拆分“推荐预览客户”和“真实对话上下文”：
  - `previewWorkbenchCustomer`：仅用于右侧推荐客户预览。
  - `chatContextCustomer`：仅来自用户主动选择的 `selectedCustomer`，才会影响对话上下文。
  - `displayCurrentCustomer`：用于右侧展示，优先展示已选客户，否则展示推荐客户。
- 中间主舱默认显示“自由对话模式”，不再默认围绕第一条今日优先客户展开。
- 点击左侧客户后不再自动覆盖输入框，避免把用户自由输入强行改成客户跟进问题。
- 输入区提示改为“默认自由对话；主动选择客户或通话后，才会带入对应上下文”。
- 右侧标题在未选客户时显示“推荐客户”，选中后才显示“当前客户”，降低误导。
- 快捷提问常态只展示 2 个，减少输入区上方拥挤。
- 右侧最近通话空态压缩，不再用大空态图占据页面高度。
- 右侧分数展示优先使用 `aiScore`，减少“AI评分”和“推荐分”视觉不一致。

### 功能保护

- 未修改后端接口、请求路径、权限、路由或业务写入逻辑。
- `sendMessage()` 仍只在 `selectedCustomerId` 存在时传递 `customerId`；默认自由对话不会自动带入今日推荐客户。
- `generateDraft()` 仍要求用户已选择客户，保持草稿生成业务边界不变。
- 改动集中在 `ruoyi-ui/src/views/agent/sales/index.vue` 的展示层、computed 分工和 scoped CSS。

### 验证证据

- `npm run build:prod`：通过。
- P0 截图回归：7/7 页面 OK，console/page errors 0。
- 最新截图目录：`D:\biancheng\gongsi\RuoYi-Vue\design-reference\sales-agent-free-chat-fix-v1\`
- 最新页面截图：`D:\biancheng\gongsi\RuoYi-Vue\design-reference\sales-agent-free-chat-fix-v1\sales-agent-workbench.png`

final result: passed

## AI 销售副驾 Copilot 主舱版落地 QA（2026-06-26）

### 目标

根据用户确认的「Copilot 主舱版」设计稿，继续优化 AI 销售副驾页面：中间「与小云协作」成为主操作区，左侧只承载今日优先客户与历史会话入口，右侧只承载当前客户上下文与下一步建议；避免多个卡片各自上下滚动、默认欢迎语重复占位、输入区被首屏压到不可见。

### Source visual truth path

`C:\Users\manual\.codex\generated_images\019eecd8-d19f-7b42-aeaa-007c3be42b96\ig_0e48cac83043b09c016a3ddba6d67c8191ab9ede6bbb4626ac.png`

### Implementation screenshot path

`D:\biancheng\gongsi\RuoYi-Vue\design-reference\sales-agent-copilot-cockpit-v1\sales-agent-workbench.png`

### Viewport / state

- Viewport：1440 × 1024，light theme。
- State：登录态 QA mock；销售副驾开启；有今日优先客户、有当前客户上下文、有右侧下一步建议。
- Full-view comparison evidence：`D:\biancheng\gongsi\RuoYi-Vue\design-reference\sales-agent-copilot-cockpit-v1\sales-agent-comparison.png`
- Focused region comparison evidence：本次主要风险集中在首屏信息层级、三栏宽度、对话输入区是否露出；全屏对比已足够判断。未发现需要单独局部放大的 P0/P1/P2 问题。

### 本次调整

- 中间区从「聊天陪衬」调整为「主舱协作区」：顶部加入当前建议客户条，正文内保留推荐跟进策略，输入区与快捷提问并入中间对话区。
- 首屏隐藏默认欢迎消息，避免与新的推荐策略卡重复展示；真实用户消息、历史会话消息、流式回复和草稿消息仍按原逻辑渲染。
- 左侧优先客户列表保留真实 `priorityRows` 数据来源，操作按钮继续复用 `selectCustomerContext(item)` 与 `selectCustomerAndGenerateDraft(item)`。
- 右侧上下文默认使用 `activeWorkbenchCustomer` 做预览，不自动改写 `selectedCustomerId`；只有用户点击查看依据或生成开场白时才进入原业务动作。
- 压缩左右栏和上方策略区密度，让 1440 × 1024 下中间输入框完整露出，避免页面首屏出现大块空白或多个卡片小滚动条。
- 补齐 P0 截图脚本中销售副驾相关 QA mock，使设计回归可以稳定覆盖有数据态；该脚本只用于截图验证，不改变业务运行链路。

### 功能保护

- 未修改路由、权限、后端接口、请求参数、响应模型、状态流转、采纳/归档/人工确认/生成草稿/通话加载等业务逻辑。
- 未新增运行时依赖、字体、图片资源或第三方动画库。
- 页面代码改动集中在 `ruoyi-ui/src/views/agent/sales/index.vue` 的展示结构、只读 computed 与 scoped CSS。
- 截图验证改动集中在 `design-reference/capture-p0-implementation.mjs`，仅服务设计 QA。

### QA findings

- P0：无。
- P1：无。
- P2：无。
- P3 follow-up：实现图与设计稿仍存在 Ruoyi 全局框架约束差异，例如现有左侧菜单更宽、顶部标签栏存在；这些属于项目壳层差异，未作为本次页面内部优化阻塞项。

### Required fidelity surfaces

- Fonts and typography：沿用项目现有字体栈与 Element Plus 字体渲染，标题/卡片/按钮层级已按设计稿的重字重与紧凑小字进行调整。
- Spacing and layout rhythm：三栏比例已调整为中间主舱优先；策略卡、快捷提问、输入区高度压缩后，首屏阅读节奏更接近设计稿。
- Colors and visual tokens：继续使用原紫色主色体系，辅以淡紫背景、白色卡片、浅边框和柔和阴影，未引入偏离项目品牌的新色系。
- Image quality and asset fidelity：本页没有新增独立图片资产；图标仍使用现有 Element Plus 图标体系与文本徽标，未添加 CSS 伪造图片资产。
- Copy and content：页面文案围绕真实业务字段展示；QA mock 只用于截图态，不写入生产逻辑。

### Verification

- `npm run build:prod`：通过。
- P0 截图回归：7/7 页面 OK，console/page errors 0。
- 最新截图目录：`D:\biancheng\gongsi\RuoYi-Vue\design-reference\sales-agent-copilot-cockpit-v1\`

### Patches made since previous QA pass

- 增加 `renderedMessages`，避免首屏重复显示默认欢迎消息。
- 调整 Copilot 主舱三栏 grid、策略区、快捷提问与输入区密度。
- 扩展 P0 截图脚本的销售副驾 mock 数据覆盖。

final result: passed

## AI 销售副驾中间主角化布局 QA（2026-06-26）

### 目标

根据用户反馈，修正“与小云对话”在三栏工作台中像陪衬的问题：默认态应让中间对话区成为主要工作区，左侧仅承担客户/历史索引，右侧上下文仅在选中客户后出现，避免多个卡片抢占注意力或造成首屏内容被隐藏。

### 本次调整

- 默认未选择客户时改为两栏布局：左侧索引 + 中间对话主区；右侧“当前客户/最近通话”等上下文面板仅在 `selectedCustomerId` 存在时渲染。
- `displayCurrentCustomer` 不再自动回退到第一条推荐客户，避免未选客户时右侧出现“像已选择”的预览态。
- 将快捷提问收进中间输入区上方，减少左侧卡片堆叠，并让“问小云”成为页面核心动作。
- 移除右侧闭环统计与下一步建议在默认视觉中的展示，用 `showSecondaryContextCards` 作为显式 UI 开关保留后续恢复空间。
- 顶部“待确认事项”卡片增加点击/键盘入口，保证右侧闭环卡片降级后，人工确认入口不丢失。
- 重新收敛中间消息区高度，让快捷提问、输入框、生成草稿和发送按钮在首屏直接可见。

### 功能保护

- 未修改后端接口、请求参数、客户选择、对话、草稿生成、通话加载、人工确认、采纳/归档等业务方法。
- 本次变更集中在模板展示条件、顶部入口增强和 scoped CSS 布局权重。
- P0 页面回归截图 7/7 通过，console/page errors 0。

### 验证证据

- 构建：`npm run build:prod` 通过。
- 最新截图目录：`design-reference/sales-agent-center-stage-v5/`
- AI 销售副驾截图：`design-reference/sales-agent-center-stage-v5/sales-agent-workbench.png`

final result: passed

## AI 销售副驾自然阅读与中间主区占比修正 QA（2026-06-26）

### 目标

根据用户再次反馈，修正上一轮为了控制首屏高度而重新引入的局部滚动问题：历史对话、今日优先客户、右侧卡片不应各自形成小滚动区域，内容不应被小滚动条藏起来；同时继续放大中间“与小云对话”区域，让对话与输入成为页面的主任务。

### 本次调整

- 移除上一轮“首屏工作台固定高度”对历史列表、优先客户列表、右侧面板的局部 `overflow/max-height` 限制。
- 页面整体恢复自然纵向阅读，卡片内容随页面向下展开。
- 中间列权重提高，右侧列收窄，避免右侧信息区抢占对话空间。
- 中间对话卡片和消息区域重新设定最小高度，使对话区更有主视觉，同时让快捷提问与输入框在常见视口内直接可见。
- 保留上一轮已确认的信息层级：左侧“历史对话 → 今日优先客户”，快捷提问仍位于中间输入区上方。

### 功能保护

- 未修改接口、路由、权限、菜单结构、请求参数、响应模型或业务状态流转。
- 未修改 `usePrompt`、`loadConversations`、`openConversation`、`archiveConversation`、客户选择、草稿生成等业务方法。
- 本次变更仅集中在 `ruoyi-ui/src/views/agent/sales/index.vue` 的 scoped CSS 布局层。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- mock P0 截图回归：7/7 页面 OK，console/page errors 0。
- 最新截图目录：`design-reference/sales-agent-natural-center-final-v2/`
- 最新页面截图：`design-reference/sales-agent-natural-center-final-v2/sales-agent-workbench.png`

final result: passed

## AI 销售副驾左侧信息层级与首屏滚动修正 QA（2026-06-25）

### 目标

根据用户对真实截图的反馈，修正 AI 销售副驾在上一版中出现的首屏信息层级问题：页面纵向区域被拉得过大，快捷提问和历史对话被推到下方；其中历史对话优先级应高于快捷提问，快捷提问更适合并入中间对话输入区。

### 本次调整

- 左侧移除独立的“快捷提问”卡片，避免占用左侧工作流空间。
- 左侧顺序调整为“历史对话 → 今日优先客户”，让历史会话成为左栏最高优先级信息。
- 快捷提问移动到中间“与小云对话”的输入区上方，作为输入辅助 prompt chips。
- 工作台高度改为避开底部公司页脚，并控制页面整体首屏高度，避免下方产生大面积空白滚动区域。
- 仅让可能增长的列表区域承担局部滚动：历史对话列表、今日优先客户列表、消息流区域。
- 1440 宽度下重新压缩三栏比例，避免右侧面板横向溢出。

### 功能保护

- 未修改后端接口、请求参数、响应模型、路由、权限、菜单结构或业务状态流转。
- 快捷提问仍复用原有 `usePrompt(prompt)`；历史对话仍复用 `loadConversations`、`openConversation`、`archiveConversation`。
- 本次改动集中在 `ruoyi-ui/src/views/agent/sales/index.vue` 的模板位置与 scoped CSS 布局。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- mock P0 截图回归：7/7 页面 OK，console/page errors 0。
- 最新截图目录：`design-reference/sales-agent-sidebar-reflow-final/`
- 最新页面截图：`design-reference/sales-agent-sidebar-reflow-final/sales-agent-workbench.png`

final result: passed

## AI 销售副驾对话主区与优先客户操作修正 QA（2026-06-25）

### 目标

根据用户指出的真实截图问题，继续修正 AI 销售副驾页面：中间“与小云对话”需要成为主视觉和主要操作区；左侧“今日优先客户”列表里的两个浅紫色圆点缺少语义，需要改成明确、可理解、可点击的操作按钮；右侧客户判断依据不应把首屏撑得过密。

### 本次调整

- 将三栏布局重新分配为“左侧客户列表较窄 / 中间对话区更宽 / 右侧客户摘要适中”，强化中间对话区的主任务地位。
- 左侧优先客户条目从嵌套按钮结构改为可访问的卡片式条目，避免卡片本身和内部操作按钮互相嵌套造成样式与交互异常。
- 左侧原本近似“两个浅紫圆点”的操作位改成明确的“电话 / 话术”按钮；事件仍复用原有 `selectCustomerContext(item)` 与 `selectCustomerAndGenerateDraft(item)`，不改变业务动作。
- 左侧客户头像由无信息的纯色圆形调整为排序徽标，减少装饰感，强化“今天优先处理顺序”。
- 右侧“当前客户”的判断标签改为折叠的“查看判断依据”，首屏默认优先展示客户名称、分数、推荐原因和主要行动。

### 功能保护

- 未修改路由、权限、后端接口、请求参数、响应模型、审批/采纳/归档/生成草稿/通话加载等业务逻辑。
- 本次改动集中在 `ruoyi-ui/src/views/agent/sales/index.vue` 的模板展示、只读文案取值和 scoped CSS。
- 左侧操作按钮仍调用原有方法；禁用状态仍跟随 `agentEnabled`。
- 未引入新的运行时依赖、图片资源、字体或第三方动画库。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- 最新截图目录：`design-reference/sales-agent-dialog-priority-fix/`
- 最新页面截图：`design-reference/sales-agent-dialog-priority-fix/03-sales-agent-workbench.png`
- P0 真实路由回归：7/7 页面 OK，console/page errors 0。

final result: passed

## AI 销售副驾数据口径与自然阅读流修正 QA（2026-06-25）

### 目标

根据用户指出的真实截图问题，修正 AI 销售副驾页面的信息呈现方式：确认数据口径，去掉“今日跟进计划”模块，取消多卡片/多列独立滚动，让页面内容按自然阅读流展示。

### 本次调整

- 将顶部“今日待跟进”改为“优先客户”，数量直接来自 `priorityRows.length`，即 `getTodayPriority({ limit: 10 })` 返回的今日推荐列表数量。
- “高意向客户”保留为当前今日推荐列表中 `priorityLevel === 'high'` 的数量，不伪装为全库统计。
- “已生成草稿”仍来自当前对话草稿数与闭环采纳数的展示合并；“待确认事项”仍来自人工确认列表。
- 删除“今日跟进计划”模块及对应前端计算，避免展示没有明确后端计划来源的时间轴。
- 移除左侧优先客户列表、历史对话、三列容器、对话面板、右侧卡片区的内层滚动限制，改为页面自然向下延展。
- 清理已删除计划模块的无用样式，减少后续误读和样式覆盖风险。

### 功能保护

- 未修改 `getTodayPriority`、对话、草稿、人工确认、通话、采纳、归档等后端接口和业务动作。
- 未改变客户选择逻辑；未选客户时右侧只做预览展示，不自动设置 `selectedCustomerId`。
- 本次调整集中在 AI 销售副驾页面的模板展示、只读计算和 scoped CSS。

### 验证证据

- 构建：`npm run build:prod` 通过。
- 最新 2048×1180 截图目录：`design-reference/sales-agent-natural-flow/`
- 最新页面截图：`design-reference/sales-agent-natural-flow/03-sales-agent-workbench.png`
- P0 真实路由回归：7/7 页面 OK，console/page errors 0。

final result: passed

## AI 销售副驾二次对稿修正 QA（2026-06-25）

### 目标

根据用户提供的 AI 销售副驾设计稿，将当前页面从偏“聊天页”的形态进一步修正为“销售跟进作战台”：顶部 KPI、左侧优先客户、中心跟进计划与对话、右侧客户/通话/闭环/建议形成完整闭环。

### 本次调整

- 新增页面顶部标题区、开放状态标签、刷新建议按钮和 4 个 KPI 卡片。
- 左侧栏调整为“今日优先客户 → 快捷提问 → 历史对话”的顺序，并把优先客户卡片改为头像、标签、行业/规模、上次跟进和快捷动作的紧凑列表。
- 中间区域新增“今日跟进计划”时间轴，并将原有对话流包进“与小云对话”卡片。
- 右侧栏按设计稿修正为“当前客户 → 最近通话 → 起初小云闭环 → 下一步建议”。
- 当前客户卡片增加展示兜底：未手动选择客户时，仅预览第一条优先客户；不会自动设置 `selectedCustomerId`，不会触发通话加载或生成草稿。
- 保留真实业务数据状态：实际 KPI 数字、客户数量、最近通话空态与待确认数量均来自现有接口/状态，不使用静态假数据覆盖。

### 功能保护

- 未修改路由、权限、后端接口、请求参数、审批/采纳/归档/生成草稿/通话加载等业务逻辑。
- 新增 `displayCurrentCustomer` 只用于右侧卡片展示，不改变客户选中状态。
- 生成草稿按钮仍要求存在真实 `selectedCustomerId`，避免预览客户造成误调用。
- 样式改动限定在 AI 销售副驾页面 scoped CSS 和模板展示层。

### 验证证据

- 构建：`npm run build:prod` 通过。
- 对稿参考图：`C:/Users/manual/AppData/Local/Temp/codex-clipboard-aedb50a5-f78a-4d60-97d8-889643111bc6.png`
- 最新 2048×1180 截图目录：`design-reference/sales-agent-retune-2048-final/`
- 最新页面截图：`design-reference/sales-agent-retune-2048-final/03-sales-agent-workbench.png`
- P0 真实路由回归：7/7 页面 OK，console/page errors 0。

final result: passed

## AI 厂房获客二次对稿修正 QA（2026-06-25）

### 目标

根据用户再次指出的设计稿差异，重新校准 AI 厂房获客页的首屏布局。重点不是泛化美化，而是修正“外层大白容器、表格被右侧栏顶到下方、右栏覆盖左栏、菜单标题乱码”等与设计稿明显不一致的问题。

### 本次调整

- 将页面内部从“大外层白色容器”改为设计稿式工作区卡片矩阵。
- 补回筛选区的“保存筛选条件”按钮；该按钮仅保存当前筛选条件到浏览器本地，不新增后端依赖。
- 将结果表格移动到左侧主列，与地图形成“地图 + 筛选企业”纵向结构；右侧栏独立承载筛选结果、状态、推荐行业、关键词和下一步建议。
- 给结果表格增加前端分页展示，导出仍使用完整 `leadRows`，不改变导出数据来源。
- 修复当前本地数据库中 `factory-leads` 菜单标题 `AI????`，并新增同步 SQL：`sql/factory_leads_menu_title_fix.sql`。
- 约束左侧卡片最大宽度，避免地图和表格横向撑开后覆盖右侧栏。

### 功能保护

- 未修改路由 path、组件 component、权限 perms、后端接口、扫描参数、AI 分析接口、地图筛选逻辑、画像抽屉逻辑或导出业务数据。
- 新增分页属于前端展示层；`leadRows` 原始结果仍保持完整。
- 菜单标题修复仅改展示文案 `menu_name`，不改变菜单结构和权限。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- 最终 2048×1180 对稿截图目录：`design-reference/factory-leads-retune-2048-final/`
- 最终页面截图：`design-reference/factory-leads-retune-2048-final/02-factory-leads.png`
- P0 真实路由回归：7/7 页面 OK，console/page errors 0。

final result: passed

## AI 厂房获客单页对稿优化 QA（2026-06-25）

### 目标

根据用户提供的设计稿截图，将 AI 厂房获客页从“普通地图筛选页”调整为更接近“获客雷达工作台”的首屏结构。

### 本次调整

- 顶部标题加入 AI 标识与使用指南入口，保留现有地图半径获客标签。
- 筛选区改为设计稿式横向筛选条：厂房地址、半径、所属行业、开始全量筛选。
- 恢复并重构统计卡：覆盖企业、已识别行业、高意向线索、待 AI 分析，全部来自现有真实状态/计算值。
- 地图区与右侧决策区并排：筛选结果、筛选状态、AI 推荐行业、关键词包、下一步建议。
- 表格区强化为卡片式结果面板，增加“AI 批量分析”入口；入口复用现有单条 AI 分析逻辑，不新增后端接口。
- 截图脚本增加可选视口参数，默认 1440×1024 不变，用于按用户截图比例补充 2048×1180 对稿。

### 功能保护

- 未修改后端接口、扫描参数、地图实例、行业选择逻辑、AI 分析接口、导出逻辑、画像抽屉逻辑或权限逻辑。
- 新增的 `highPotentialCount`、`pendingAnalysisCount`、`scanProgress` 均为前端只读展示计算。
- 新增的 `scrollToResults` 仅滚动页面；`analyzeFirstLead` 复用现有 `analyzeLead(row)`。

### 验证证据

- 构建：`npm run build:prod` 通过。
- 真实接口截图目录：`design-reference/factory-leads-after-target-final/`
- 2048×1180 对稿截图目录：`design-reference/factory-leads-after-target-2048/`
- 2048×1180 页面截图：`design-reference/factory-leads-after-target-2048/02-factory-leads.png`
- P0 回归：7/7 页面 OK，console/page errors 0。

final result: passed

## P0 页面去重与二次细化 QA（2026-06-25）

### 本次调整范围

- 销控看板：隐藏重复的 `board-focus-panel`，保留原有楼栋/楼层/房源矩阵和指标条。
- AI 厂房获客：隐藏重复的 `lead-radar-strip`，强化地图右侧扫描摘要面板。
- 销售跟进工作台：右侧闭环卡片恢复为第一优先级；隐藏输入区重复上下文 pill；隐藏被首屏压缩的运行时指标，只保留闭环关键指标。
- 招商日报：隐藏重复的 `daily-focus-strip`，保留 summary cards 与员工日报卡片。
- 跟进记录：调整为筛选/操作/表格优先，图表下移，符合业务记录页的主要任务顺序。
- 客户画像：隐藏重复的 `portrait-decision-strip`，保留 KPI row 与图表区。
- 员工档案：保持当前 UI，只参与最终真实截图回归。

### 功能保护检查

- 未修改后端接口、请求参数、响应映射、权限指令、路由结构、Pinia 状态、业务计算或表单提交逻辑。
- 本次变更集中在页面模板展示开关与 scoped CSS；没有新增运行时依赖、图片资源、字体或第三方动画库。
- 所有被隐藏的重复区块均为视觉摘要区，不承担独立业务写入、审批、导入、导出或跳转逻辑。

### 验证证据

- 生产构建：`npm run build:prod` 通过。
- 真实接口截图脚本：`design-reference/capture-p0-real-after.mjs`
- 最终真实截图目录：`design-reference/p0-after-ui-pass-final/`
- 最终总览图：`design-reference/p0-after-ui-pass-final/p0-final-contact-sheet.png`
- 最终 manifest：`design-reference/p0-after-ui-pass-final/manifest.json`

### 最终回归结果

- `/building/board`：OK，console/page errors 0。
- `/factory-leads`：OK，console/page errors 0。
- `/sales-agent/workbench`：OK，console/page errors 0。
- `/salesDailyReport/dashboard`：OK，console/page errors 0。
- `/customer/follow`：OK，console/page errors 0。
- `/customer/portrait`：OK，console/page errors 0。
- `/system/employee`：OK，console/page errors 0。

final result: passed
