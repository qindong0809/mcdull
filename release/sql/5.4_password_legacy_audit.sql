-- ============================================================
-- 5.4 口令迁移巡检（只读脚本，可重复执行）
--
-- 背景：P0-4 将 mcdull.security.password.legacy-enabled 默认关闭后，
--       仍以 SHA1(40 位十六进制) 存储的账号将无法登录。
--
-- 用法：
--   1) 对 system 的 master 库执行本脚本，确认 sys_user / administrator_user 的存量数量；
--   2) 对每个租户库（tenant_{id}）以及 focus 库执行，确认 app_user 的存量数量；
--   3) 迁移窗口内可临时 MCDULL_PASSWORD_LEGACY_ENABLED=true，用户登录成功后
--      会由 ValidateLoginNamePassword -> UserServiceImpl#upgradePassword 自动改写为 BCrypt；
--   4) 全部为 0 后，确认 legacy-enabled 保持 false，并移除临时开关。
--
-- 判定规则：login_pwd 为 40 位十六进制 = 存量 SHA1；以 $2a$/$2b$ 开头 = BCrypt。
-- 注意：本脚本不修改任何数据。
-- ============================================================

-- ① master 库：管理端与业务端账号
SELECT 'administrator_user' AS table_name, COUNT(*) AS legacy_count
FROM administrator_user
WHERE del_flag = 0
  AND login_pwd REGEXP '^[0-9a-fA-F]{40}$'
UNION ALL
SELECT 'sys_user' AS table_name, COUNT(*) AS legacy_count
FROM sys_user
WHERE del_flag = 0
  AND login_pwd REGEXP '^[0-9a-fA-F]{40}$';

-- ② 明细（按需取消注释；确认具体是哪些账号）
-- SELECT id, login_name, actual_name, created_time
-- FROM administrator_user
-- WHERE del_flag = 0 AND login_pwd REGEXP '^[0-9a-fA-F]{40}$';
--
-- SELECT id, login_name, actual_name, created_time
-- FROM sys_user
-- WHERE del_flag = 0 AND login_pwd REGEXP '^[0-9a-fA-F]{40}$';

-- ③ 租户库 / focus 库：App 端账号（在对应库中执行）
-- SELECT 'app_user' AS table_name, COUNT(*) AS legacy_count
-- FROM app_user
-- WHERE del_flag = 0 AND login_pwd REGEXP '^[0-9a-fA-F]{40}$';

-- ④ 迁移完成后的一致性检查：确认不存在混用（应输出 0 行）
-- SELECT id, login_name, LEFT(login_pwd, 7) AS pwd_prefix
-- FROM sys_user
-- WHERE del_flag = 0
--   AND login_pwd NOT REGEXP '^\\$2[aby]\\$[0-9]{2}\\$.{53}$';
