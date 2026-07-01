SET NAMES utf8mb4;

-- Deduplicate trusted devices for the same user and the same stable fingerprint.
-- Safe scope:
-- 1. Only rows with a non-empty device_fingerprint_hash are handled.
-- 2. Only active/pending/review rows under the same user/platform/fingerprint are grouped.
-- 3. One keeper is promoted to active primary; other duplicate rows become replaced.
-- 4. blocked rows and cross-user fingerprint conflicts are not changed.

DROP TEMPORARY TABLE IF EXISTS tmp_trusted_device_groups;
DROP TEMPORARY TABLE IF EXISTS tmp_trusted_device_keep;

CREATE TEMPORARY TABLE tmp_trusted_device_groups AS
SELECT user_id, platform, device_fingerprint_hash
FROM user_trusted_device
WHERE device_fingerprint_hash IS NOT NULL
  AND device_fingerprint_hash <> ''
  AND status IN ('active', 'pending', 'review')
GROUP BY user_id, platform, device_fingerprint_hash
HAVING COUNT(1) > 1;

CREATE TEMPORARY TABLE tmp_trusted_device_keep AS
SELECT g.user_id,
       g.platform,
       g.device_fingerprint_hash,
       (
         SELECT d.device_id
         FROM user_trusted_device d
         WHERE d.user_id = g.user_id
           AND d.platform <=> g.platform
           AND d.device_fingerprint_hash = g.device_fingerprint_hash
           AND d.status IN ('active', 'pending', 'review')
         ORDER BY
           CASE WHEN d.status = 'active' AND d.is_primary = 1 THEN 0
                WHEN d.status = 'active' THEN 1
                ELSE 2
           END,
           d.last_seen_time DESC,
           d.id DESC
         LIMIT 1
       ) AS keep_device_id
FROM tmp_trusted_device_groups g;

UPDATE user_trusted_device d
JOIN tmp_trusted_device_keep k
  ON d.user_id = k.user_id
 AND d.platform <=> k.platform
 AND d.device_fingerprint_hash = k.device_fingerprint_hash
SET d.status = 'replaced',
    d.is_primary = 0,
    d.risk_score = 20,
    d.risk_reason = CONCAT('Duplicate same-fingerprint device replaced by ', k.keep_device_id),
    d.update_time = SYSDATE()
WHERE d.device_id <> k.keep_device_id
  AND d.status IN ('active', 'pending', 'review');

UPDATE user_trusted_device d
JOIN tmp_trusted_device_keep k
  ON d.device_id = k.keep_device_id
SET d.status = 'active',
    d.is_primary = 1,
    d.risk_score = 0,
    d.risk_reason = NULL,
    d.activated_time = COALESCE(d.activated_time, SYSDATE()),
    d.update_time = SYSDATE();

DROP TEMPORARY TABLE IF EXISTS tmp_trusted_device_groups;
DROP TEMPORARY TABLE IF EXISTS tmp_trusted_device_keep;
