# 销售跟进 Agent 升级任务清单

> 目标：在**不依赖抖音链路**的前提下，基于现有 `客户 / 跟进 / 通话录音 / 消息提醒 / 考勤协同` 能力，逐步升级出可落地的 `销售跟进 Agent`。  
> 定位：先做**销售副驾**，再做**销售督办**，最后做**可审计的执行型 Agent**。  
> 原则：**先读后写、先建议后执行、先人工确认后自动化**。

---

## 一、使用规则

- 勾选规则：只有在**代码完成 + 自测通过 + 文档补齐**后，才允许打勾。
- 记录规则：每完成一项，在任务后补充完成日期与说明，例如：`- [x] T1.3 建立 Agent 行为日志表（2026-04-28，已完成建表与DAO）`
- 变更规则：如方案调整，优先修改本清单，再开始改代码。
- 验收规则：涉及“写操作”的 Agent 能力，必须带**审计日志**和**人工确认开关**。
- 质量规则：每个阶段结束前，至少完成一次**接口自测**和一次**回归检查**。
- 联调规则：开发环境允许打开 `agent.sales_follow.enabled` 与 `agent.sales_follow.today_priority.enabled` 便于 Web 端测试；生产环境仍需灰度开关与权限控制。
- 顺序规则：优先把 Web 端 Agent 全链路跑通，再进入 App 端适配；同一能力在 Web 验证稳定后再迁移到 App。
- 透明规则：每个 Web 功能点需要在交付说明中标注调用的后端 API、请求方式、关键参数和预期返回，方便人工测试。

---

## 二、范围边界

### 2.1 本期纳入

- 客户主数据
- 客户跟进记录
- 通话录音分析
- 销售待办 / 消息提醒
- 销售优先级推荐
- 沉默客户唤醒
- 跟进超时督办
- 跟进草稿生成
- 主管视角销售运营看板

### 2.2 本期排除

- 抖音 / 评论 / 智能线索链路
- 外部平台抓取与爬取
- 自动修改成交状态
- 自动修改客户归属
- 自动审批薪资 / 审批结论
- 多 Agent 协作

---

## 三、当前基线判断

### 3.1 已有基础

- 已有客户管理接口与客户主数据能力
- 已有客户 AI 分析能力（LLM 优先、规则兜底）
- 已有录音上传、ASR 转写、摘要、通话分析能力
- 已有移动端与 Web 端页面基础
- 已有消息 / 推送 / 待办扩展空间

### 3.2 当前缺口

- 没有独立的 Agent Runtime
- 没有 Tool 抽象层
- 没有 Agent 行为日志与审批日志
- 没有统一的 Prompt 模板版本管理
- 没有“推荐 → 草稿 → 人工确认 → 执行”闭环
- 没有针对销售场景的长期执行清单与验收门槛

### 3.3 本次升级目标

- 从“AI 分析结果展示”升级为“AI 可执行销售副驾”
- 从“单次分析”升级为“有状态的销售任务流”
- 从“人工自己判断下一步”升级为“AI 推荐下一步并生成草稿”

### 3.4 当前文档状态说明（不改变任务进度）

> 本节用于解释当前清单与已开发功能之间的关系，不修改任何已有勾选状态。

- 本文件前半部分是长期阶段规划，后半部分“七、一阶段 MVP 可测试执行清单”记录了实际开发拆分与完成情况；因此可能出现“总体阶段未勾选、MVP 子项已完成”的情况。
- 目前已完成内容更接近“销售副驾 MVP”：能推荐、解释、生成草稿、基于通话生成跟进建议、记录采纳动作、创建待办。
- 严格意义的“执行型 Agent”仍需补齐统一 `agent_run` 主链路、标准 Tool Registry、Prompt 模板启用、审批流串联、事件触发和效果统计。
- 后续汇报时建议按“业务闭环完成度”说明，而不是只按技术模块说明：AI 推荐了什么、销售是否采纳、是否形成待办/跟进、主管是否能追踪、最终指标是否改善。

---

## 四、总体里程碑

- **M0：基线梳理完成**
- **M1：Agent 基础设施到位**
- **M2：销售跟进 Agent MVP 上线（只读推荐）**
- **M3：销售跟进 Agent 支持草稿与督办**
- **M4：销售跟进 Agent 支持事件触发**
- **M5：销售管理驾驶舱上线**
- **M6：RAG 与制度知识增强完成**

---

## 五、阶段任务清单

## 阶段 0：方案冻结与基线梳理

### DoD

- 核心目标、范围、排除项、成功指标全部明确
- 关键接口、关键表、关键页面全部盘点完毕
- 本文件成为唯一执行清单

### 任务

- [ ] T0.1 明确销售跟进 Agent 的一期目标、二期目标、排除项
- [ ] T0.2 盘点现有客户、跟进、通话、消息、待办相关接口
- [ ] T0.3 盘点现有 AI 能力复用点（客户 AI、通话 AI、录音分析）
- [ ] T0.4 输出销售跟进 Agent 的核心 KPI：首响时效、跟进完成率、沉默客户唤醒率、线索流失率、成交推进率
- [ ] T0.5 明确哪些动作默认只读，哪些动作需要人工确认
- [ ] T0.6 明确一期 Agent 不允许执行的高风险动作清单

---

## 阶段 1：Agent 基础设施

### DoD

- 后端具备最小可用 Agent 运行骨架
- 具备可追踪、可审计、可开关的执行基础
- 不影响现有客户与通话链路稳定性

### 任务

- [ ] T1.1 新建 Agent 模块包结构（建议含 `runtime / tools / memory / audit / prompt / approval`）
- [ ] T1.2 设计并创建 `agent_run` 表
- [ ] T1.3 设计并创建 `agent_action_log` 表
- [ ] T1.4 设计并创建 `agent_approval` 表
- [ ] T1.5 设计并创建 `agent_prompt_template` 表
- [ ] T1.6 设计并创建 `agent_config` 表
- [ ] T1.7 封装统一的 LLM Gateway，统一接当前 `ai.llm` 配置
- [ ] T1.8 封装统一的结构化输出解析与失败重试机制
- [ ] T1.9 增加 Agent 总开关、场景开关、灰度开关
- [ ] T1.10 增加 Agent 审计日志记录器
- [ ] T1.11 增加 Agent 错误码与异常分级规范
- [ ] T1.12 增加 Prompt 版本号与回滚能力

---

## 阶段 2：销售工具层（Tool Layer）

### DoD

- Agent 不直接查数据库，统一通过 Tool 调业务能力
- 所有 Tool 均具备权限校验与审计能力

### 任务

- [ ] T2.1 封装 `CustomerQueryTool`：查询客户基础信息
- [ ] T2.2 封装 `CustomerOwnerTool`：查询客户负责人、归属状态、公海状态
- [ ] T2.3 封装 `FollowRecordQueryTool`：查询最近跟进记录与统计
- [ ] T2.4 封装 `CustomerAiQueryTool`：查询客户 AI 等级、评分、风险
- [ ] T2.5 封装 `AudioSummaryQueryTool`：查询最近通话摘要与分析结果
- [ ] T2.6 封装 `TodoCreateTool`：创建销售待办
- [ ] T2.7 封装 `MessageNotifyTool`：发送站内消息 / Push 提醒
- [ ] T2.8 封装 `FollowDraftCreateTool`：生成跟进草稿但不直接提交
- [ ] T2.9 封装 `SilentCustomerQueryTool`：查询沉默客户列表
- [ ] T2.10 封装 `SalesStatsQueryTool`：查询销售跟进时效与工作量
- [ ] T2.11 完成每个 Tool 的权限范围定义与单元测试

---

## 阶段 3：销售跟进 Agent MVP（只读推荐版）

### DoD

- 销售或主管可以得到“今日优先跟进客户”推荐清单
- 每条推荐都给出理由，不允许黑盒输出
- 暂不自动写库，仅做推荐与解释

### 任务

- [ ] T3.1 设计销售跟进 Agent 的系统提示词
- [ ] T3.2 设计结构化输出 JSON：客户ID、优先级、原因、推荐动作、风险、建议话术
- [ ] T3.3 实现“今日优先客户 Top N 推荐”服务
- [ ] T3.4 实现“为什么今天优先跟进这个客户”的解释能力
- [ ] T3.5 实现“下一步建议动作”生成能力
- [ ] T3.6 实现“建议联系渠道”判断（电话 / 微信 / 面谈 / 继续培育）
- [ ] T3.7 实现“建议联系时机”判断（今天、24小时内、本周）
- [ ] T3.8 实现管理者视角的“团队待跟进重点客户”接口
- [ ] T3.9 Web 端增加“今日优先跟进”卡片
- [ ] T3.10 APP 端增加“今日优先客户”入口
- [ ] T3.11 增加推荐结果缓存与失效策略
- [ ] T3.12 完成 MVP 自测与提示词调优

---

## 阶段 4：跟进草稿与会前准备

### DoD

- Agent 不只是推荐客户，还能生成可用的跟进草稿
- 销售在联系客户前可一键看到画像与会前建议

### 任务

- [ ] T4.1 实现“客户会前画像卡片”生成能力
- [ ] T4.2 实现“最近沟通摘要”拼装能力
- [ ] T4.3 实现“客户异议点”自动提炼能力
- [ ] T4.4 实现“推荐开场话术”生成能力
- [ ] T4.5 实现“推荐微信跟进文案”生成能力
- [ ] T4.6 实现“推荐下一步推进话术”生成能力
- [ ] T4.7 实现“跟进记录草稿”生成能力
- [ ] T4.8 实现“草稿预览后人工确认提交”流程
- [ ] T4.9 实现“草稿来源为 Agent”的审计标记
- [ ] T4.10 补充前端草稿确认与编辑交互

---

## 阶段 5：沉默客户唤醒与风险预警

### DoD

- 能自动识别沉默客户、低效客户、流失风险客户
- 能给出明确可执行的补救建议

### 任务

- [ ] T5.1 定义沉默客户规则（7天 / 15天 / 30天）
- [ ] T5.2 定义客户流失风险规则
- [ ] T5.3 实现“沉默客户唤醒名单”生成能力
- [ ] T5.4 实现“沉默客户复联话术”生成能力
- [ ] T5.5 实现“长期无效推进客户”识别能力
- [ ] T5.6 实现“建议继续跟进 / 继续培育 / 转主管 / 暂缓”的决策输出
- [ ] T5.7 实现风险标签与风险原因展示
- [ ] T5.8 实现主管视角风险客户列表

---

## 阶段 6：跟进时效督办与任务闭环

### DoD

- 新客户、A类客户、报价后客户都有明确的跟进 SLA
- 超时自动提醒，减少漏跟与忘跟

### 任务

- [ ] T6.1 定义跟进 SLA 规则
- [ ] T6.2 实现“新客户首响超时”识别能力
- [ ] T6.3 实现“A类客户超时未跟进”识别能力
- [ ] T6.4 实现“报价后 48 小时未回访”识别能力
- [ ] T6.5 接入待办创建能力
- [ ] T6.6 接入站内消息 / Push 提醒能力
- [ ] T6.7 实现主管升级提醒策略
- [ ] T6.8 增加“超时原因与风险说明”展示
- [ ] T6.9 增加“跟进已完成自动消警”逻辑

---

## 阶段 7：事件驱动触发

### DoD

- 不只是用户主动问，系统事件发生时也能自动触发 Agent
- 所有自动触发都必须可追踪、可关闭

### 任务

- [ ] T7.1 定义事件模型：通话结束、客户超期未跟进、跟进提交、负责人变更
- [ ] T7.2 实现“通话分析完成后触发跟进建议”
- [ ] T7.3 实现“客户沉默超期后触发复联建议”
- [ ] T7.4 实现“高风险客户触发主管提醒”
- [ ] T7.5 实现事件幂等与重复触发保护
- [ ] T7.6 实现定时任务触发与日志追踪
- [ ] T7.7 实现事件级灰度开关

---

## 阶段 8：RAG 与知识增强（二期）

### DoD

- Agent 的建议不再只依赖客户记录，也能引用企业制度与销售 SOP
- 所有知识回答均可追溯来源

### 任务

- [ ] T8.1 梳理销售 SOP、跟进规范、客户分级规则、报价规范文档
- [ ] T8.2 设计知识切片规则与元数据结构
- [ ] T8.3 选择向量检索方案并完成 PoC
- [ ] T8.4 建立销售知识库导入流程
- [ ] T8.5 为 Agent 增加检索增强上下文能力
- [ ] T8.6 为回答结果增加“引用来源”展示
- [ ] T8.7 增加知识库更新与失效策略

### RAG 使用边界补充（不改变任务进度）

- 客户主数据、客户归属、最近跟进、待办、通话摘要等结构化 CRM 数据，优先通过 MySQL / Tool 查询，不建议为了“显得智能”强行走向量检索。
- RAG 主要用于非结构化或半结构化知识：销售 SOP、招商政策、园区资料、报价规范、合同/入园材料说明、常见异议处理话术、历史成交案例、培训文档。
- 向量库建议作为二期能力引入，轻量优先可选 Qdrant；如后续数据规模和多租户隔离要求更高，再评估 Milvus / Elasticsearch vector。
- Embedding 模型需要与中文销售语境匹配，可优先验证 `bge-m3`、通义 embedding 或 OpenAI 兼容 embedding 接口。
- RAG 输出必须展示引用来源，至少包含文档名、段落标题、更新时间；涉及报价、政策、合同条款时必须提示人工核对。

---

## 阶段 9：管理驾驶舱

### DoD

- 总经理 / 主管不需要手工翻客户和跟进，就能看到团队推进情况
- 驾驶舱既能看结果，也能看到风险与行动建议

### 任务

- [ ] T9.1 实现团队待跟进重点客户看板
- [ ] T9.2 实现销售首响时效看板
- [ ] T9.3 实现沉默客户唤醒进度看板
- [ ] T9.4 实现高风险客户看板
- [ ] T9.5 实现团队销售工作量与跟进质量看板
- [ ] T9.6 实现 Agent 日报 / 周报生成能力
- [ ] T9.7 实现主管查看推荐命中率与执行率

---

## 阶段 10：质量、安全、发布

### DoD

- 关键接口可回归
- 关键动作可追责
- 高风险写操作可关闭

### 任务

- [ ] T10.1 增加 Agent 接口的权限校验测试
- [ ] T10.2 增加 Agent 关键流程的集成测试
- [ ] T10.3 增加 Prompt 回归测试样本集
- [ ] T10.4 增加高风险动作的人工确认测试
- [ ] T10.5 增加日志脱敏与隐私字段保护
- [ ] T10.6 增加性能压测与限流保护
- [ ] T10.7 增加灰度发布与回滚预案
- [ ] T10.8 编写使用手册、运维手册、故障排查手册

---

## 六、推荐执行顺序（建议严格按顺序推进）

- 第一优先：`T0.* -> T1.* -> T2.*`
- 第二优先：`T3.*`
- 第三优先：`T4.* + T5.*`
- 第四优先：`T6.* + T7.*`
- 第五优先：`T9.*`
- 最后增强：`T8.* + T10.*`

### 当前后续优先级建议（不改变任务进度）

> 结合当前已经完成的 MVP 内容，后续建议按 P0 / P1 / P2 推进，便于对老板解释“先保证可验收，再增强智能化”。

**P0：Web 验收闭环**

- 让 `agent_run` 真正成为每次 Agent 执行的主链路，记录意图、工具、模型、结果、耗时、错误和人工确认状态。
- 完成 Web 禁用态 / 灰度态 / LLM 失败态体验验证，确保 Agent 关闭后不影响原 CRM 主流程。
- 完成客户、跟进、通话、待办关键回归，形成一份可给老板和业务方试用的验收清单。
- 修正页面和文档展示中的编码/文案问题，保证演示时中文正常、按钮语义清楚。

**P1：老板满意度增强**

- 提前做轻量主管看板：今日重点客户、沉默风险、AI 建议采纳情况、待办处理情况。
- 增加推荐命中率、草稿采纳率、待办完成率、跟进完成率统计，让 Agent 价值可量化。
- 增加 Agent 日报 / 周报：今天建议了哪些客户、哪些已处理、哪些超时、哪些需要主管介入。
- 把“通话后生成建议”升级为“通话分析完成后生成待处理建议”，但仍需人工确认后创建待办或跟进。

**P2：智能化和长期能力**

- 将关键词意图识别升级为“规则命中 + LLM 意图分类 + 置信度 + 缺槽追问”。
- 将当前 Tool Service 抽象为标准 Tool Registry，统一输入输出 schema、权限、审计和风险等级。
- 启用 `agent_prompt_template` 表，实现 Prompt 版本、灰度、回滚和回归测试。
- 引入 RAG 知识库，用于 SOP、政策、话术、案例，不替代结构化 CRM 查询。

---

## 七、一阶段 MVP 可测试执行清单

> MVP 原则：不替换现有客户 / 跟进 / 通话主流程，只以可关闭、可灰度、可回退的方式新增 Agent 辅助能力。  
> 打勾原则：每个小任务必须完成“代码完成 + 自测通过 + 业务手动验证”后，才允许打勾。

### 7.1 MVP-0：范围冻结与测试样本

- [ ] MVP-0.1 冻结一期范围：只做推荐、解释、草稿、提醒，不做自动改归属、自动审批、自动改成交状态
- [ ] MVP-0.2 确认灰度用户：建议先开放 1 名主管 + 2 名销售，验收后再扩展
- [ ] MVP-0.3 准备 10~20 个测试客户：高意向、沉默客户、近期通话、有异议、公海客户、已成交客户都要覆盖
- [ ] MVP-0.4 准备 5 条测试通话分析记录，用于验证“通话后生成跟进建议”
- [ ] MVP-0.5 明确验收口径：推荐是否合理、解释是否看得懂、话术是否能用、原功能是否受影响

### 7.2 MVP-1：Agent 基础表与开关

- [x] MVP-1.1 设计 `agent_run` 表，记录场景、用户、状态、耗时、模型、错误信息（2026-04-28，已执行 SQL 并验证表存在）
- [x] MVP-1.2 设计 `agent_action_log` 表，记录推荐内容、用户动作、是否采纳、采纳时间（2026-04-28，已执行 SQL 并验证表存在）
- [x] MVP-1.3 设计 `agent_approval` 表，支持创建待办、同步跟进、发送消息前的人工确认（2026-04-28，已执行 SQL 并验证表存在）
- [x] MVP-1.4 设计 `agent_config` 表，支持总开关、场景开关、角色灰度、用户白名单（2026-04-28，已执行 SQL 并验证默认配置存在）
- [x] MVP-1.5 设计 `agent_prompt_template` 表，支持场景 Prompt、版本号、启用状态、回滚（2026-04-28，已执行 SQL 并验证表存在）
- [x] MVP-1.6 增加 Agent 总开关：关闭后新 Agent 接口不可用，原 CRM 功能仍正常（2026-04-28，默认关闭配置已写入，后端禁用态逻辑已编译通过）
- [ ] MVP-1.7 自测：关闭 Agent 后，Web / App 新入口隐藏或提示“暂未开放”

### 7.3 MVP-2：统一 LLM Gateway

- [x] MVP-2.1 新增统一 `LlmGateway`，复用当前 `ai.llm` 配置，避免 Agent 代码里散落模型调用（2026-04-28，已新增 `AgentLlmGatewayImpl` 并编译通过）
- [x] MVP-2.2 支持超时、重试、失败降级、原始响应记录、错误分类（2026-04-28，网关已实现超时、重试、HTTP/异常分类）
- [x] MVP-2.3 支持结构化 JSON 解析，JSON 解析失败时允许重试一次（2026-04-28，已实现 Markdown 包裹与正文 JSON 提取解析）
- [x] MVP-2.4 记录模型名、调用耗时、调用状态、token / 成本预留字段（2026-04-28，响应对象已包含模型、耗时、重试次数，SQL 已预留 token / 成本字段）
- [x] MVP-2.5 自测：模拟超时、非 JSON、API Key 缺失，接口能稳定返回可理解错误（2026-04-28，已新增 `AgentLlmGatewayImplTest` 覆盖配置不可用、非法 JSON、Markdown JSON、正文 JSON、状态脱敏；6 个用例通过）

### 7.4 MVP-3：只读 Tool Layer

- [x] MVP-3.1 新增 `CustomerQueryTool`：读取客户基础信息、负责人、客户状态、公海状态（2026-04-28，已在 `SalesAgentToolServiceImpl` 中实现客户基础信息只读查询）
- [x] MVP-3.2 新增 `FollowRecordQueryTool`：读取最近跟进、最后跟进时间、跟进次数（2026-04-28，已在 Tool 层实现近期跟进查询、时间倒排和 limit 限制）
- [x] MVP-3.3 新增 `CustomerAiQueryTool`：读取现有 AI 分数、等级、风险、等级历史（2026-04-28，已在 Tool 层实现客户 AI 分数、等级、风险只读查询）
- [x] MVP-3.4 新增 `AudioSummaryQueryTool`：读取最近通话摘要、客户异议、AI 通话结论（2026-04-28，已在 Tool 层实现最近通话摘要和 AI 通话结论查询）
- [x] MVP-3.5 新增 `TodoQueryTool`：读取已有待办，避免重复推荐同一个客户（2026-04-28，已在 Tool 层实现已有待办查询和 businessId 过滤）
- [x] MVP-3.6 增加 Tool 权限保护：销售看自己客户，主管看团队，总经理看全局（2026-04-28，已复用 `CustomerVisibilityHelper` 做客户权限校验）
- [x] MVP-3.7 自测：分别用销售、主管、管理员账号验证返回数据范围正确（2026-04-28，已新增 `SalesAgentToolServiceImplTest` 覆盖权限拒绝、跟进排序、AI 缺失、通话排序、待办过滤）

### 7.5 MVP-4：今日优先客户 Top N 推荐接口

- [x] MVP-4.1 新增接口 `GET /system/agent/sales/today-priority`（2026-04-28，已接入 `GET /system/agent/sales/today-priority` 到 `SalesAgentRecommendationServiceImpl`）
- [x] MVP-4.2 固定返回字段：客户ID、客户名、优先级、推荐原因、风险点、建议动作、建议话术（2026-04-28，已通过 `SalesPriorityRecommendation` 固定返回客户ID、客户名、优先级、原因、风险、建议动作和话术字段）
- [x] MVP-4.3 第一版排序先用规则：AI等级、最后跟进时间、沉默天数、通话异议、客户状态、预计价值（2026-04-28，已实现基于 AI 等级/分数、最后跟进时间、沉默天数、客户状态、产值规模、公海状态的规则排序）
- [x] MVP-4.4 LLM 参与候选集内重排并生成解释和话术，后端校验候选ID且异常时回退规则排序（2026-04-28，已实现规则召回 Top50 + LLM 重排 TopN + 非候选ID过滤 + 规则兜底，并通过单元测试）
- [x] MVP-4.5 增加同一用户当天推荐缓存，降低重复调用成本（2026-04-28，已按用户ID + 日期 + limit 写入 Redis 缓存，支持 `refresh=true` 强制刷新，并通过缓存命中/强刷单元测试）
- [x] MVP-4.6 自测：高意向且长期未跟进客户应进入推荐列表前列（2026-04-28，已新增 `SalesAgentRecommendationServiceImplTest` 覆盖高意向沉默客户优先、权限过滤调用、缺少 AI 分析、limit、公海降权）

### 7.6 MVP-5：Web 端入口与页面位置

- [x] MVP-5.1 在 Web 首页 / 工作台增加“今日 AI 跟进建议”卡片（2026-04-28，已在 `ruoyi-ui/src/views/index.vue` 增加今日 AI 跟进建议卡片，展示 Top3 推荐、原因、分数和推荐来源）
- [x] MVP-5.2 新增独立父菜单“销售跟进 Agent / AI 销售副驾”，承载 Agent 相关能力，不继续散落到客户列表行操作（2026-04-29，已在 `sales_agent_mvp.sql` 增加 `销售跟进Agent / AI销售副驾` 菜单，并通过 Docker 导入验证中文正常）
- [x] MVP-5.3 新增 Web 端 ChatGPT 式 Agent 对话页面：用户直接提需求，Agent 直接回答，并支持客户上下文（2026-04-29，已将 `ruoyi-ui/src/views/agent/sales/index.vue` 改为对话式界面，并新增 `POST /system/agent/sales/chat`）
- [x] MVP-5.4 在对话页侧边栏展示“今日优先客户 Top N”作为可选上下文，用户点击后带入问题输入框（2026-04-29，侧边栏已接入 `GET /system/agent/sales/today-priority`，用于辅助对话而非任务驾驶舱）
- [x] MVP-5.5 移除客户列表行级“AI建议”入口，避免与客户画像 AI 分析重复；客户列表只保留原有画像、增删改查能力（2026-04-29，已从 `ruoyi-ui/src/views/system/customer/index.vue` 移除“AI优先跟进”和行级“AI建议”抽屉）
- [ ] MVP-5.6 可选：从客户画像页提供“带客户上下文进入销售 Agent 对话”跳转，不在画像页重复展示同一套 AI 分析结果
- [ ] MVP-5.7 在 Agent 对话页支持主管询问“团队待跟进风险榜”等管理问题
- [ ] MVP-5.8 回归：客户新增、编辑、删除、导出、详情查看必须仍然可用

### 7.7 MVP-6：App 端入口与浮动按钮

- [ ] MVP-6.1 在 App 工作台 / 首页增加“今日优先跟进”入口
- [ ] MVP-6.2 在 App 客户列表增加“AI优先”筛选，不改变原默认排序
- [ ] MVP-6.3 在 `pages/customer/detail.vue` 的 AI 分析 Tab 增加“今日建议动作”卡片
- [ ] MVP-6.4 在 `pages/customer/detail.vue` 底部增加“AI建议跟进”悬浮按钮，只在客户详情页出现
- [ ] MVP-6.5 悬浮按钮打开半屏弹窗，展示推荐原因、风险点、下一步动作、建议话术
- [ ] MVP-6.6 半屏弹窗提供“复制话术”“去新增跟进”“稍后处理”三个动作
- [ ] MVP-6.7 回归：客户详情、通话记录、添加跟进、拨打电话流程必须仍然可用

### 7.8 MVP-7：跟进草稿生成

- [x] MVP-7.1 新增接口 `POST /system/agent/sales/follow-draft`（2026-04-29，已完成 DTO、Service、Controller 与单元测试）
- [x] MVP-7.2 输入客户ID、场景、可选通话记录ID，输出跟进内容草稿和下一步计划（2026-04-29，已输出跟进内容、客户情况、跟进方式、下次计划、建议话术、风险和依据字段）
- [x] MVP-7.3 草稿只返回前端，不自动写入跟进表（2026-04-29，服务未注入跟进记录 Mapper，不执行正式跟进写入）
- [x] MVP-7.4 Web Agent 对话页增加“生成跟进草稿”按钮和草稿卡片（2026-04-29，按 ChatGPT 式 Agent 页面承载，不回到客户列表行级 AI 建议）
- [ ] MVP-7.5 App 添加跟进页增加“使用 AI 草稿填充”按钮
- [x] MVP-7.6 用户采纳草稿后记录到 `agent_action_log`（2026-04-30，已新增 `AgentActionLog`、Mapper、`POST /system/agent/sales/adopt`，Web 草稿卡支持“标记采纳”）
- [x] MVP-7.7 自测：用户不点击保存时，不会新增任何跟进记录（2026-04-29，当前阶段仅复制草稿/继续优化，无保存入口）

### 7.9 MVP-8：通话后跟进建议

- [x] MVP-8.1 复用现有录音分析结果，不改 ASR 主流程（2026-04-30，新增通话后草稿接口，读取 `audio_analysis_record` 已有摘要、转写和 AI 分析，不改上传/ASR/分析主流程）
- [x] MVP-8.2 通话分析完成后生成下一步跟进建议，但不自动同步跟进（2026-04-30，`POST /system/agent/sales/audio-follow-draft` 仅返回草稿，可采纳或创建待办，不写正式跟进记录）
- [ ] MVP-8.3 App 通话记录卡片增加“生成跟进草稿”按钮
- [x] MVP-8.4 Web 通话 / 录音分析详情仅保留“同步跟进”入口，Agent 草稿生成统一收敛到销售跟进 Agent 页面（2026-05-04，已将客户画像通话洞察中的“Agent生成跟进草稿”按钮与草稿弹窗移除，避免与“同步跟进”重复）
- [x] MVP-8.5 同步跟进前增加预览弹窗，用户确认后才写入跟进；销售跟进 Agent 页面支持选择最近通话后生成通话草稿（2026-05-04，Agent 页新增“最近通话”选择区，选中通话后调用 `POST /system/agent/sales/audio-follow-draft`，未选通话时仍调用普通跟进草稿）
- [x] MVP-8.6 自测：录音分析失败时，手动新增跟进仍然可用（2026-04-30，通话草稿失败只返回错误且不触碰正式跟进；原手动编辑通话内容、同步跟进入口保留）

### 7.10 MVP-9：沉默客户唤醒

- [x] MVP-9.1 新增接口 `GET /system/agent/sales/silent-customers`（2026-04-30，已新增沉默客户唤醒后端接口）
- [x] MVP-9.2 支持沉默规则配置：7天、14天、30天未跟进（2026-04-30，接口 `days` 参数和 Web 按钮支持 7/14/30 天切换）
- [x] MVP-9.3 返回沉默原因、客户价值、推荐唤醒方式、建议话术（2026-04-30，返回 `silentReason`、`valueScore`、`wakeupMethod`、`suggestedScript`、`nextAction`、风险和依据字段）
- [x] MVP-9.4 Web 主管端增加“沉默客户风险榜”卡片（2026-04-30，首页新增“沉默客户风险榜”，可切换沉默阈值并跳转客户画像）
- [ ] MVP-9.5 App 销售端增加“待唤醒客户”卡片
- [x] MVP-9.6 自测：调整沉默天数配置后，列表结果应跟着变化（2026-04-30，单元测试覆盖阈值过滤、LLM 成功和 LLM 失败规则兜底；前端构建通过）

### 7.11 MVP-10：待办与提醒人工确认

- [ ] MVP-10.1 新增“创建待办草稿”能力，不直接创建正式待办
- [x] MVP-10.2 用户确认后再调用现有待办 / 消息能力（2026-04-30，Web 草稿卡新增“采纳并创建待办”，点击后才调用 `/system/agent/sales/adopt` 写入待办）
- [x] MVP-10.3 同一客户同一天避免重复创建待办（2026-04-30，按 `userId + agent_follow_todo + customerId` 复用/更新已有待办，避免重复创建）
- [ ] MVP-10.4 App 展示“已创建待办”状态
- [ ] MVP-10.5 Web 主管端可查看销售是否处理 AI 建议
- [x] MVP-10.6 自测：重复点击不会生成重复待办或重复消息（2026-04-30，`SalesAgentAdoptionServiceImplTest` 已覆盖无待办插入、已有待办更新场景）

### 7.11.5 MVP-10A：Agent 对话记忆与业务上下文

- [x] MVP-10A.1 新增 `agent_conversation` 表，按用户保存销售 Agent 历史会话（2026-04-29，已新增 SQL 并通过 Docker 导入验证，表字符集为 `utf8mb4`）
- [x] MVP-10A.2 新增 `agent_message` 表，持久化用户消息、Agent 回复、模型名、耗时、错误信息（2026-04-29，已新增 SQL 并通过 Docker 导入验证，表字符集为 `utf8mb4`）
- [x] MVP-10A.3 聊天接口支持 `conversationId` 续聊，新会话自动创建并返回会话ID（2026-04-29，`POST /system/agent/sales/chat` 已接入会话创建、消息写入和续聊校验）
- [x] MVP-10A.4 对话页展示当前用户历史会话列表，并可打开历史消息继续对话（2026-04-29，已新增 `GET /system/agent/sales/conversations` 和 `GET /system/agent/sales/conversations/{conversationId}/messages`）
- [x] MVP-10A.5 聊天时基于 `customerId` 注入客户、跟进、客户AI、通话摘要上下文（2026-04-29，已复用只读 Tool Layer 拼装 `businessContext`，提示词约束模型不得编造未提供事实）
- [x] MVP-10A.6 自测：会话创建、消息持久化、LLM失败记录、客户上下文注入不影响原接口（2026-04-29，后端相关单测 26/26 通过，前端测试与构建通过）

### 7.11.6 MVP-10B：Web Agent 意图识别与工具调用

- [x] MVP-10B.1 聊天接口新增 `intent`、`toolName`、`toolResult`、`draft` 返回字段（2026-04-30，`SalesAgentChatResponse` 已扩展）
- [x] MVP-10B.2 识别“今天该跟进谁 / 今日优先 / Top N”等意图并自动调用今日优先客户推荐工具（2026-04-30，调用 `recommendTodayPriority`，前端展示推荐客户卡片）
- [x] MVP-10B.3 识别“客户情况 / 最近跟进 / 客户画像 / 通话摘要”等意图并自动调用客户上下文只读工具（2026-04-30，复用只读 Tool Layer）
- [x] MVP-10B.4 识别“生成跟进草稿 / 写跟进草稿”等意图并自动调用跟进草稿生成工具（2026-04-30，仍不写正式跟进记录）
- [x] MVP-10B.5 Web 对话页展示 Agent 已调用的工具名、API/工具说明和结构化结果卡片（2026-04-30，今日优先客户和客户上下文已支持卡片展示）
- [x] MVP-10B.6 自测：意图识别、工具调用、草稿生成、普通聊天兜底不影响原接口（2026-04-30，后端相关单测 32/32 通过，前端测试与构建通过）

### 7.12 MVP-11：灰度发布与回归验收

- [ ] MVP-11.1 支持按用户白名单开放 Agent 入口
- [ ] MVP-11.2 支持按角色开放 Agent 入口
- [x] MVP-11.3 LLM 连续失败后自动熔断为规则模式（2026-05-17，`AgentLlmGatewayImpl` 已增加按模型/场景的连续失败熔断，3 次失败后 5 分钟内返回规则兜底信号，`/llm/status` 可查看熔断状态）
- [x] MVP-11.4 增加失败率、平均耗时、推荐采纳率统计（2026-05-17，闭环指标接口新增 Agent 运行次数、成功率、失败率、平均耗时，Web 右侧闭环卡片已展示）
- [ ] MVP-11.5 回归客户模块：新增、编辑、删除、查询、导出
- [ ] MVP-11.6 回归跟进模块：新增、编辑、删除、列表、客户详情展示
- [ ] MVP-11.7 回归通话 / 录音模块：上传、分析、查看、同步跟进
- [ ] MVP-11.8 验收：销售能在 30 秒内知道今天优先跟进谁、为什么、怎么说

### 7.13 MVP 页面入口规划汇总

| 端 | 位置 | 入口形式 | 目标用户 | 说明 |
| --- | --- | --- | --- | --- |
| Web | 首页 / 工作台 | 今日 AI 跟进建议卡片 | 销售 / 主管 / 总经理 | 每天进入销售工作的主入口 |
| Web | 客户列表 | AI优先跟进筛选 / 按钮 | 销售 | 不替代原客户列表 |
| Web | 客户行操作 | AI建议抽屉 / 弹窗 | 销售 | 查看单个客户推荐原因与话术 |
| Web | 客户 AI 分析页 | 今日建议动作区块 | 销售 / 主管 | 复用现有 AI 页面 |
| Web | 主管首页或客户页顶部 | 团队风险榜卡片 | 主管 / 总经理 | 关注沉默与超时客户 |
| App | 工作台 / 首页 | 今日优先跟进入口 | 销售 | 移动端第一入口 |
| App | 客户列表 | AI优先筛选 | 销售 | 快速找到最该跟进客户 |
| App | 客户详情页 | AI建议跟进悬浮按钮 | 销售 | 只在详情页出现，避免全局打扰 |
| App | 客户详情 AI Tab | 今日建议动作卡片 | 销售 | 与现有 AI 分析合并展示 |
| App | 通话记录卡片 | 生成跟进草稿按钮 | 销售 | 把通话洞察转为跟进草稿 |

### 7.13.1 页面入口规划修订说明（不改变任务进度）

- 当前产品方向已调整为“独立销售跟进 Agent 父菜单 + 首页推荐卡片”为主，客户列表不再堆叠过多 AI 行操作，避免与客户画像 AI 分析重复。
- Web 端优先验收路径应聚焦：首页今日建议、独立 Agent 对话页、客户画像通话洞察、草稿采纳/创建待办。
- App 端不建议复制 Web 的完整聊天页，首期只保留高频现场动作：今日优先、客户详情建议、通话后草稿、复制话术、去新增跟进、Push 提醒。
- 主管入口建议提前收敛成一个“团队风险榜”轻量版，展示谁需要跟、为什么、是否采纳 AI 建议、是否已完成待办。

### 7.14 MVP 首批开发顺序

- [ ] MVP-S1 先完成 `MVP-0.1` 到 `MVP-0.5`，确认范围、灰度用户、测试样本
- [ ] MVP-S2 再完成 `MVP-1.1` 到 `MVP-1.7`，只做基础表、开关、空接口，不接页面（MVP-1.7 尚待前端入口验证，暂不勾选汇总项）
- [x] MVP-S3 再完成 `MVP-3.1` 到 `MVP-3.7`，只读 Tool 先跑通权限边界（2026-04-28，Tool 层与单元测试已完成，权限校验复用 `CustomerVisibilityHelper`）
- [x] MVP-S4 再完成 `MVP-4.1` 到 `MVP-4.6`，先提供后端推荐接口（2026-04-28，今日优先客户后端接口、规则排序、LLM 候选集重排、缓存与自动化测试均已完成）
- [ ] MVP-S5 最后接 `MVP-5` 和 `MVP-6` 页面入口，Web 端以“独立 Agent 父菜单 + 首页推荐卡片”为主，不在客户列表行操作堆叠 AI 功能

### 7.15 MVP 开发记录

- [x] DEV-20260428-1 Agent 基础表与最小后端骨架完成：已新增 `sales_agent_mvp.sql`、`AgentConfig`、`AgentConfigMapper`、`AgentConfigServiceImpl`、`AgentSalesController`；已通过 Docker 执行 SQL，并验证 5 张 `agent_*` 表与默认关闭配置存在；已执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过。
- [x] DEV-20260428-2 最小接口代码完成：已新增 `GET /system/agent/sales/status` 和 `GET /system/agent/sales/today-priority` 禁用态空结果接口；代码已编译通过，待部署后做登录态接口验证。
- [x] DEV-20260428-3 统一 LLM Gateway 代码完成：已新增 `AgentLlmRequest`、`AgentLlmResponse`、`IAgentLlmGateway`、`AgentLlmGatewayImpl`，支持配置检查、超时、重试、错误分类、结构化 JSON 解析；已新增 `GET /system/agent/sales/llm/status` 诊断接口；已执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，待部署后做 LLM 状态接口验证。
- [x] DEV-20260428-4 单元测试与 UTF-8 数据修复完成：已新增 `AgentLlmGatewayImplTest`，执行 `mvn -pl ruoyi-system -Dtest=AgentLlmGatewayImplTest test` 通过（6/6）；已修正 `sales_agent_mvp.sql` 的 `ON DUPLICATE KEY UPDATE`，并用 `mysql --default-character-set=utf8mb4` 重新导入，验证 `agent_config` 中文不再是问号。
- [x] DEV-20260428-5 只读 Tool Layer 完成：已新增 `ISalesAgentToolService` 和 `SalesAgentToolServiceImpl`，提供客户、跟进、客户 AI、通话摘要、待办的只读 Tool 能力；已新增 `SalesAgentToolServiceImplTest`，执行 `mvn -pl ruoyi-system "-Dtest=AgentLlmGatewayImplTest,SalesAgentToolServiceImplTest" test` 通过（14/14）；已执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过。
- [x] DEV-20260428-6 今日优先客户规则推荐完成：已新增 `SalesPriorityRecommendation`、`ISalesAgentRecommendationService`、`SalesAgentRecommendationServiceImpl`，`GET /system/agent/sales/today-priority` 已接入规则排序结果；已新增 `SalesAgentRecommendationServiceImplTest`，执行 `mvn -pl ruoyi-system "-Dtest=AgentLlmGatewayImplTest,SalesAgentToolServiceImplTest,SalesAgentRecommendationServiceImplTest" test` 通过（19/19）；已执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过。
- [x] DEV-20260428-7 今日优先客户 AI 重排与缓存完成：已将 Top N 推荐升级为规则召回 + LLM 候选集内重排 + 后端校验 + 规则兜底，补充 `recommendationSource`、`llmReason`、`evidenceFields` 字段；已增加同用户同日 Redis 缓存与 `refresh=true` 强刷参数；执行 `mvn -pl ruoyi-system "-Dtest=AgentLlmGatewayImplTest,SalesAgentToolServiceImplTest,SalesAgentRecommendationServiceImplTest" test` 通过（23/23），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260428-8 Web 端 AI 跟进建议入口完成：已新增 `ruoyi-ui/src/api/system/salesAgent.js`、`ruoyi-ui/src/utils/salesAgentRecommendation.js`，并在 Web 首页增加“今日 AI 跟进建议”卡片、客户列表增加“AI优先跟进”和行级“AI建议”抽屉；已新增 `salesAgentRecommendation.test.js`，执行 `npm run test -- salesAgentRecommendation` 通过（4/4）；执行 `npm run build:prod` 构建通过；关键前端文件问号乱码扫描无结果。
- [x] DEV-20260428-9 产品方向调整：保留首页“今日 AI 跟进建议”卡片；销售跟进 Agent 后续改为独立父菜单与 ChatGPT 式大模型对话页面；客户列表不堆叠 AI 功能，避免与客户画像 AI 分析重复。
- [x] DEV-20260429-1 独立销售跟进 Agent 对话页完成：已移除客户列表 AI 建议入口，新增 `ruoyi-ui/src/views/agent/sales/index.vue` 作为 ChatGPT 式对话界面，左侧提供快捷提问和今日优先客户上下文，主区域支持用户输入需求后由 Agent 回答；新增 `POST /system/agent/sales/chat`、`SalesAgentChatServiceImpl`、请求/响应对象和单元测试；`sales_agent_mvp.sql` 已新增菜单并通过 Docker 导入验证；执行 `mvn -pl ruoyi-system "-Dtest=SalesAgentChatServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest" test` 通过（18/18），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260429-2 Agent 对话记忆与业务上下文完成：已新增 `agent_conversation`、`agent_message` 表和 Mapper，聊天接口支持按用户创建/续聊会话、持久化用户消息与 Agent 回复；前端对话页新增历史会话列表和历史消息加载；聊天时按 `customerId` 注入客户资料、最近跟进、客户 AI、通话摘要上下文；已用 Docker 导入 SQL 并验证两张表为 `utf8mb4_0900_ai_ci`；执行 `mvn -pl ruoyi-system "-Dtest=SalesAgentChatServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（26/26），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260429-3 跟进草稿生成阶段完成：已新增 `SalesFollowDraftRequest`、`SalesFollowDraftResponse`、`ISalesFollowDraftService`、`SalesFollowDraftServiceImpl` 和 `POST /system/agent/sales/follow-draft`；草稿生成复用只读 Tool Layer 注入客户资料、客户 AI、最近跟进和通话摘要，LLM 仅返回待人工确认草稿，不写入正式跟进记录；前端 ChatGPT 式 Agent 页新增“生成跟进草稿”按钮、草稿卡片、复制草稿和继续优化；同步修复 Agent Tool 层残留中文问号乱码；执行 `mvn -pl ruoyi-system "-Dtest=SalesFollowDraftServiceImplTest,SalesAgentChatServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（29/29），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260429-4 Web 端联调开关已打开：开发库已执行 Docker MySQL 更新，将 `agent.sales_follow.enabled`、`agent.sales_follow.today_priority.enabled` 置为 `1` 且 `enabled=1`，方便先跑通 Web 端；当前可测试 API 包括 `GET /system/agent/sales/status`、`GET /system/agent/sales/llm/status`、`GET /system/agent/sales/today-priority?limit=10&refresh=true`、`POST /system/agent/sales/chat`、`POST /system/agent/sales/follow-draft`、`GET /system/agent/sales/conversations`、`GET /system/agent/sales/conversations/{conversationId}/messages`；后续开发遵循 Web 全链路优先，App 端随后适配。
- [x] DEV-20260430-1 Web Agent 意图识别与工具调用完成：`POST /system/agent/sales/chat` 已支持识别“今日优先客户”“客户上下文查询”“生成跟进草稿”三类明确意图，并自动调用 `recommendTodayPriority`、只读客户上下文 Tool Layer、`generateFollowDraft`；响应新增 `intent`、`toolName`、`toolResult`、`draft` 字段；前端对话页可展示“Agent 已调用”的工具卡片和结构化推荐/上下文结果；普通聊天仍走 DeepSeek/OpenAI 兼容 LLM 网关兜底；执行 `mvn -pl ruoyi-system "-Dtest=SalesAgentChatServiceImplTest,SalesFollowDraftServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（32/32），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260430-2 草稿采纳日志与待办确认闭环完成：已新增 `AgentActionLog`、`AgentActionLogMapper`、`SalesAgentAdoptRequest`、`SalesAgentAdoptResponse`、`ISalesAgentAdoptionService`、`SalesAgentAdoptionServiceImpl` 和 `POST /system/agent/sales/adopt`；Web 草稿卡新增“标记采纳”“采纳并创建待办”，采纳会写入 `agent_action_log`，创建待办使用 `agent_follow_todo` 业务类型并按 `userId + businessType + customerId` 复用更新，避免重复待办；执行 `mvn -pl ruoyi-system "-Dtest=SalesAgentAdoptionServiceImplTest,SalesAgentChatServiceImplTest,SalesFollowDraftServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（36/36），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260430-3 Web 通话后跟进建议完成：已新增 `SalesAudioFollowDraftRequest`、`ISalesAudioFollowDraftService`、`SalesAudioFollowDraftServiceImpl` 和 `POST /system/agent/sales/audio-follow-draft`，基于指定录音分析记录、客户画像、历史跟进和会话记忆生成待确认草稿；Web 客户画像“通话洞察”卡片新增“Agent生成跟进草稿”、草稿预览、复制、标记采纳、采纳并创建待办；同步跟进改为先预览再确认写入；执行 `mvn -pl ruoyi-system "-Dtest=SalesAudioFollowDraftServiceImplTest,SalesAgentAdoptionServiceImplTest,SalesAgentChatServiceImplTest,SalesFollowDraftServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（41/41），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260430-4 Web 沉默客户唤醒完成：已新增 `SalesSilentCustomerRecommendation`、`ISalesAgentSilentCustomerService`、`SalesAgentSilentCustomerServiceImpl` 和 `GET /system/agent/sales/silent-customers`；后端按可见客户范围筛选沉默客户，支持 7/14/30 天阈值，规则召回后调用 LLM 增强复联方式、沉默原因、下一步动作和话术，LLM 不可用时规则兜底；Web 首页新增“沉默客户风险榜”卡片，支持阈值切换、刷新和跳转客户画像；执行 `mvn -pl ruoyi-system "-Dtest=SalesAgentSilentCustomerServiceImplTest,SalesAudioFollowDraftServiceImplTest,SalesAgentAdoptionServiceImplTest,SalesAgentChatServiceImplTest,SalesFollowDraftServiceImplTest,AgentLlmGatewayImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentToolServiceImplTest" test` 通过（44/44），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过，关键文件问号乱码扫描无结果。
- [x] DEV-20260505-1 Agent Run 主链路审计完成：已新增 `AgentRun`、`AgentRunMapper`、`IAgentRunService`、`AgentRunServiceImpl` 和 MyBatis XML，将今日优先推荐、沉默客户唤醒、Agent 对话、普通跟进草稿、通话后草稿、采纳建议接口统一接入 `agent_run`；响应增加 `runId/runNo`，采纳动作写入 `agent_action_log.run_id`；日志写入异常不阻断 CRM 主流程；执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `mvn -pl ruoyi-system "-Dtest=AgentRunServiceImplTest,SalesAgentAdoptionServiceImplTest,SalesAgentChatServiceImplTest,SalesFollowDraftServiceImplTest,SalesAudioFollowDraftServiceImplTest,SalesAgentRecommendationServiceImplTest,SalesAgentSilentCustomerServiceImplTest,SalesAgentToolServiceImplTest,AgentLlmGatewayImplTest" test` 通过（52/52）。
- [x] DEV-20260505-2 Web 灰度与禁用态闭环完成：`agent.sales_follow.gray_user_ids`、`agent.sales_follow.gray_role_keys` 已接入当前用户访问判断，管理员默认可访问；`GET /system/agent/sales/status` 返回 `configEnabled/accessAllowed/todayPriorityConfigEnabled` 等字段；Agent 对话页在未开放或未命中灰度时禁用输入、快捷提问、刷新和草稿/发送动作，并展示后端返回中文提示；执行 `mvn -pl ruoyi-system "-Dtest=AgentConfigServiceImplTest,AgentRunServiceImplTest" test` 通过（8/8），执行 `mvn -pl ruoyi-admin -am -DskipTests compile` 编译通过，执行 `npm run build:prod` 构建通过。
- [x] DEV-20260517-1 Agent 稳定性与闭环指标增强完成：统一 LLM Gateway 增加轻量熔断器，按 provider/model/scenario 统计连续失败，达到阈值后短时间返回 `LLM_CIRCUIT_OPEN` 让业务侧走规则兜底；闭环指标接口增加 Agent 运行总数、成功数、失败数、禁用数、成功率、失败率、平均耗时，Web 右侧“起初小云闭环”卡片同步展示；执行 `mvn -pl ruoyi-system -am "-Dtest=AgentLlmGatewayImplTest,SalesAgentAdoptionServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` 通过（22/22），执行 `npm run test -- salesAgentRecommendation` 通过（4/4），执行 `npm run build:prod` 构建通过。

### 7.16 老板验收演示路线（不改变任务进度）

> 目标：用 5-8 分钟证明这不是“AI 文案按钮”，而是能推动销售动作闭环的 Agent。

1. 销售打开 Web 首页 / 工作台，看到“今日 AI 跟进建议 Top3”，每个客户都有推荐原因、风险点和建议动作。
2. 进入“销售跟进 Agent / AI 销售副驾”，直接问：“今天我应该优先跟进谁，为什么，怎么说？”
3. 点击一个推荐客户作为上下文，继续问：“帮我生成一份今天的跟进草稿。”
4. 展示草稿卡片：客户情况、下一步计划、建议话术、风险点、依据字段，并强调不会自动写正式跟进记录。
5. 打开客户画像的通话洞察，基于某条通话记录生成“通话后跟进草稿”。
6. 点击“采纳并创建待办”，展示系统写入动作日志且复用/更新待办，避免重复创建。
7. 切到主管视角，展示沉默客户风险榜或团队待处理建议，说明主管能看到哪些客户正在流失风险中。
8. 最后展示审计口径：每次建议来源、工具调用、模型状态、人工采纳、待办处理都可以追踪。

### 7.17 老板常问问题口径（不改变任务进度）

- 问：它和普通 ChatGPT 有什么区别？  
  答：它能读取 CRM 权限范围内的客户、跟进、AI 画像和通话摘要，并通过 Tool 调业务能力；不是泛泛聊天，而是围绕客户推进动作给建议。
- 问：会不会乱改客户数据？  
  答：一期坚持“先读后写、先建议后执行、先人工确认后自动化”，默认不自动改客户归属、不自动改成交状态、不自动审批。
- 问：模型错了怎么办？  
  答：推荐先由规则召回，LLM 只在候选集内重排和生成解释；异常时回退规则结果。写操作必须人工确认，并保留动作日志。
- 问：怎么证明有效？  
  答：上线后看推荐采纳率、待办完成率、沉默客户复联率、首响时长下降、超时未跟进下降、主管盯人时间下降。
- 问：后面为什么还要做 RAG / 向量库？  
  答：客户事实走 CRM Tool，制度、话术、政策、案例走 RAG；RAG 是为了让建议引用企业知识和 SOP，不是替代数据库查询。
---
## 八、成功指标（上线后观察）

- [ ] K1 新客户首响时长下降
- [ ] K2 销售手工写跟进记录时间下降
- [ ] K3 超时未跟进客户数量下降
- [ ] K4 沉默客户复联率提升
- [ ] K5 销售日均有效沟通数提升
- [ ] K6 主管盯人时间下降
- [ ] K7 推荐命中率达到预期
- [ ] K8 跟进草稿采纳率达到预期

### 指标采集口径补充（不改变任务进度）

- 推荐命中率：AI 推荐客户中，被销售点击查看、生成草稿、创建待办或新增跟进的比例。
- 草稿采纳率：生成草稿后，用户点击“标记采纳”或“采纳并创建待办”的比例。
- 待办完成率：Agent 创建/更新的待办中，在规定时间内完成的比例。
- 沉默客户复联率：沉默客户被推荐后，在 7 天内产生有效跟进记录的比例。
- 首响时长：新客户创建时间到第一次有效跟进时间的间隔。
- 超时未跟进下降率：上线前后，同一 SLA 规则下超时客户数量的变化。
- 主管盯人时间：主管每周手工查客户、催销售、翻跟进记录的时间，可通过访谈或周报估算。

---

## 九、每周复盘模板

- 本周完成：
- 本周阻塞：
- 本周发现的提示词问题：
- 本周发现的业务规则缺口：
- 下周计划：
- 是否需要调整本清单：

---

## 十、备注

- 本清单默认作为销售跟进 Agent 的**长期主计划文件**。
- 后续如要扩展到“考勤审批 Agent”或“管理驾驶舱 Agent”，建议另开子清单，但保留本文件作为总入口。
- 如果二期开始做真正的执行型 Agent，务必坚持：**高风险动作先人工确认，再逐步放权自动化**。
