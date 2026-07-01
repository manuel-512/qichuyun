-- Remove the retired publicity/operation module.
-- Review and back up the database before running in production.

START TRANSACTION;

DELETE rm
FROM sys_role_menu rm
JOIN sys_menu m ON rm.menu_id = m.menu_id
WHERE m.menu_id IN (3000, 3001, 3002, 3003, 3101, 3102, 3103, 3104, 3111, 3112, 3113, 3114, 3115)
   OR m.menu_id BETWEEN 2200 AND 2282
   OR m.path IN ('publicity', 'operation')
   OR m.component LIKE 'publicity/%'
   OR m.component LIKE 'operation/%'
   OR m.perms LIKE 'publicity:%'
   OR m.perms LIKE 'operation:%';

DELETE FROM sys_menu
WHERE menu_id IN (3000, 3001, 3002, 3003, 3101, 3102, 3103, 3104, 3111, 3112, 3113, 3114, 3115)
   OR menu_id BETWEEN 2200 AND 2282
   OR path IN ('publicity', 'operation')
   OR component LIKE 'publicity/%'
   OR component LIKE 'operation/%'
   OR perms LIKE 'publicity:%'
   OR perms LIKE 'operation:%';

DELETE FROM sys_job
WHERE job_id IN (2301, 2302, 2303)
   OR invoke_target LIKE '%operation%'
   OR invoke_target LIKE '%publicity%'
   OR invoke_target LIKE '%douyin%';

COMMIT;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS publicity_intelligent_lead_follow;
DROP TABLE IF EXISTS publicity_intelligent_lead;
DROP TABLE IF EXISTS publicity_conversion_funnel;
DROP TABLE IF EXISTS publicity_comment_analysis;
DROP TABLE IF EXISTS publicity_douyin_comment;
DROP TABLE IF EXISTS publicity_douyin_video;
DROP TABLE IF EXISTS publicity_douyin_account_snapshot;
DROP TABLE IF EXISTS publicity_douyin_account;
DROP TABLE IF EXISTS publicity_douyin_topic_video;
DROP TABLE IF EXISTS publicity_douyin_hot_topic;

DROP TABLE IF EXISTS operation_lead_transfer_audit;
DROP TABLE IF EXISTS operation_company_profile;
DROP TABLE IF EXISTS operation_ai_feedback_sample;
DROP TABLE IF EXISTS operation_ai_rule_weight;
DROP TABLE IF EXISTS operation_data_quality_report;
DROP TABLE IF EXISTS operation_sync_log;
DROP TABLE IF EXISTS operation_interaction_raw;
DROP TABLE IF EXISTS operation_content_post;
DROP TABLE IF EXISTS operation_channel_account;

SET FOREIGN_KEY_CHECKS = 1;
