-- 跟进记录：招商专员历史快照
-- 跟进方式业务约定：0=电话 1=拜访 2=其他（应用层已校验；历史数据如需统一请抽样后再写 UPDATE）

ALTER TABLE customer_follow_record
  ADD COLUMN follower_snapshot varchar(200) DEFAULT NULL COMMENT '登记时招商专员展示名（历史快照）' AFTER follow_by;

-- 可选：用当前客户表 follower 字段原文回填（兜底；新写入记录由服务端解析为真实姓名）
UPDATE customer_follow_record cfr
INNER JOIN customer_info ci ON ci.id = cfr.customer_id
SET cfr.follower_snapshot = LEFT(NULLIF(TRIM(ci.follower), ''), 200)
WHERE cfr.follower_snapshot IS NULL AND ci.follower IS NOT NULL AND TRIM(ci.follower) <> '';

-- ---------------------------------------------------------------------------
-- 可选：旧 Web 曾用 2=拜访、3=其他；新规范为 1=拜访、2=其他。
-- 仅当你确认库中 2/3 全是该含义且无「Java 旧版 2=微信」数据时再执行（务必先备份）：
-- UPDATE customer_follow_record SET follow_type = 1 WHERE follow_type = 2;
-- UPDATE customer_follow_record SET follow_type = 2 WHERE follow_type = 3;
