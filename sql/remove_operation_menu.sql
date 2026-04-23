-- Operation menu cleanup (review before running)
-- Targets: sys_menu, sys_role_menu, sys_job (optional)

-- Menu IDs under "运营管理" (menu_id=2200) captured from current DB
-- 2200,2201,2202,2203,2204,2205,2206,2207,2208,
-- 2211,2212,2221,2222,2223,2224,2225,2231,2232,
-- 2241,2242,2251,2252,2261,2262,2271,2272,2281,2282

SELECT menu_id, menu_name, parent_id, perms, menu_type
FROM sys_menu
WHERE menu_id IN (
  2200,2201,2202,2203,2204,2205,2206,2207,2208,
  2211,2212,2221,2222,2223,2224,2225,2231,2232,
  2241,2242,2251,2252,2261,2262,2271,2272,2281,2282
);

DELETE FROM sys_role_menu
WHERE menu_id IN (
  2200,2201,2202,2203,2204,2205,2206,2207,2208,
  2211,2212,2221,2222,2223,2224,2225,2231,2232,
  2241,2242,2251,2252,2261,2262,2271,2272,2281,2282
);

DELETE FROM sys_menu
WHERE menu_id IN (
  2200,2201,2202,2203,2204,2205,2206,2207,2208,
  2211,2212,2221,2222,2223,2224,2225,2231,2232,
  2241,2242,2251,2252,2261,2262,2271,2272,2281,2282
);

-- Optional: remove operation sync jobs (if you are deleting backend logic)
SELECT job_id, job_name, invoke_target
FROM sys_job
WHERE job_id IN (2301,2302,2303);

DELETE FROM sys_job
WHERE job_id IN (2301,2302,2303);
