-- 添加summary字段到audio_analysis_record表
ALTER TABLE audio_analysis_record ADD COLUMN summary TEXT COMMENT '通话摘要' AFTER transcript_text;
