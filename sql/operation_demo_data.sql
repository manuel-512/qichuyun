-- =====================================================
-- 企宣部运营管理 - 真实感演示数据
-- 替代原来只有1条mock数据的情况，填充多样化的业务数据
-- 执行时机：开发/演示环境初始化
-- =====================================================

-- 1. 渠道账号（3个平台各1-2个账号）
INSERT INTO operation_channel_account (account_name, channel_type, platform_account_id, auth_status, access_token, refresh_token, token_expire_time, last_sync_time, create_by, create_time, update_by, update_time) VALUES
('企宣部公众号-主号', 'wechat_mp', 'gh_abc123456789', '1', 'demo_token_mp_001', 'demo_refresh_mp_001', DATE_ADD(NOW(), INTERVAL 7 DAY), NOW(), 'admin', NOW(), 'admin', NOW()),
('企宣部视频号', 'wechat_video', 'finder_xyz987654', '1', 'demo_token_video_001', 'demo_refresh_video_001', DATE_ADD(NOW(), INTERVAL 7 DAY), NOW(), 'admin', NOW(), 'admin', NOW()),
('企宣部抖音号', 'douyin', 'dy_company_official', '1', 'demo_token_dy_001', 'demo_refresh_dy_001', DATE_ADD(NOW(), INTERVAL 30 DAY), NOW(), 'admin', NOW(), 'admin', NOW()),
('企宣部公众号-产品号', 'wechat_mp', 'gh_def987654321', '1', 'demo_token_mp_002', 'demo_refresh_mp_002', DATE_ADD(NOW(), INTERVAL 7 DAY), NULL, 'admin', NOW(), 'admin', NOW()),
('企宣部抖音号-技术号', 'douyin', 'dy_tech_channel', '0', NULL, NULL, NULL, NULL, 'admin', NOW(), 'admin', NOW());

-- 获取刚插入的账号ID（假设从某个起始ID开始）
SET @mp1 = (SELECT id FROM operation_channel_account WHERE platform_account_id = 'gh_abc123456789' LIMIT 1);
SET @video1 = (SELECT id FROM operation_channel_account WHERE platform_account_id = 'finder_xyz987654' LIMIT 1);
SET @dy1 = (SELECT id FROM operation_channel_account WHERE platform_account_id = 'dy_company_official' LIMIT 1);
SET @mp2 = (SELECT id FROM operation_channel_account WHERE platform_account_id = 'gh_def987654321' LIMIT 1);

-- 2. 内容数据（每个账号5-8条内容）
INSERT INTO operation_content_post (channel_account_id, platform_post_id, content_type, title, publish_time, impression_cnt, view_cnt, like_cnt, favorite_cnt, share_cnt, comment_cnt, dm_cnt, pull_batch_no, raw_json, create_by, create_time, update_by, update_time) VALUES
-- 公众号主号
(@mp1, 'mp_post_001', 'article', '【技术干货】汽车焊接自动化产线如何实现99.8%良品率？', DATE_SUB(NOW(), INTERVAL 2 DAY), 28500, 12300, 856, 234, 567, 89, 12, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_002', 'article', '走进智能工厂：一条产线如何年产100万台零部件', DATE_SUB(NOW(), INTERVAL 5 DAY), 35200, 15600, 1230, 456, 890, 156, 8, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_003', 'article', '新能源汽车电池装配线全面升级，效率提升40%', DATE_SUB(NOW(), INTERVAL 8 DAY), 42100, 18900, 1567, 678, 1234, 213, 15, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_004', 'article', '客户案例 | 某上市车企如何用智能物流降本增效', DATE_SUB(NOW(), INTERVAL 12 DAY), 19800, 8700, 543, 167, 321, 67, 5, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_005', 'article', '2026年制造业数字化转型白皮书（免费下载）', DATE_SUB(NOW(), INTERVAL 15 DAY), 56700, 24300, 2345, 1890, 3456, 345, 28, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- 视频号
(@video1, 'video_post_001', 'video', '实拍：一台车从零到整装只需72小时', DATE_SUB(NOW(), INTERVAL 1 DAY), 89000, 45200, 5670, 890, 2345, 456, 6, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_002', 'video', '智能仓储AGV机器人群舞', DATE_SUB(NOW(), INTERVAL 4 DAY), 125000, 67800, 8900, 1234, 4567, 678, 9, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_003', 'video', '当传统工厂遇上AI质检', DATE_SUB(NOW(), INTERVAL 7 DAY), 67000, 32100, 3456, 567, 1890, 234, 3, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- 抖音号
(@dy1, 'dy_post_001', 'short_video', '一分钟看完一台车是怎么造出来的 #智能制造', DATE_SUB(NOW(), INTERVAL 1 DAY), 234000, 156000, 23400, 3456, 8900, 1234, 0, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_002', 'short_video', '这台机器人焊接速度也太快了吧！#自动化', DATE_SUB(NOW(), INTERVAL 3 DAY), 178000, 98000, 18900, 2345, 6780, 890, 0, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_003', 'short_video', '老板说要建智能仓库，我花3个月搞出来了 #AGV', DATE_SUB(NOW(), INTERVAL 6 DAY), 456000, 287000, 45600, 6789, 12345, 2345, 0, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_004', 'short_video', '新能源电池产线长什么样？带你实拍', DATE_SUB(NOW(), INTERVAL 10 DAY), 312000, 189000, 31200, 4567, 9876, 1567, 0, 'BCONTENT_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW());

-- 3. 互动数据（多样化评论，涵盖高中低意向和垃圾评论）
INSERT INTO operation_interaction_raw (channel_account_id, platform_post_id, platform_interaction_id, interaction_type, user_open_id, user_name, interaction_content, interaction_time, is_valid, ai_status, pull_batch_no, raw_json, create_by, create_time, update_by, update_time) VALUES
-- === 高意向评论 (A级) ===
(@mp1, 'mp_post_003', 'int_high_001', 'comment', 'user_h001', '华东制造采购张经理', '你好，我们是上海博瑞汽车零部件有限公司，想咨询贵公司的自动化焊接生产线，目前有3条产线需要升级，预算大概在500万左右，方便的话请联系我 13912345678', DATE_SUB(NOW(), INTERVAL 2 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_001', 'int_high_002', 'comment', 'user_h002', '深圳精密李工', '我们集团正在做2026年设备采购招标，贵公司的数控机床很感兴趣，能否发一份详细的技术参数和报价？我的微信: zhangwei_buyer', DATE_SUB(NOW(), INTERVAL 5 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_001', 'int_high_003', 'comment', 'user_h003', '苏州园区王总', '你好，深圳鑫达精密制造的采购经理，急需20台CNC加工中心，希望下周能到贵公司考察，联系电话 0755-88661234', DATE_SUB(NOW(), INTERVAL 8 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_005', 'int_high_004', 'comment', 'user_h004', '设备选型刘工', '我是苏州工业园区某新能源汽车公司的工程总监，对你们的电池包装配线非常感兴趣，预算充足，想尽快落地合作，微信号：liming_engineer', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_003', 'int_high_005', 'comment', 'user_h005', '汽车配件赵采购', '江苏恒力重工集团计划新建智能仓储物流系统，看到贵公司的AGV解决方案很专业，希望能面谈。联系人：赵总 13966778899', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_002', 'int_high_006', 'comment', 'user_h006', '重庆机械陈总', '我们是杭州华泰汽车配件，年采购额2000万+，想长期合作，贵公司有代理政策吗？电话15812349876随时可联系', DATE_SUB(NOW(), INTERVAL 2 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_002', 'int_high_007', 'comment', 'user_h007', '浙江注塑周经理', '重庆长安系供应商，想咨询贵公司冲压模具的产能和交期，有具体项目需要对接，我微信 cq_stamping_2026', DATE_SUB(NOW(), INTERVAL 3 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- === 中意向评论 (B级) ===
(@mp1, 'mp_post_001', 'int_mid_001', 'comment', 'user_m001', '山东设备孙工', '这个自动化产线看着不错，产能怎么样？一条线投入大概多少？', DATE_SUB(NOW(), INTERVAL 3 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_002', 'int_mid_002', 'comment', 'user_m002', '上海自动化马经理', '请问你们的设备支持定制化改造吗？我们有一些特殊工艺需求', DATE_SUB(NOW(), INTERVAL 6 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_001', 'int_mid_003', 'comment', 'user_m003', '产线升级张工', '看了好几家供应商了，你们的性价比怎么样？有没有案例参考？', DATE_SUB(NOW(), INTERVAL 10 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_003', 'int_mid_004', 'comment', 'user_m004', '智能制造小白', '这个焊接工艺精度能到多少？我们之前用的XX品牌经常出问题', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_001', 'int_mid_005', 'comment', 'user_m005', '工厂改造研究', '能发一份产品目录和价格表吗？我们下半年有采购计划', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_004', 'int_mid_006', 'comment', 'user_m006', '制造业观察', '你们在华东有售后服务网点吗？设备维护响应速度怎么样？', DATE_SUB(NOW(), INTERVAL 2 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_005', 'int_mid_007', 'comment', 'user_m007', '机械工程小林', '很想了解一下新能源电池产线的解决方案，你们做过哪些项目？', DATE_SUB(NOW(), INTERVAL 2 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_003', 'int_mid_008', 'comment', 'user_m008', '华东制造采购张经理', '请问贵公司支持融资租赁或分期付款吗？', DATE_SUB(NOW(), INTERVAL 3 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_003', 'int_mid_009', 'comment', 'user_m009', '工业4.0爱好者', '这个方案看起来不错，但我们预算可能不太够，有没有入门级配置？', DATE_SUB(NOW(), INTERVAL 4 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_004', 'int_mid_010', 'comment', 'user_m010', '设备选型刘工', '我们工厂正在规划智能化改造，这方面你们能提供整体方案吗？', DATE_SUB(NOW(), INTERVAL 5 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- === 低意向评论 (C级) ===
(@dy1, 'dy_post_001', 'int_low_001', 'comment', 'user_l001', '快乐小鱼儿', '学习了，涨知识了', DATE_SUB(NOW(), INTERVAL 1 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_001', 'int_low_002', 'comment', 'user_l002', '烟花三月', '请问这个技术是你们自主研发的吗？', DATE_SUB(NOW(), INTERVAL 4 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_002', 'int_low_003', 'comment', 'user_l003', '阳光灿烂的日子', '看着好高大上', DATE_SUB(NOW(), INTERVAL 7 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_001', 'int_low_004', 'comment', 'user_l004', '不知道叫啥', '这个视频拍得真好，工厂好整洁', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_002', 'int_low_005', 'comment', 'user_l005', '路过看看', '以前在这家公司实习过，确实不错', DATE_SUB(NOW(), INTERVAL 2 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_003', 'int_low_006', 'comment', 'user_l006', '制造业观察', '什么时候开放参观啊？想去工厂看看', DATE_SUB(NOW(), INTERVAL 3 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_002', 'int_low_007', 'comment', 'user_l007', '机械工程小林', '同行路过，关注一下', DATE_SUB(NOW(), INTERVAL 4 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_003', 'int_low_008', 'comment', 'user_l008', '工业4.0爱好者', '这个行业发展前景挺好的', DATE_SUB(NOW(), INTERVAL 5 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- === 垃圾/无效评论 ===
(@dy1, 'dy_post_001', 'int_spam_001', 'comment', 'user_s001', '赚钱小达人', '兼职赚钱加我微信 scam12345', DATE_SUB(NOW(), INTERVAL 2 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_001', 'int_spam_002', 'comment', 'user_s002', '专业办证', '办理各类证件贷款 联系QQ 888888', DATE_SUB(NOW(), INTERVAL 5 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_002', 'int_spam_003', 'comment', 'user_s003', '福利放送', '关注我送iPhone 私聊领取', DATE_SUB(NOW(), INTERVAL 8 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@mp1, 'mp_post_001', 'int_spam_004', 'comment', 'user_s004', '日入过千', '刷单日入500 不需要任何投入', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, 'dy_post_003', 'int_spam_005', 'comment', 'user_s005', '小小小小', '666', DATE_SUB(NOW(), INTERVAL 12 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@video1, 'video_post_002', 'int_spam_006', 'comment', 'user_s006', '匿名', '.', DATE_SUB(NOW(), INTERVAL 1 DAY), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
-- === 私信类互动 ===
(@mp1, NULL, 'int_dm_001', 'dm', 'user_dm001', '设备选型李主任', '你好，我是广州某汽车零部件集团的采购总监，我们有5000万的自动化改造项目，想了解贵公司的整体解决方案。请回复安排对接，手机 13688889999', DATE_SUB(NOW(), INTERVAL 30 MINUTE), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW()),
(@dy1, NULL, 'int_dm_002', 'dm', 'user_dm002', '新能源电池王经理', '看了你们的电池产线视频很震撼，我们是宁德时代的二级供应商，有合作意向，微信 battery_wang', DATE_SUB(NOW(), INTERVAL 2 HOUR), '1', '0', 'BINTERACTION_DEMO', '{"demo":true}', 'system', NOW(), 'system', NOW());
