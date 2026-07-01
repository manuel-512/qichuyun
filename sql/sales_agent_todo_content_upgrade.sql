-- 销售跟进 Agent 待办正文长度升级
-- 说明：完整草稿保存在 Agent 采纳日志，待办正文只展示摘要；这里把字段升为 TEXT 作为兜底。
ALTER TABLE todo_task
  MODIFY COLUMN content TEXT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '待办内容描述';
