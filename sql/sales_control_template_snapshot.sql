ALTER TABLE sales_control_import_batch
  ADD COLUMN template_snapshot LONGBLOB NULL COMMENT '用户导入的原始销控Excel快照' AFTER status,
  ADD COLUMN template_content_type VARCHAR(100) NULL COMMENT '原始销控Excel MIME类型' AFTER template_snapshot;
