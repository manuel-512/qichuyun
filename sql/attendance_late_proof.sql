SET @add_late_reason_sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE attendance_record ADD COLUMN late_reason varchar(500) DEFAULT NULL COMMENT ''迟到原因'' AFTER field_reason',
    'SELECT 1'
  )
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'attendance_record'
    AND column_name = 'late_reason'
);
PREPARE add_late_reason_stmt FROM @add_late_reason_sql;
EXECUTE add_late_reason_stmt;
DEALLOCATE PREPARE add_late_reason_stmt;

SET @add_late_scene_photo_sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE attendance_record ADD COLUMN late_scene_photo varchar(500) DEFAULT NULL COMMENT ''迟到现场照片URL'' AFTER late_reason',
    'SELECT 1'
  )
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'attendance_record'
    AND column_name = 'late_scene_photo'
);
PREPARE add_late_scene_photo_stmt FROM @add_late_scene_photo_sql;
EXECUTE add_late_scene_photo_stmt;
DEALLOCATE PREPARE add_late_scene_photo_stmt;

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by)
SELECT '迟到打卡凭证必填', 'late_clock_proof_required', '0', 'switch', '是否要求迟到打卡填写迟到原因并上传现场照片（0关闭/1开启）', 1, 'admin'
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'late_clock_proof_required'
);
