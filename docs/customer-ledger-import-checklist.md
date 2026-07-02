# 客情台账批量导入优化清单

更新时间：2026-05-22

本文档用于后续正式代码优化时保持上下文一致，尤其防止把“拜访时间”“最近跟进时间”“总表和人员分表优先级”等业务语义弄混。每次开始实现前先读本文件；如果实现过程中发现本文与真实数据或用户最新口径冲突，必须先更新本文，再改代码。

## 1. 已确认业务语义

- `客情台账` sheet 是客户全集/汇总表，不可丢。
- 各具体归属人员 sheet 是增强数据源，里面可能有更完整的客户分类、行业类别、主营产品、需求字段、拜访信息等。
- `统计`、`电话汇总` 暂不作为客户导入源，只可作为参考。
- `到访日期` 和 `拜访时间` 表示实地到访/拜访日期，不等于最近跟进时间。
- `拜访时间` 可能包含多个日期，例如 `25.08.18 26.1.30 26.3.13`，含义是多次实地拜访。
- `customer_info.visit_date` 应存最近一次实地拜访日期。
- `customer_info.visit_count` 应来自 Excel 到访次数，或由拜访日期数量补齐；两者不一致时进入预览警告。
- `customer_info.last_follow_time` 必须从合并后的 `客情` 文本中提取最新跟进事件日期，不能直接用拜访时间代替。
- `客情` 是跟进历史来源，应按日期段拆成多条 `customer_follow_record`。
- `客情` 中包含 `电话` 的段落对应电话跟进，包含 `拜访` 或 `到访` 的段落对应拜访跟进，其他归类为其他跟进。
- 多号码电话必须保留，不能截断，不能只保留第一个号码。
- `客户分类` 和 `意向` 是两个不同业务维度，严禁混用。
- `客户分类` 才是 A/B/C/D 类客户，例如 `A`、`A类`、`B类`、`C类`、`D类`。
- `意向` 是意向状态/强弱，例如 `非本案客户`、`高`、`一般`、`无`。
- `状态` 不做潜在/意向/成交转换，直接按 Excel 的四个业务状态保留：`到访`、`非到访`、`交付`、`签约`。

## 2. 已抽样/统计事实

- 主 sheet `客情台账` 有 1934 条数据行。
- 人员 sheet 合计约 1848 条数据行。
- 人员 sheet 中约 1783 行可与总表匹配。
- 人员 sheet 约 65 行无法唯一匹配或有歧义，需要预览提示。
- 总表约 299 行未在人员 sheet 中找到，所以不能只导人员 sheet。
- 人员 sheet 可补齐总表空字段，特别是：
  - `客户分类` 可补约 648 条。
  - `面积㎡`、`场地性质`、`成交抗性`、`主营产品`、`行业代码/类别`、`需求户型`、`需求面积/㎡`、`到访渠道` 等均有补充价值。
- 总表字段问题：
  - 企业名称空约 215 行。
  - 联系电话空约 30 行。
  - 企业名称和电话都空约 5 行。
  - 客情非空约 1933 行。
  - 拜访时间非空约 218 行。
- 客情中大多数记录含日期痕迹。
- 电话字段存在多号码、换行、分隔符、超长字符串。
- 面积/需求面积存在区间、土地单位和模糊表达，例如 `500-600`、`20亩土地`、`80亩`、`几十亩`、`十几亩`、`2-3千平方`。
- `20亩土地` 在 `需求面积/㎡` 中是字符串单元格，不是数字单元格；当前数据库 `required_area decimal(10,2)` 无法无损承接。
- 金额类字段也存在单位和近似表达，例如 `40万`、`20亿`、`1000万左右`、`1-2千万左右`。
- 数量类字段也存在单位表达，例如宿舍数量 `44间`。
- 需求面积可能混入楼层语义，例如 `2000左右`、`二楼700`；其中 `二楼700` 同时表达楼层偏好和面积。
- `意向` 的主要值是 `无`、`一般`、`高`、`非本案客户`，不是 A/B/C/D。
- `客户分类` 的主要值是 A/B/C/D 及大小写/带“类”的变体。
- 个别人员 sheet 存在额外字段，例如 `注册金/万`。
- 个别人员 sheet 列结构不完全一致，导入必须按表头名识别字段，不能按固定列号。
- 2026-05-21 最终复核结果：
  - 工作簿共 14 个 sheet，其中 12 个是客户导入来源，`统计`、`电话汇总` 仍不作为导入来源。
  - 导入来源 sheet 未发现清单之外的新业务表头；`统计`、`电话汇总` 中的行业统计列、`接通量`、`有意向`、`加微信` 只属于汇总辅助信息。
  - 工作簿内存在公式单元格和合并单元格，导入解析必须读取客户来源 sheet 的值和表头，不要解析统计图表或依赖单元格样式。
  - 部分人员 sheet 末尾存在 `客户分类规则` 说明行，且企业名称、联系电话为空；这类说明/规则行不能当客户导入。
  - `拜访时间`、`到访日期` 除常规日期外，还出现 Excel 日期序列号、`######`、`2024..4.10`、`11.15杨`、`陈建胜介绍` 等异常或备注型内容。
  - `客情` 中存在大量只有月日、无年份的跟进片段，也有上午/下午/具体时分等时间描述；无法确定年份的日期不能强行写入 `last_follow_time`。
  - `需求面积/㎡` 中除了面积，还存在 `两幢`、`整栋`、`一层`、`1.2.3层`、`楼上2层+一楼一间`、`一楼800+楼上一层` 等楼层/幢数/空间诉求。
  - `租金/元` 中混有年租、英文 `w` 表示万、单价、分楼层单价、总租期金额和疑似面积误填，例如 `40w/年`、`7元/㎡`、`一楼9,2楼8元`、`600万（20年）`、`3-4千平方左右`。
  - 源 sheet 合并扫描中存在企业名称或电话为空的行，最终导入必须在跳过说明行后重新计算有效客户数、问题行数和人工确认行数，不能把本清单中的统计值写死到代码里。

## 3. 隐私和分析边界

- 不在回复或日志中输出完整客户数据。
- 调试时只允许输出表头、统计、行号、字段名、长度、是否为空、脱敏后的电话长度等。
- 需要样本时最多取少量行，并脱敏企业名、联系人、电话、地址、客情正文。
- 导入预览给前端展示时可以展示用户上传数据，但后端日志不得打印完整明文客户信息。

## 4. Excel 字段映射

| Excel 字段 | 目标字段/用途 | 处理规则 |
|---|---|---|
| 状态 | 建议新增 `visit_status` 或将 `customer_status` 改为字符串枚举 | 不做数字转换，直接保存 `到访`/`非到访`/`交付`/`签约`；未知值进入警告 |
| 到访次数 | `visit_count` | 数字直接入库；为空时可由拜访日期数量补齐 |
| 企业名称 | `customer_name` | 客户匹配核心字段；为空时不可简单丢弃，导入时使用 `待补充{序号}` 稳定临时名称并生成问题提示 |
| 联系人 | `contact_person` | 客户匹配辅助字段 |
| 性别 | `gender` | 原样保存，必要时规范为男/女 |
| 联系电话 | `contact_phone` | 保留原始多号码字符串，另做标准化号码用于匹配 |
| 意向 | `intention` | 原样保留并规范为 `无`/`一般`/`高`/`非本案客户`；不得写入 A/B/C/D |
| 区域 | `region` | 原样保存 |
| 企业地址 | `company_address` | 原样保存 |
| 行业代码/类别 | `industry_type` | 人员 sheet 通常更完整，冲突时进入预览 |
| 主营产品 | `main_products` | 人员 sheet 可能更完整，冲突时进入预览 |
| 上年产值/万 | `output_value` | 统一折算为“万元”后只保存解析值；`40万`=40，`20亿`=200000，`1-2千万左右`取区间中值 |
| 上年税收/万 | `tax_revenue` | 同上，统一折算为“万元”后只保存解析值 |
| 场地性质 | `site_nature` | 原样保存 |
| 租金/元 | `rent` | 兼容 `30万/年`、`2000左右`、区间等文本，折算为元后只保存解析值 |
| 面积㎡ | `area` | 区间取中值，亩折算平方米；不再保存原文/解析两份 |
| 企业痛点 | `pain_points` | 原样保存 |
| 成交抗性 | `deal_resistance` | 当前缺库表和后端字段，必须补齐 |
| 需求面积/㎡ | `required_area` + `required_floor` + `required_space_note` | 面积只保存兼容解析后的数值；支持 `20亩土地` 折算、`二楼700` 拆出楼层和面积；纯空间诉求进入备注/警告 |
| 需求户型 | `required_layout` | 原样保存 |
| 宿舍数量 | `dormitory_count` | `44间` 解析为 44，只保存解析值 |
| 车位 | `parking_spaces` | 数字入库；非数字进入警告 |
| 到访日期 | `visit_date` 来源之一 | 只代表实地到访/拜访 |
| 到访渠道 | `visit_channel` | 原样保存 |
| 客情 | `customer_situation` + `customer_follow_record` | 合并后按日期段拆跟进记录 |
| 客户分类 | `customer_category` | 人员 sheet 通常更可信，标准化为 `A`/`B`/`C`/`D`；不得写入 `无`/`一般`/`高` |
| 归属人员 | `owner_name` + `owner_id` | 匹配 `sys_user`，无法匹配时保留名字并出警告 |
| 拜访时间 | `visit_date` + 拜访类跟进记录 | 可能多日期，只代表实地拜访，不代表最新跟进；支持 Excel 日期序列号，异常文本进入 warning |
| 注册金/万 | 建议 `registered_capital` | 仅部分人员 sheet 有，建议作为可选扩展字段 |

## 5. 数据库改造清单

- [x] 将 `customer_info.contact_phone` 扩为 `varchar(200)` 或 `varchar(255)`，支持多号码。
- [x] 状态字段改造：新增 `customer_info.visit_status varchar(20)` 或将现有 `customer_status` 从 tinyint 改为字符串枚举；推荐新增 `visit_status`，避免破坏现有历史逻辑。
- [ ] 如果保留旧 `customer_status`，导入客情台账时不得用它承载到访/非到访/交付/签约，需以后续业务明确后再决定是否同步。
- [x] 新增 `customer_info.deal_resistance text null`。
- [x] 新增 `customer_info.dormitory_count int null`。
- [x] 新增 `customer_info.dormitory_count_raw varchar(50) null`。
- [x] 评估是否新增 `customer_info.registered_capital decimal(12,2) null`。阶段1已新增。
- [x] 新增面积原始值和区间字段：
  - `area_raw varchar(100) null`
  - `area_min decimal(12,2) null`
  - `area_max decimal(12,2) null`
  - `required_area_raw varchar(100) null`
  - `required_area_min decimal(12,2) null`
  - `required_area_max decimal(12,2) null`
  - `required_floor varchar(50) null`
  - `required_space_note varchar(255) null`
- [x] 为金额类字段新增原始值和区间字段：
  - `output_value_raw varchar(100) null`
  - `output_value_min decimal(14,2) null`
  - `output_value_max decimal(14,2) null`
  - `tax_revenue_raw varchar(100) null`
  - `tax_revenue_min decimal(14,2) null`
  - `tax_revenue_max decimal(14,2) null`
- [x] 为租金新增原始值和区间字段：
  - `rent_raw varchar(100) null`
  - `rent_min decimal(14,2) null`
  - `rent_max decimal(14,2) null`
  - `rent_unit_type varchar(30) null`
  - `rent_period varchar(30) null`
  - `rent_note varchar(255) null`
- [ ] 评估是否新增客户电话明细表 `customer_contact_phone`，用于一个客户多个标准化号码的精确匹配。
- [x] 新增导入批次表，记录文件名、总行数、成功数、警告数、失败数、操作人、时间、状态。
- [x] 新增导入问题表，记录 sheet、行号、字段、问题类型、源值摘要、处理建议。
- [x] 新增导入来源追踪，至少能记录 `source_file_hash`、`source_sheet`、`source_row`、`source_segment_hash`。
- [x] 跟进记录需要幂等去重，避免同一 Excel 反复导入生成重复跟进。阶段5已在 Preview 生成候选 `source_segment_hash` 和重复摘要，阶段8已在 commit 落库时按来源片段判重。

## 6. 后端实现清单

- [ ] 新增专用接口，不复用普通客户导入：
  - [x] `POST /system/customer/ledger/import/preview`
  - [x] `POST /system/customer/ledger/import/commit`。阶段7已开放客户主表最小安全写库，阶段8已补齐跟进/来源追踪正式写库，阶段11已补齐冲突策略入参。
  - [x] `GET /system/customer/ledger/import/history`
  - [x] `GET /system/customer/ledger/import/issues`
- [x] Preview 阶段只解析不入库。
- [x] Commit 阶段必须基于 preview token 执行，且要事务化。阶段6已实现审计提交事务；阶段7已实现客户主表写库事务；阶段8已开放跟进和来源追踪写库。
- [x] 解析 Excel 时按表头名识别字段，不能按固定列号。
- [x] 总表先建基础客户池，人员分表再补齐/校正。阶段4已在 Preview 融合预览中实现，阶段7已在客户主表 commit 中复用同一规则。
- [x] 跳过说明/规则行：例如企业名称、联系电话等关键字段为空，且单元格中出现 `客户分类规则`、字段说明、统计说明的行，不应作为客户或失败行导入。
- [x] 匹配优先级（阶段4已用于 Preview 融合预览；commit 阶段需复用）：
  - 企业名称 + 标准化电话
  - 标准化电话唯一匹配
  - 企业名称 + 联系人
  - 企业名称 + 联系人 + 归属人员
  - 仍不唯一则进入人工确认，不自动合并
- [x] 合并规则（阶段4已用于 Preview 统计/冲突检测；阶段7已用于客户主表写库）：
  - 总表为空、人员表有值：补齐。
  - 双方都有值且相同：通过。
  - 双方都有值但不同：记录冲突，不能静默覆盖。
  - `状态` 仅允许 `到访`、`非到访`、`交付`、`签约`，不转换成潜在/意向/成交。
  - `客户分类`、`行业代码/类别`、`主营产品` 等细节字段可以提供“人员表优先”的默认建议，但仍要能追踪。
  - `客户分类` 仅接收 A/B/C/D 维度，`意向` 仅接收非本案客户/高/一般/无维度。
- [x] 修正现有代码中可能把 `intention` 当成 A/B 客户等级的统计/筛选逻辑，改用 `customer_category`。阶段10已完成画像统计和可视化口径修正。
- [x] 客情合并不能简单覆盖，应按日期段拆分、去重、合并。阶段5已在 Preview 中按日期段拆分并生成候选 segment hash；阶段8已在 commit 落库复用并写入跟进记录。
- [x] 拜访时间不能写成最近跟进时间。阶段5 Preview 的 `latestFollowDate` 只来自客情日期段。
- [x] `last_follow_time` 只从客情跟进事件的最大日期计算。阶段5 Preview 已计算候选最新跟进日期，阶段7已写入 `customer_info.last_follow_time`，且不使用拜访时间替代。
- [x] `visit_date` 从 `到访日期` 和 `拜访时间` 的实地拜访日期中取最大值。阶段7已写入 `customer_info.visit_date`。
- [ ] `visit_count` 与实地拜访日期数量不一致时给 warning。
- [x] `follow_type` 建议映射：
  - 0 电话
  - 1 拜访
  - 2 其他
- [x] 对 `DateExtractUtil` 或新解析器增加两位年份、多分隔符、多日期列表支持。
- [x] 日期解析器必须支持 Excel 日期序列号，例如 `45371`；同时识别 `######`、`2024..4.10`、`11.15杨`、`陈建胜介绍` 等异常或备注型内容并进入 warning。
- [x] 对数值字段增加宽容解析，失败时保留脱敏问题摘要，不让整批失败。阶段18起客户主表不再保存 raw/min/max 辅助字段。
- [x] 对面积类字段增加单位和区间解析，见“面积/数值解析规则”。阶段7已支持区间、亩、千平方、万平方等基础换算。
- [x] 对金额类字段增加万/千万/亿单位换算，统一入库为“万元”。阶段7已覆盖产值、税收、注册金等字段的基础换算。
- [x] 对数量类字段增加单位剥离，例如 `44间` -> 44。阶段7已覆盖宿舍数量。
- [x] 对 `二楼700` 这类值拆分为楼层偏好和面积数值。阶段7已写入 `required_floor` 和结构化面积。
- [x] 对 `整栋`、`两幢`、`一层`、`一层加一间`、`楼上2层+一楼一间` 这类需求面积字段中的非面积诉求，写入 `required_space_note` 并生成 warning，不要硬转面积。
- [x] 对租金增加兼容解析：年租/月租/总金额/单价/分楼层单价/疑似错填面积进入导入问题提示；客户主表只保留解析后的 `rent`。
- [ ] 对超长文本和字段长度做入库前校验。

## 7. 日期解析规则

- 支持明确日期：
  - `2023.8.26`
  - `2023/10/9`
  - `2023-10-10`
  - `2024..4.10`，可按容错规则视为 `2024.4.10`，但需要记录 warning
  - `25.08.18`
  - `26.1.30`
  - `26.3.13`
- 支持 Excel 日期序列号：
  - 例如 `45371` 这类数值出现在 `拜访时间` 时，应按 Excel 1900 日期系统转换为 `visit_date`，不再保存 raw。
  - 如果单元格内容是 `######` 或明显的显示溢出/无效占位，不能猜日期，进入 warning。
- 两位年份规则：
  - `25` 解释为 `2025`
  - `26` 解释为 `2026`
  - 仅接受合法年月日。
- `拜访时间` 字段可能包含多个日期，支持换行、空格、逗号、顿号、分号分隔。
- `拜访时间` 中可能混入人员/来源备注，例如 `11.15杨`、`陈建胜介绍`；能确定日期的部分可解析，备注部分必须保留在问题摘要或跟进内容中，不能静默丢弃。
- 客情中的 `月/日` 或 `月.日` 如果没有明确年份，不猜年份、不继承上下文年份：
  - 客情内容仍应拆分并写入跟进记录。
  - `follow_time` / `extracted_date` 留空，不参与最近跟进时间计算。
  - Preview/Commit 进入 `MONTH_DAY_WITHOUT_YEAR` 警告，方便后续人工补正。
- 同一行多个拜访日期时：
  - 每个日期可生成一条拜访类跟进记录。
  - 最新日期更新 `visit_date`。
  - 数量参与 `visit_count` 校验。
- 客情最新日期更新 `last_follow_time`，不受 `visit_date` 影响。

## 8. 面积/数值解析规则

- 面积、金额、数量类字段在表单和入库层只保留解析后的业务值；原始文本只作为解析过程输入和导入问题摘要，不进入客户主表。
- 标准单位统一为平方米。
- `1亩 = 666.6667㎡`，导入计算时建议保留 2 位小数。
- 面积示例：
  - `500` -> `area/required_area=500`。
  - `500-600` -> 取中值 `550`。
  - `20亩土地` -> 折算 `13333.40` 左右。
  - `10~15亩土地` -> 取折算区间中值 `8333.38` 左右。
  - `2-3千平方` -> 取中值 `2500`。
  - `1万平方左右` -> `10000`。
  - `2000左右` -> `2000`。
  - `二楼700` -> `required_floor=二楼`，`required_area=700`。
  - `1800+900` -> 不能确定同一面积口径时不强行相加，进入 warning。
  - `整栋`、`两幢`、`一层`、`1.2.3层`、`一层加一间` -> 写入 `required_space_note`，不填面积结构化值。
  - `楼上2层+一楼一间`、`一楼800+楼上一层` -> 能确定的面积数字可填入结构化字段，同时楼层/空间诉求写入 `required_space_note` 并 warning。
  - `几十亩`、`十几亩`、`差不多4亩` -> 能可靠解析的填业务值，否则只生成 warning。
- 中文数字需要分层处理：
  - `两千左右` 这类可明确换算的，解析为 2000 并标记 approx。
  - `六七十万` 这类范围表达，解析为 60-70 万并标记 approx。
  - `两幢`、`一层` 这类不是面积/金额的，不得按数字直接解析。
- `area` 和 `required_area` 作为统计值时，应明确使用中值/估算值；所有图表和统计接口需标识“按折算/估算面积统计”。
- 对无法可靠解析的值，不填结构化面积，生成 warning。
- 金额字段标准单位：
  - `上年产值/万`、`上年税收/万` 统一存为“万元”。
  - `40万` -> `40`。
  - `20亿` -> `200000`。
  - `1000万左右` -> `1000`，生成近似 warning。
  - `1-2千万左右` -> 取中值 `1500`，生成近似/区间 warning。
  - `几百万`、`不到1000万`、`规上（2800万左右）` 能可靠抽取数字时填业务值，并生成 warning。
  - `规上`、`D类` 等明显不是金额的值，不写金额字段并生成字段疑似错填 warning。
- 租金字段标准单位：
  - `租金/元` 统一存为“元”。
  - `40万/年`、`40w/年` -> 识别为年租，`w` 按“万”处理。
  - `20+万/年`、`20多万/年` -> 尽量提取下限为 `200000`，并标记近似 warning。
  - `600万（20年）` -> 识别为总租期金额并生成口径 warning，客户主表只保留解析金额。
  - `7元/㎡` -> 可解析为 `7`，但需要导入问题提示这是单价口径。
  - `一楼9,2楼8元` -> 解析风险高，进入 warning，不能把多楼层单价当总租金。
  - 如果内容明显不是租金，例如 `3-4千平方左右`，不写租金字段并生成字段疑似错填 warning。
- 数量字段规则：
  - `44间` -> `dormitory_count=44`。
  - `3个`、`2位` 等按字段语义剥离单位；单位不匹配时生成 warning。

## 9. 前端实现清单

- [ ] 客户管理页新增“批量导入客情台账”入口。
- [ ] 不再使用当前“只读取第一行填表单”的方式处理批量导入。
- [ ] 导入弹窗流程：
  - 上传文件
  - 解析预览
  - 总览统计
  - 字段覆盖/补齐统计
  - 冲突列表
  - 无法匹配列表
  - 错误行/警告行下载
  - 确认导入
  - 导入结果和历史
- [ ] 预览必须展示：
  - 总表客户数
  - 人员分表行数
  - 匹配成功数
  - 无法匹配数
  - 冲突数
  - 已跳过说明/规则行数
  - 可补齐字段数
  - 将创建的跟进记录数
  - 将创建的拜访记录数
- [ ] 对冲突字段提供处理策略：
  - 保留总表
  - 使用人员表
  - 跳过该字段
  - 标记待人工处理
- [ ] 页面提示语要明确：拜访时间不是最近跟进时间。
- [x] 客户列表和详情页只展示业务解析值，不再展示 raw/min/max/value 多份字段。
- [x] 编辑表单中面积类字段使用文本输入承接 `20亩土地`、`500-600`，失焦/提交时解析后写入唯一业务字段。
- [x] 编辑表单中产值、税收、租金、宿舍数量使用单字段文本输入承接兼容格式，不再展示“原文 + 解析值”双输入。
- [ ] 对 `required_floor` 提供展示或备注入口，避免 `二楼700` 中的楼层信息丢失。
- [ ] 对 `required_space_note` 提供展示或备注入口，避免 `整栋`、`两幢`、`一层加一间` 这类诉求丢失。
- [x] 租金只展示解析后的 `rent`；带单位文本导入时先折算为元，疑似错填通过导入问题列表提示，不在员工表单保留两套字段。
- [ ] 可视化图表必须同步改造：
  - 客户管理首页面积分布图。
  - 客户画像页面积/需求面积统计。
  - 后端 `selectAreaDistribution` 及任何使用 `required_area`、`area` 做 sum/avg/bucket 的 SQL。
  - 图表 bucket 应基于折算后的 `required_area`/`area` 统计值；明细页只展示解析后的业务值。
  - 对无法解析面积的客户单独归入“未解析/待确认”，不要混入“未填写”。
- [ ] 客户分类和意向相关图表必须分开：
  - `客户分类分布` 使用 `customer_category`，展示 A/B/C/D。
  - `意向分布` 使用 `intention`，展示非本案客户/高/一般/无。
  - 重点客户、重要客户等统计如果表达 A/B 类，必须基于 `customer_category in ('A','B')`，不能基于 `intention like 'A%' or 'B%'`。
  - 查询筛选项中“意向”和“客户分类”要分开，不要用一个字段承载两个含义。
- [ ] 状态筛选和状态分布图使用四态：到访、非到访、交付、签约；不要展示潜在/意向/成交这套转换结果。

## 10. 测试和验收清单

- [ ] 单元测试：字段映射。
- [ ] 单元测试：状态字段只接受并保留 `到访`、`非到访`、`交付`、`签约`。
- [ ] 单元测试：状态字段不会被转换为潜在/意向/成交或 0/1/2。
- [ ] 单元测试：多号码标准化。
- [x] 单元测试：`25.08.18 26.1.30 26.3.13` 解析为三个拜访日期。
- [ ] 单元测试：Excel 日期序列号 `45371` 可解析为 `visit_date`，不保存 raw。
- [ ] 单元测试：`######`、`陈建胜介绍` 不会被猜成日期，会进入 warning。
- [ ] 单元测试：`2024..4.10` 可容错解析并记录 warning。
- [x] 单元测试：客情按日期拆分为多条跟进记录。
- [x] 单元测试：`last_follow_time` 取客情最新日期，不能取拜访时间。
- [x] 单元测试：人员分表补齐总表空字段。
- [x] 单元测试：总表和人员分表冲突不静默覆盖。
- [ ] 单元测试：`客户分类` 的 `A类`、`c类`、`D` 标准化为 A/C/D。
- [ ] 单元测试：`意向` 的 `无`、`一般`、`高`、`非本案客户` 保留在 `intention`。
- [ ] 单元测试：A/B/C/D 不应进入 `intention`，`高/一般/无` 不应进入 `customer_category`。
- [ ] 单元测试：`500-600` 解析为单字段值 550。
- [ ] 单元测试：`20亩土地` 解析为 13333.33㎡。
- [ ] 单元测试：`10~15亩土地` 解析为单字段中值 8333.38 左右。
- [ ] 单元测试：`几十亩` 无法可靠解析时生成 warning，不写面积字段。
- [ ] 单元测试：`40万` 在产值/税收字段解析为 40 万元。
- [ ] 单元测试：`20亿` 在产值/税收字段解析为 200000 万元。
- [ ] 单元测试：`1-2千万左右` 解析为单字段值 1500 万元。
- [ ] 单元测试：`44间` 解析为 dormitory_count=44，客户主表不保存 raw。
- [ ] 单元测试：`2000左右` 解析为面积 2000 且 approx=true。
- [ ] 单元测试：`二楼700` 解析为 required_floor=二楼、required_area=700。
- [ ] 单元测试：`整栋`、`两幢`、`一层加一间` 写入 `required_space_note`，不硬转面积。
- [ ] 单元测试：`两千左右` 解析为 2000 且 approx=true，`两幢` 不按 2 平方解析。
- [ ] 单元测试：`40w/年` 识别为年租，`7元/㎡` 识别为单价，`600万（20年）` 识别为总租期金额。
- [ ] 单元测试：`客户分类规则` 说明行被跳过，不生成客户、不计入失败客户。
- [ ] 图表测试：面积分布图使用折算/解析后的统计值，未解析值单独分组。
- [ ] 集成测试：preview 不写入数据库。
- [x] 阶段8单元测试：commit 成功后客户、跟进、批次、问题记录一致。
- [x] 阶段8单元测试：同一 preview token 重复 commit 不重复创建跟进记录；同一文件同一行同一片段通过来源追踪避免重复。
- [ ] 异常测试：部分行错误不拖垮整批，除非是结构性错误。
- [ ] 构建校验：后端 Maven 构建。
- [ ] 构建校验：前端 build。
- [ ] 正式导入前必须备份数据库。

## 11. 实现顺序建议

1. [x] 先补数据库迁移脚本。
2. [x] 补 `CustomerInfo`、Mapper 字段闭环；`CustomerExportDTO` 仅修正意向字段命名，专用台账 DTO 留到导入阶段。
3. [x] 新建 ledger import DTO 和 service，不改旧 `importData` 行为。
4. [x] 实现 Excel 解析和 preview。
5. [x] 实现字段融合和冲突检测。
6. [x] 实现客情拆分和跟进记录幂等 Preview 预处理。
7. [ ] 实现 commit。阶段6已完成审计提交骨架；阶段7已完成客户主表最小安全写库；阶段8已完成客情跟进记录、实地拜访记录和来源追踪写库；前端冲突策略仍待实现。
8. 实现前端导入向导。
9. 跑测试和 dry-run。
10. 备份正式库后再导入。

## 12. 质量护栏

- 不要把 `拜访时间` 当成 `last_follow_time`。
- 不要把 `状态` 转换为潜在/意向/成交；状态必须保留到访/非到访/交付/签约。
- 不要把 `客户分类` 和 `意向` 混用；A/B/C/D 是客户分类，不是意向。
- 不要用 `intention like 'A%' or 'B%'` 统计重点客户，应使用 `customer_category`。
- 不要只导 `客情台账`，否则会丢人员分表里的细节。
- 不要只导人员分表，否则会丢总表中未出现在人员分表的客户。
- 不要按列号硬编码，必须按表头识别。
- 不要把 `客户分类规则` 等说明/规则行当成客户导入。
- 不要静默覆盖冲突字段。
- 不要截断多号码电话。
- 不要把复杂数值文本强行转 0。
- 不要把 `20亩土地` 这类土地单位直接按 20 平方米入库，必须折算为平方米。
- 不要把 `40万`、`20亿` 这类金额直接按原数字入库，必须按目标字段单位换算。
- 不要把 `二楼700` 只解析成 700 后丢掉楼层信息。
- 不要把 `整栋`、`两幢`、`一层加一间` 这类空间诉求当成普通面积数字，也不要丢弃。
- 不要把租金里的年租、单价/㎡、总租期金额和疑似面积错填混成同一个金额统计口径。
- 不要把 `44间` 因为不是纯数字而导入失败，必须剥离单位并只保存数量。
- 不要只改导入字段而忘记面积分布、画像统计和图表 SQL。
- 不要让一行脏数据导致整批失败。
- 不要在日志和回复中输出客户隐私明文。
- 不要在没有 preview 的情况下直接 commit。

## 13. 后续对话/上下文保护规则

- 如果上下文被压缩，先重新打开本文档，再继续实现。
- 如果用户给出新业务口径，先更新本文档，再更新代码。
- 如果代码现状和本文档冲突，先核实真实代码和数据库，再决定是否修改本文档。
- 如果遇到字段不确定，不猜测，放入 preview warning 或向用户确认。
- 每次实现结束后，在最终回复中说明哪些清单项已完成，哪些仍待处理。

## 14. 阶段开发进度

### 2026-05-21 阶段 1：数据承接底座

- [x] 新增幂等数据库升级脚本 `sql/customer_ledger_import_phase1.sql`。
- [x] 本地 Docker MySQL `customer_info` 已执行阶段1升级脚本。
- [x] 扩容 `contact_phone` 到 `varchar(255)`，支持多号码原文。
- [x] 新增 `visit_status` 承载台账四态，保留旧 `customer_status` 给现有成交/业绩逻辑。
- [x] 新增面积、需求面积、产值、税收、租金的 raw/min/max 字段。
- [x] 新增 `deal_resistance`、`dormitory_count`、`dormitory_count_raw`、`registered_capital`、`required_floor`、`required_space_note`、`rent_unit_type`、`rent_period`、`rent_note`。
- [x] 补齐 `CustomerInfo` 字段、getter/setter、`CustomerInfoMapper.xml` resultMap/select/insert/update。
- [x] 旧的首行 Excel 预览对台账四态和 raw 字段做了基础承接，但它仍不是正式批量导入入口。
- [x] 后端构建校验通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [ ] 尚未实现专用台账导入 preview/commit。
- [ ] 尚未实现客情拆分、日期解析、数值解析、冲突合并和幂等跟进记录。
- [ ] 尚未改造前端导入向导和可视化图表。

### 2026-05-21 阶段 2：客情台账 Preview 解析

- [x] 新增 `CustomerLedgerImportPreview`、`CustomerLedgerSheetSummary`、`CustomerLedgerImportIssue`。
- [x] 新增 `ICustomerLedgerImportService` 和 `CustomerLedgerImportServiceImpl`。
- [x] 新增接口 `POST /system/customer/ledger/import/preview`，不复用旧 `/system/customer/importData`。
- [x] Preview 只解析 Excel 并返回统计、问题摘要和 token，不写入数据库。
- [x] 解析按表头名识别字段，不按固定列号。
- [x] 自动识别来源 sheet，跳过 `统计`、`电话汇总`。
- [x] 跳过 `客户分类规则` 等说明行。
- [x] Preview 统计总表行、人员表行、有效客户行、空关键字段行、说明行、粗略匹配/未匹配/歧义行。
- [x] Preview 检查状态四态、意向、客户分类值域，不混用 A/B/C/D 与高/一般/无。
- [x] Preview 识别多号码、超长电话、复杂日期、Excel 日期序列号、`######`、多拜访日期、无年份月日客情。
- [x] Preview 识别复杂数值文本、需求面积中的空间诉求、租金口径混杂。
- [x] Preview 返回脱敏问题摘要，不返回完整客户明细。
- [x] 新增测试 `CustomerLedgerImportServiceImplTest`，并用真实 Excel 属性 `ledger.file` 跑通形态校验。
- [x] 后端测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest '-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx' test`。
- [x] 阶段3已补齐导入历史/问题表结构和查询入口；commit 仍未实现。
- [x] 阶段4已实现 Preview 层字段融合统计和冲突检测；客户/跟进记录写库仍未实现。

### 2026-05-21 阶段 3：导入审计表与历史/问题查询

- [x] 新增幂等数据库升级脚本 `sql/customer_ledger_import_phase3.sql`。
- [x] 本地 Docker MySQL 已创建 `customer_ledger_import_batch`、`customer_ledger_import_issue`、`customer_ledger_import_source` 三张审计/追踪表。
- [x] 新增领域对象 `CustomerLedgerImportBatch`、`CustomerLedgerImportIssue`、`CustomerLedgerImportSource`。
- [x] 新增 `CustomerLedgerImportMapper` 和 `CustomerLedgerImportMapper.xml`，提供批次、问题、来源追踪的插入与查询能力。
- [x] `ICustomerLedgerImportService` 和 `CustomerLedgerImportServiceImpl` 已开放批次历史、问题列表查询。
- [x] 新增接口 `GET /system/customer/ledger/import/history`。
- [x] 新增接口 `GET /system/customer/ledger/import/issues`。
- [x] 预览问题 DTO 已改名为 `CustomerLedgerImportPreviewIssue`，避免与数据库问题实体 `CustomerLedgerImportIssue` 发生 MyBatis 类型别名冲突。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest '-Dsurefire.failIfNoSpecifiedTests=false' test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段6已实现 `POST /system/customer/ledger/import/commit` 审计提交骨架。
- [x] 阶段6已支持把 commit 审计批次和脱敏问题摘要写入审计表；Preview 本身仍不写库。
- [x] 阶段3遗留的客户合并写库、客情拆分、跟进记录幂等和前端导入向导已分别由阶段7、阶段8、阶段9补齐。

### 2026-05-21 阶段 4：字段融合与冲突检测 Preview

- [x] Preview 已建立总表客户基础池和人员分表增强行集合，不把人员分表单独当作客户全集。
- [x] 新增 Preview 融合统计字段：匹配人员行、未匹配人员行、歧义人员行、可补齐字段数、相同字段数、冲突字段数。
- [x] 新增字段级统计：`fillableFields`、`sameFields`、`conflictFields`、`matchStrategies`，供前端导入向导展示字段补齐/冲突概览。
- [x] 已按优先级匹配人员分表：企业名称+标准化电话、标准化电话唯一匹配、企业名称+联系人、企业名称+联系人+归属人员。
- [x] 总表为空且人员表有值时只计入可补齐统计，不直接写库。
- [x] 双方都有值且业务规范化后相同时计入相同字段，例如 `A类` 和 `A` 视为同一客户分类。
- [x] 双方都有值但不同，会生成 `MERGE_FIELD_CONFLICT` 脱敏问题摘要，后续需由前端选择保留总表、使用人员表、跳过字段或人工处理。
- [x] 未匹配/歧义人员分表行会生成 `UNMATCHED_PERSON_ROW` 或 `AMBIGUOUS_CUSTOMER_MATCH`，不会自动合并。
- [x] 新增单元测试覆盖人员分表补齐总表空字段、冲突不静默覆盖、匹配策略统计。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest '-Dsurefire.failIfNoSpecifiedTests=false' test`。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest '-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx' test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段4遗留的冲突处理策略入参和 commit 写库已分别由阶段11、阶段7补齐。
- [x] 阶段4遗留的客情按日期拆分、跟进记录幂等和来源追踪落库已由阶段5、阶段8补齐。

### 2026-05-21 阶段 5：客情拆分与跟进记录幂等 Preview

- [x] Preview 已支持按明确日期拆分 `客情` 文本，生成候选跟进段，不输出客户明细。
- [x] 支持 `2023.8.26`、`2023/10/9`、`2023-10-10`、`2024..4.10`、`25.08.18`、`26.1.30`、`26.3.13` 等日期形态。
- [x] `拜访时间` 多日期列表可统计多条实地拜访候选，例如 `25.08.18 26.1.30 26.3.13` 统计为 3 条。
- [x] `latestFollowDate` 只从 `客情` 日期段中计算，不受 `拜访时间` 影响。
- [x] 跟进方式按段落内容映射：电话=0、拜访/到访=1、其他=2；当 `电话` 出现在 `拜访` 前时，优先判定为电话跟进，避免把“电话预约拜访”误判为实地拜访。
- [x] Preview 新增跟进拆分统计：电话跟进候选、客情拜访候选、其他跟进候选、有明确日期段数、可计算最新跟进时间的行数、无年份日期问题行数。
- [x] Preview 为每个候选跟进段生成 `source_segment_hash` 的统计基础，并返回唯一/重复 segment 数量，供 commit 阶段幂等去重复用。
- [x] 无年份月日不会强行写入最新跟进时间；阶段14后不再继承上下文年份，只保留为无日期跟进记录并提示人工确认。
- [x] 新增单元测试覆盖客情多日期拆分、跟进方式映射、候选最新跟进日期不取拜访时间、segment hash 去重统计。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest '-Dsurefire.failIfNoSpecifiedTests=false' test`。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest '-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx' test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段5遗留的候选跟进段写入 `customer_follow_record` 已由阶段8补齐。
- [x] 阶段5遗留的 `source_segment_hash` 写入 `customer_ledger_import_source` 已由阶段8补齐。
- [x] 阶段5遗留的正式 commit 事务、冲突策略和客户字段落库已由阶段6、阶段7、阶段11补齐。

### 2026-05-21 阶段 6：Commit 审计提交骨架

- [x] 新增 `CustomerLedgerImportCommitRequest`，要求基于 preview token 提交。
- [x] 新增 `CustomerLedgerImportCommitResult`，返回批次ID、状态、问题数、预估跟进/拜访数和明确的 `customerWriteEnabled=false`。
- [x] `CustomerLedgerImportPreview` 新增 `fileHash`，Preview 阶段读取 Excel 字节并计算 SHA-256，供审计批次追踪文件。
- [x] 新增接口 `POST /system/customer/ledger/import/commit`，当前仅支持 `auditOnly=true`。
- [x] `commitPreview` 已加事务，缺少 token、token 失效或试图 `auditOnly=false` 时会明确拒绝。
- [x] commit 审计提交会写入 `customer_ledger_import_batch`，状态为 `audit_only`，并记录文件名、文件 hash、行数、警告/错误数、预估跟进/拜访数、操作人。
- [x] commit 审计提交会把 Preview 中最多 500 条脱敏问题摘要写入 `customer_ledger_import_issue`。
- [x] 同一 preview token 重复提交不会重复创建批次和问题记录，会返回已有批次。
- [x] 新增 mapper 查询 `selectImportBatchByPreviewToken`，用于审计提交幂等保护。
- [x] 新增单元测试覆盖审计批次落库、问题摘要落库、同 token 重复提交不重复写入。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest '-Dsurefire.failIfNoSpecifiedTests=false' test`。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest '-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx' test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段6遗留的 `customer_info` 写库已由阶段7补齐。
- [x] 阶段6遗留的 `customer_follow_record` 写库已由阶段8补齐。
- [x] 阶段6遗留的 `customer_ledger_import_source` 客户/跟进来源追踪已由阶段8补齐。
- [x] 阶段6遗留的前端冲突处理策略入参已由阶段11补齐。

### 2026-05-21 阶段 7：客户主表最小安全写库

- [x] `POST /system/customer/ledger/import/commit` 在 `auditOnly=false` 时已开放客户主表写入，但仍要求有效 preview token 和事务保护。
- [x] Preview 阶段额外缓存解析会话明细，正式 commit 不把客户明细暴露给接口响应。
- [x] 同一 preview token 仍保持幂等保护；已提交过的 token 不重复创建批次、不重复写客户。
- [x] 正式 commit 会先写入 `customer_ledger_import_batch`，再事务化写客户主表，最后回填批次的新增数、更新数、阻断数。
- [x] 正式 commit 会继续把 Preview 的脱敏问题摘要写入 `customer_ledger_import_issue`。
- [x] 客户写入只以 `客情台账` 总表为客户全集；人员分表只用于补齐总表空字段。
- [x] 人员分表补齐逻辑复用 Preview 匹配优先级；只补总表空字段，不静默覆盖冲突字段。
- [x] 对已有客户只补空字段；已有非空字段不覆盖，避免误改人工维护数据。
- [x] 对数据库候选客户匹配采用保守策略：标准化企业名、标准化电话召回候选，服务层按企业名+电话、电话唯一、企业名+联系人、企业名唯一等顺序确认唯一匹配。
- [x] 数据库匹配歧义时跳过该行，并写入 `AMBIGUOUS_DB_CUSTOMER_MATCH` 脱敏问题。
- [x] 企业名称为空的总表行已改为生成 `待补充{序号}` 稳定临时名称，写入 `TEMP_CUSTOMER_NAME_ASSIGNED` 脱敏问题，不再因此阻断正式写入。
- [x] `状态` 只写入 `visit_status`，不写入旧 `customer_status`。
- [x] `客户分类` 标准化为 `A/B/C/D`；`意向` 只保留 `非本案客户/高/一般/无`，两者不混用。
- [x] 多号码 `联系电话` 原文保留，并用标准化号码仅做匹配。
- [x] `visit_date` 从 `到访日期` 和 `拜访时间` 的明确实地日期中取最大值。
- [x] `visit_count` 优先取 Excel 到访次数；为空时按拜访日期数量补齐。
- [x] `last_follow_time` 只从 `客情` 日期段最大值计算，不受 `拜访时间` 影响。
- [x] 面积、需求面积、产值、税收、注册金、宿舍数量、租金已做入库前宽容解析：能明确解析时写入唯一业务字段，阶段18起不再保存 raw/min/max 辅助字段。
- [x] `二楼700` 这类需求面积可拆出楼层和面积；`整栋`、`两幢`、`楼上2层+一楼一间` 等空间诉求保留到 `required_space_note`，不硬转小面积数字。
- [x] 新增 `CustomerInfoMapper.selectLedgerImportCandidates`，用于正式导入的数据库候选匹配。
- [x] `CustomerLedgerImportCommitResult` 新增成功数、新增数、更新数、阻断数，方便前端导入向导展示提交结果。
- [x] 新增单元测试覆盖正式新增客户、已有客户只补空字段、不覆盖已有意向。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest "-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx" test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段7遗留的 `customer_follow_record` 写库已由阶段8补齐。
- [x] 阶段7遗留的 `customer_ledger_import_source` 客户/跟进来源追踪已由阶段8补齐。
- [x] 阶段7遗留的前端冲突处理策略入参已由阶段11补齐；默认仍为保留总表，用户可选择使用人员表、跳过字段或跳过客户。
- [x] 阶段7遗留的前端导入向导和图表统计 SQL 已由阶段9、阶段10补齐。

### 2026-05-21 阶段 8：跟进记录与来源追踪写库

- [x] 正式 commit 在客户主表写入完成后，会继续写入 `customer_follow_record`。
- [x] `客情` 文本按 Preview 阶段同一日期拆分规则写为多条跟进记录，`follow_type` 继续使用电话=0、拜访=1、其他=2。
- [x] `follow_time` 和 `extracted_date` 来自客情段落中的明确日期；无年份月日仍写入正式跟进记录正文，但日期字段留空。
- [x] `拜访时间`/`到访日期` 中的明确实地拜访日期会补写为拜访类跟进记录。
- [x] 如果同一行客情中已存在同一天的拜访段，`拜访时间`/`到访日期` 的同日拜访记录不会重复写入。
- [x] 每条客户来源、跟进来源、拜访来源都会写入 `customer_ledger_import_source`。
- [x] 来源追踪使用 `source_file_hash + source_sheet + source_row + source_segment_hash + source_type` 判重，避免同一文件同一行同一片段重复生成跟进记录。
- [x] 新增 `CustomerLedgerImportMapper.countImportSourceBySegment` 用于正式提交时的来源幂等检查。
- [x] `customer_ledger_import_batch.follow_record_count` 和 `visit_record_count` 在正式 commit 后回填为实际写入数量。
- [x] 客户已存在但字段无需补齐时仍可写入来源追踪和跟进记录；客户成功数会计入 no-change 的已处理客户。
- [x] 现有客户的 `visit_date` 和 `last_follow_time` 改为“只在导入值更新时更新”，不会被更早日期覆盖。
- [x] 新增单元测试覆盖正式提交时新增客户、3 条跟进/拜访记录和 4 条来源追踪记录。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -Dtest=CustomerLedgerImportServiceImplTest "-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx" test`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 阶段9已实现前端导入向导。
- [x] 阶段8遗留的前端冲突处理策略入参已由阶段11补齐。
- [x] 阶段10已改造画像统计/面积图表 SQL。

### 2026-05-21 阶段 9：前端导入向导与写库对接

- [x] `ruoyi-ui/src/api/system/customer.js` 新增客情台账专用 API：
  - `previewCustomerLedgerImport`
  - `commitCustomerLedgerImport`
  - `listCustomerLedgerImportHistory`
  - `listCustomerLedgerImportIssues`
- [x] Preview/Commit 请求设置更长超时时间，避免 1900+ 客户和跟进拆分被默认 10 秒超时误判失败。
- [x] `ruoyi-ui/src/views/system/customer/index.vue` 新增“台账导入”入口，权限沿用 `system:customer:import`。
- [x] 新增客情台账导入对话框：上传 Excel、预览统计、Sheet 概览、字段融合、匹配策略、预览问题列表。
- [x] 前端正式提交使用 `auditOnly=false`，已进入“前端调用后端并写入数据库”的流程；同时保留“仅审计”按钮用于只落审计批次。
- [x] 正式提交前会二次确认，并展示预览中的警告/错误数量；异常行仍由后端安全规则阻断或写入脱敏问题记录。
- [x] 提交成功后刷新客户列表、客户统计和现有可视化图表，避免导入后页面仍显示旧数据。
- [x] 新增批次历史 Tab，对接 `GET /system/customer/ledger/import/history`，展示批次状态、成功/新增/更新/阻断、实际跟进/拜访数量。
- [x] 新增问题记录 Tab，对接 `GET /system/customer/ledger/import/issues`，支持按批次ID查询脱敏问题。
- [x] 修正客户管理页旧有“意向/客户分类”混用：`意向` 下拉改为 `高/一般/无/非本案客户`，`客户分类` 单独使用 `A/B/C/D`，单行 Excel 填表也不再把旧 `意向(意向度ABCD)` 写入 `intention`。
- [x] 生产构建通过：`npm run build:prod`。
- [x] nginx 容器使用 `ruoyi-ui/dist` 挂载目录，构建产物已同步到容器；`docker exec qichuyun-nginx nginx -t` 通过并已 `nginx -s reload`。
- [x] 本地前端入口验证通过：`curl.exe -I http://127.0.0.1/` 返回 200，且 `Last-Modified` 为本阶段构建时间。
- [x] 阶段9遗留的前端冲突处理策略入参已由阶段11补齐；默认保守策略仍为“保留总表”。
- [x] 阶段10已改造画像统计/面积图表 SQL；提交成功后刷新的是新统计口径。

### 2026-05-21 阶段 10：画像统计与可视化口径修正

- [x] 画像统计中的 A/B 重要客户已改为读取 `customer_category`，不再误读 `intention`。
- [x] `importantCount` 兼容 `A/B`、`A类`、`A类客户` 等历史写法，但统计语义仍固定为客户分类。
- [x] 画像汇总新增 `highIntentionCount`、`visitedCount`、`notVisitedCount`、`deliveredCount`、`signedCount`，用于前端按导入口径展示。
- [x] 月度趋势中的 A/B 客户改读 `customer_category`；签约客户改读 `visit_status='签约'`。
- [x] 客户状态分布改为台账状态分布，只按 `到访/非到访/交付/签约/未设置` 聚合。
- [x] 新增 `selectCustomerCategoryDistribution`，后端画像接口返回 `categoryDistribution`。
- [x] 意向分布继续只读 `intention`，并按 `高/一般/无/非本案客户/未设置` 排序。
- [x] 需求面积分布继续使用结构化 `required_area` 分桶；当 `required_area_raw` 或 `required_space_note` 有内容但无法解析面积时，单独归入 `未解析/待确认`。
- [x] 客户管理首页统计接口同步返回 `categoryDistribution`，为后续首页图表扩展预留数据。
- [x] 客户画像页筛选项改为 `台账状态`、`意向`、`客户分类` 三个独立业务字段。
- [x] 客户画像页新增“客户分类分布”图表，并把原“客户等级”改为“意向分布”。
- [x] 客户画像页 KPI 改为展示客户总数、A/B类客户、高意向客户、已到访、已签约、公海客户。
- [x] 客户画像页“客户状态分布/转化漏斗”文案改为“台账状态分布/台账状态明细”，避免把四态台账状态误当销售漏斗。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 前端生产构建通过：`npm run build:prod`。
- [x] 后端容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 健康。
- [x] nginx 已 reload，首页探活通过：`curl.exe -I http://127.0.0.1/` 返回 200。
- [x] 后端探活通过：`curl.exe -i http://127.0.0.1/prod-api/captchaImage` 返回 200。
- [x] MySQL 已做聚合级语法验证，仅查询统计桶和数量，不输出客户明细；当前数据库客户表为空，查询返回 0/空桶。
- [x] 阶段10遗留的前端冲突处理策略入参已由阶段11补齐；画像统计和导入冲突策略均已接入当前容器。

### 2026-05-21 阶段 11：导入冲突处理策略

- [x] 后端 `CustomerLedgerImportCommitRequest` 新增全局冲突策略 `mergeConflictStrategy`，默认 `KEEP_MASTER`。
- [x] 后端 `CustomerLedgerImportCommitRequest` 新增字段级冲突策略 `fieldConflictStrategies`，允许单个字段覆盖全局策略。
- [x] 后端正式 commit 已支持四种策略：
  - `KEEP_MASTER`：保留总表值，仍可补齐空字段。
  - `USE_PERSON`：使用人员分表值，但受保护字段如企业名称仍保留总表。
  - `SKIP_FIELD`：冲突字段不写入。
  - `SKIP_ROW`：冲突客户跳过写库，并记录 `MERGE_CONFLICT_ROW_SKIPPED` 问题。
- [x] 冲突策略已纳入客户主表写库前的总表/人员表融合逻辑；跳过客户会计入阻断/失败数量。
- [x] 前端台账导入 Preview 在存在冲突字段时显示“冲突处理”区域。
- [x] 前端支持选择全局策略，并可对冲突字段逐个设置字段级策略。
- [x] 前端正式提交会把 `mergeConflictStrategy` 和 `fieldConflictStrategies` 一起传给后端。
- [x] 正式提交确认文案会展示当前冲突策略，减少误操作。
- [x] 后端单元测试已覆盖 `USE_PERSON` 全局策略和字段级 `SKIP_FIELD` 策略。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`。
- [x] 前端生产构建通过：`npm run build:prod`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`。
- [x] 运行态验证通过：`qichuyun-admin` healthy，`curl.exe -i http://127.0.0.1/prod-api/captchaImage` 返回 200，`curl.exe -I http://127.0.0.1/` 返回 200。

### 2026-05-21 阶段 12：正式写入短路修复

- [x] 复核数据库发现当前实际只有 `audit_only` 批次，`customer_info`、`customer_follow_record`、`customer_ledger_import_source` 均未写入数据，说明用户反馈属实。
- [x] 根因：`commitPreview` 先按 preview token 查已有批次；如果用户先点“仅审计”，再点“正式写入”，后端直接返回已有审计批次，没有进入 `commitCustomerRows()`。
- [x] 后端已修复：当已有批次状态为 `audit_only` 且本次请求 `auditOnly=false` 时，允许把同一批次升级为 `committed`，并继续写入客户主表、跟进记录和来源追踪。
- [x] 已保留幂等保护：如果批次已是 `committed`，重复提交仍只返回已有批次，不重复写入。
- [x] 前端已修复：正式提交后会检查 `customerWriteEnabled/status`；如果后端没有返回 `committed`，不再提示“正式写入完成”，避免误导。
- [x] 新增单元测试覆盖“先仅审计，再同 token 正式写入”的升级路径。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`，10 个测试通过。
- [x] 前端生产构建通过：`npm run build:prod`。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 容器已更新并验证：`qichuyun-admin` healthy，`captchaImage` 和首页探活均返回 200。
- [ ] 注意：由于本阶段更新容器会清空内存中的 preview 会话，用户需要重新上传 Excel 并重新预览后，再执行正式写入。

### 2026-05-21 阶段 13：超级管理员测试清空客户入口
- [x] 客户列表新增“测试清空客户”危险按钮，仅当前端识别 `userStore.id === 1` 时展示，避免普通管理员误触。
- [x] 后端新增 `DELETE /system/customer/test/clearAll` 专用接口，使用 `@PreAuthorize("@ss.hasRole('admin')")` 做角色入口校验，并在服务层使用 `SecurityUtils.isAdmin()` 再次校验必须为 1 号超级管理员。
- [x] 清空逻辑复用现有客户删除级联流程，覆盖客户主表、跟进记录、AI 分析、通话、待办、通知、入园流程、客户档案/文件夹等客户关联数据。
- [x] 同步清空 `customer_ledger_import_source`、`customer_ledger_import_issue`、`customer_ledger_import_batch`，方便用同一份 Excel 重新导入测试，不受旧来源幂等记录影响。
- [x] 前端清空前增加两步确认：先危险确认，再要求输入“清空客户”；成功后刷新客户列表、统计图表、台账批次历史和问题列表。
- [x] 已验证后端打包通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 已验证前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 警告，非本阶段引入的阻断问题。
- [x] 已更新容器：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 健康。
- [x] 已验证运行态：`nginx -t` 通过，nginx 已 reload，`/prod-api/captchaImage` 与首页均返回 200。
- [ ] 使用说明：该按钮只负责清空测试数据，不会自动执行导入；正式重测时需要先点击该按钮并完成二次确认，再重新上传 Excel 预览和正式写入。

### 2026-05-21 阶段 14：导入实测问题修复
- [x] 空企业名称不再阻断正式写入：Preview/Commit 使用 `待补充{序号}` 作为稳定临时客户名称，并记录 `TEMP_CUSTOMER_NAME_ASSIGNED` 脱敏问题。
- [x] 归属人员按 Excel `归属人员` 字段解析：优先匹配系统用户名，其次唯一真实姓名；匹配成功时写入 `owner_id`、`owner_name`，并把 `create_by` 设置为对应系统账号，使客户列表“招商专员”展示正确。
- [x] 归属人员未匹配或匹配不唯一时不阻断导入：保留表格姓名到 `owner_name/create_by`，并记录 `OWNER_USER_NOT_FOUND` 或 `OWNER_USER_AMBIGUOUS`，便于后续人工补用户。
- [x] 客情中的 `8/11到访` 这类仅月/日日期不再猜年份；仍写入跟进记录，但 `follow_time` 和 `extracted_date` 留空，不参与 `last_follow_time` 计算。
- [x] 无明确日期但有客情正文的内容会作为无日期跟进记录保留，避免客情文本被静默丢弃。
- [x] 已补充单元测试覆盖空企业名称临时名、归属人员映射、仅月/日客情保留三类导入问题。
- [x] 后端测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`，13 个测试通过。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest#previewUploadedLedger_shouldReturnExpectedShapeWhenFilePropertyProvided "-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx" "-Dsurefire.failIfNoSpecifiedTests=false" test`。
- [x] 后端打包通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 本阶段未改前端代码，未重复执行前端构建；沿用阶段 13 已验证的前端产物。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 健康。
- [x] 运行态验证通过：`nginx -t` 成功，`/prod-api/captchaImage` 与首页均返回 200。

### 2026-05-21 阶段 15：归属人员合并边界与跟进记录修正
- [x] 自动匹配客户时加入 `归属人员/owner_id` 边界：同名同电话但归属人员不同的台账行不再自动合并，按独立客户写入。
- [x] 归属人员相同的重复客户仍允许谨慎合并：客户主表只补空字段/更新较新的跟进时间，客情跟进记录继续按来源行分别写入。
- [x] 人员分表合并总表时也加入归属人员边界；人员分表没有 `归属人员` 列时，使用 sheet 名作为人员归属参考，避免跨人员误合并。
- [x] 正式写入跟进记录时，`follow_by/follower_snapshot` 改用台账行 `归属人员` 的系统用户解析结果；未匹配用户时保留表格姓名快照，不再默认写当前导入账号。
- [x] `拜访时间/到访日期` 不再生成 `Excel实地拜访日期：...` 跟进记录；这些字段仅用于客户主表 `visit_date/visit_count` 等拜访字段。
- [x] Preview 中 `estimatedVisitRecords` 改为只统计客情正文拆出的“拜访”跟进记录，避免预估数与正式写入记录数不一致。
- [x] 已补充单元测试覆盖：不同归属人员不合并、相同归属人员合并、跟进人使用台账归属人员、Excel 拜访日期不生成跟进记录。
- [x] 后端专项测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" test`，15 个测试通过。
- [x] 真实 Excel 形态测试通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest#previewUploadedLedger_shouldReturnExpectedShapeWhenFilePropertyProvided "-Dledger.file=C:\Users\manual\Downloads\2026.5.19客情台账.xlsx1.xlsx" "-Dsurefire.failIfNoSpecifiedTests=false" test`。
- [x] 已执行 clean 后端测试确认重新编译通过：`mvn -pl ruoyi-system -am -Dtest=CustomerLedgerImportServiceImplTest "-Dsurefire.failIfNoSpecifiedTests=false" clean test`。
- [x] 后端打包通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 均 healthy。
- [x] 运行态验证通过：`nginx -t` 成功，`/prod-api/captchaImage` 返回 200，首页 `curl.exe -I http://127.0.0.1/` 返回 200。
- [x] 注意事项已记录：旧导入数据中已经存在的跨归属人员误合并和 `Excel实地拜访日期` 跟进记录不会自动拆回；重测前需使用超级管理员测试清空客户入口，再重新上传 Excel 预览并正式写入。

### 2026-05-21 阶段 16：客户列表饼图全量统计与筛选联动修复
- [x] 客户列表首页统计接口 `GET /system/customer/statistics` 已支持接收当前查询条件，统计卡片、区域、面积、行业类型、主营产品图表均按同一筛选口径聚合。
- [x] 行业类型分布和主营产品分布不再使用 `/system/customer/list` 当前分页的 `response.rows` 计算，改为后端全量聚合字段 `industryDistribution` 与 `mainProductDistribution`。
- [x] 后端统计接口新增 `mainProductDistribution` 和 `salesAgentOptions`；招商专员筛选项不再从当前页 10 条数据推导，而是在权限范围内全量生成。
- [x] 客户列表 `主营产品` 查询条件已接入后端列表 SQL 和统计 SQL，避免列表筛选有效但图表/统计不联动。
- [x] 区域、面积、行业类型、主营产品饼图统一做前端展示压缩：同名项先 trim 后合并，展示 Top 10，剩余归入 `其他`，减少图例过载。
- [x] 饼图保留老板要求的饼图形态，同时改为环形图并在中心显示当前筛选后的合计数，便于确认不是当前页 10 条统计。
- [x] 搜索/重置/新增/编辑/删除/测试清空/台账正式写入后均刷新统计图表，分页切换仅刷新列表，不改变图表的全量筛选口径。
- [x] 后端构建通过：`mvn -pl ruoyi-admin -am -DskipTests package`。
- [x] 前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 告警，非本阶段引入的阻断问题。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 均 healthy。
- [x] 运行态验证通过：`nginx -t` 成功，`/prod-api/captchaImage` 返回 200，首页 `curl.exe -I http://127.0.0.1/` 返回 200，首页 `Last-Modified` 为本阶段构建时间。
- [x] 统计接口运行验证通过：当前全量聚合返回 `totalCount=1928`、区域桶 `47`、面积桶 `7`、行业桶 `114`、主营产品桶 `656`、招商专员选项 `12`。
- [x] 筛选联动验证通过：`mainProducts=汽车` 时统计接口返回 `totalCount=148`、行业桶 `16`、主营产品桶 `66`，招商专员选项仍保持权限范围内全量 `12`。
- [ ] 后续优化建议：当前行业类型/主营产品仍按 Excel 导入后的原始文本分组，只做空白 trim 与完全同名合并；`汽车零部件/汽车零配件`、`36汽车制造业/汽车制造业` 这类语义归一化需要单独做字典或清洗规则，避免误合并。

### 2026-05-22 阶段 17：新增客户卡片补齐 Excel 字段
- [x] 新增/编辑客户弹窗已按业务分组重构为基础信息、企业资料、经营与场地、需求与到访、客情与备注，避免 Excel 全字段堆在单列里难以核对。
- [x] 弹窗已补齐 Excel 字段：状态（台账状态）、到访次数、企业名称、联系人、性别、联系电话、意向、区域、企业地址、行业代码/类别、主营产品、上年产值/万、上年税收/万、场地性质、租金/元、面积㎡、企业痛点、成交抗性、需求面积/㎡、需求户型、宿舍数量、车位、到访日期、到访渠道、客情、客户分类、归属人员、拜访时间、注册金/万、备注。
- [x] `拜访时间` 新增数据库字段 `visit_time_raw` 的阶段性方案已在阶段 18 调整：不再展示或写入原文，结构化最新拜访日期仍写入 `visit_date`，到访次数仍写入 `visit_count`。
- [x] 金额/面积/宿舍等易带单位字段的阶段性方案已在阶段 18 调整：支持 `500-600`、`20亩土地`、`40万`、`20亿`、`44间`、`2000左右`、`二楼700` 等形态，但只保存解析后的业务值。
- [x] 后端单条 Excel 预览已识别 `归属人员`、`拜访时间`、`到访渠道` 等字段；台账批量导入不生成额外无正文跟进记录。
- [x] 客户详情弹窗同步展示台账状态、到访次数、注册金、成交抗性、需求楼层/备注、宿舍数量等补齐字段；不再展示原文/解析双字段。
- [x] 数据库容器已执行 `customer_info.visit_time_raw` 字段变更，并核验列存在。
- [x] 前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 告警，非本阶段引入的阻断问题。
- [x] 后端 clean 打包通过：`mvn -pl ruoyi-admin -am -DskipTests clean package`。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 均 healthy。
- [x] 运行态验证通过：`nginx -s reload` 成功，`/prod-api/captchaImage` 返回 200，首页 `curl.exe -I http://127.0.0.1/` 返回 200，首页 `Last-Modified` 为本阶段前端构建时间。
- [ ] 测试建议：下一次手工导入测试时，重点核对一条含多次拜访时间、一条含范围面积、一条含亩数需求面积、一条含单位金额的客户，确认解析后的单字段值符合预期。

### 2026-05-22 阶段 18：表单单字段展示与解析值保存
- [x] 新增/编辑客户弹窗取消“原文/解析后”双字段展示，员工只看到上年产值、税收、租金、面积、需求面积、宿舍数量等一个业务字段。
- [x] 单字段仍使用文本输入承接不规范 Excel 内容，失焦/提交时解析为统一数值：万元、元、平方米、整数等业务口径。
- [x] 客户详情只展示解析后的业务值，不再展示原文字段、区间辅助值或拜访时间原文。
- [x] 后端新增/编辑和台账批量导入均清理 `*_raw`、`*_min`、`*_max`、`visit_time_raw` 等辅助字段，避免新数据继续保留两份。
- [x] 后端列表/详情返回前会清空辅助字段；历史数据可用 `sql/customer_clear_raw_fields_20260522.sql` 一次性清理。
- [x] 台账导入的租金解析补强：`30万/年`、`2000左右`、金额区间等会尽量折算进 `rent`；疑似面积错填或分楼层单价只进问题提示，不硬写错金额。
- [x] 前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 告警，非本阶段引入的阻断问题。
- [x] 后端 clean 打包通过：`mvn -pl ruoyi-admin -am -DskipTests clean package`。
- [x] 已执行历史辅助字段清理：客户总数保持 1928，`*_raw/min/max/visit_time_raw` 等辅助字段非空记录从 505 清为 0。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 均 healthy。
- [x] 运行态验证通过：`nginx -t` 成功，nginx 已 reload，`/prod-api/captchaImage` 与首页均返回 200。

### 2026-05-22 阶段 19：新增/编辑弹窗按台账顺序重排
- [x] 新增/编辑客户弹窗从五个业务分组调整为两大分组：`客情台账字段` 与 `其他字段`。
- [x] `客情台账字段` 按 Excel 主表 `客情台账` 表头顺序排列 28 个字段：状态、到访次数、企业名称、联系人、性别、联系电话、意向、区域、企业地址、行业代码/类别、主营产品、上年产值/万、上年税收/万、场地性质、租金/元、面积㎡、企业痛点、成交抗性、需求面积/㎡、需求户型、宿舍数量、车位、到访日期、到访渠道、客情、客户分类、归属人员、拜访时间。
- [x] `其他字段` 仅放当前系统弹窗中存在但 Excel 主台账没有的字段：客户状态、出生日期、星座、土地类别、供地/产业园、注册金/万、需求楼层、跟单员、备注、厂房图片。
- [x] `拜访时间` 在表单中可承接 `25.08.18 26.1.30 26.3.13` 等多日期文本，提交前解析同步到 `visit_date`/`visit_count`，但仍不保存 `visit_time_raw` 原文。
- [x] 前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 告警，非本阶段引入的阻断问题。
- [x] 前端静态目录通过 nginx 挂载生效；已执行 `nginx -t` 与 `nginx -s reload`。
- [x] 运行态验证通过：`qichuyun-admin`、`qichuyun-nginx` 均 healthy，`/prod-api/captchaImage` 与首页均返回 200，首页 `Last-Modified` 为本阶段构建时间。

### 2026-05-22 阶段 20：详情卡片、客户数据与字段闭环核实
- [x] 客户详情弹窗同步调整为 `客情台账字段` 与 `其他字段` 两大块；台账字段按 Excel 主表 28 个表头顺序展示。
- [x] 客户详情长文本展示已优化：联系电话、企业地址、主营产品、企业痛点、成交抗性、客情、需求备注、备注保留换行并自动换行；客情区域限制高度并允许滚动，避免长文本撑爆详情卡片。
- [x] 客户列表数据表同步调整为两级表头：`客情台账字段` 与 `其他字段`；列表字段顺序与新增/编辑弹窗保持一致，便于横向核对。
- [x] `其他字段` 新增显式 `需求备注` 入口，对应数据库 `required_space_note`，用于承接 `整栋`、`二楼700` 等空间诉求解析后的可编辑备注。
- [x] 修复 `remark` 字段闭环：数据库已有 `remark` 列，现已补齐 Mapper 查询、插入、更新，详情/列表/编辑回显不再丢失备注。
- [x] 客户导出/旧导入 DTO 同步改为同一套字段口径：先 28 个客情台账字段，再输出客户状态、出生日期、星座、土地类别、供地/产业园、注册金/万、需求楼层、需求备注、跟单员、备注、厂房图片。
- [x] 核实结果：前端新增/编辑、详情、客户列表、导出 DTO、Mapper、数据库主表均覆盖本轮定义的 28 个台账字段和 11 个其他字段；`*_raw/min/max`、`visit_time_raw`、租金辅助字段和客户池/审计字段仍按内部字段处理，不在员工卡片中展示。
- [x] 已直接核验运行中 MySQL `customer_info` 表字段：本轮员工可见/可编辑的 28 个台账字段与 11 个其他字段对应数据库列均存在；自动比对未返回缺失列。
- [x] 前端生产构建通过：`npm run build:prod`。仍存在项目既有 chunk 体积/循环 chunk 告警，非本阶段引入的阻断问题。
- [x] 后端 clean 打包通过：`mvn -pl ruoyi-admin -am -DskipTests clean package`。
- [x] 容器已更新：`docker compose up -d --build ruoyi-admin nginx`，`qichuyun-admin` 与 `qichuyun-nginx` 均 healthy。
- [x] 运行态验证通过：`nginx -t` 成功，nginx 已 reload，`/prod-api/captchaImage` 与首页均返回 200，首页 `Last-Modified` 为本阶段前端构建时间。
