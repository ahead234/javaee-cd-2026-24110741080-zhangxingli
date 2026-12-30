USE script_booking;

-- ============================================================================
-- 预约余位对账脚本（只读查询，不修改任何数据）
-- 用途：校验 play_session.booked_count 与有效预约（CONFIRMED / CHECKED_IN）
--       的 party_size 之和是否一致；返回空结果表示一致，有行表示不一致。
-- 触发条件 / 调用时机（详见 docs/database-design.md 第 9.1~9.4 节）：
--   1. 初始化：执行 schema.sql + seed.sql 之后立即执行一次，确认基线一致（预期空结果）；
--   2. 发布后：每次涉及预约创建/取消/改期/到店/未到店/完成的代码发布后执行一次；
--   3. 定时巡检：每日低峰期执行（Linux cron / Windows 任务计划 / MySQL EVENT 三种方案见文档 9.3）；
--   4. 异常与运维：用户反馈余位异常、并发压测或批量导入之后、备份/导出之前；
--   5. 修复前后：执行下方注释掉的修复 UPDATE 前后各执行一次，确认修复结果。
-- 说明：本脚本是独立 SQL，不建存储过程、不建触发器，也不会在业务事务中自动执行；
--       正常写入由 BookingService 在同一事务内维护 booked_count，本脚本只做事后对账。
-- ============================================================================

SELECT
  ps.id,
  ps.session_code,
  ps.booked_count AS cached_booked_count,
  COALESCE(SUM(CASE WHEN b.status IN ('CONFIRMED','CHECKED_IN') THEN b.party_size ELSE 0 END), 0) AS actual_booked_count
FROM play_session ps
LEFT JOIN booking b ON b.session_id = ps.id
GROUP BY ps.id, ps.session_code, ps.booked_count
HAVING cached_booked_count <> actual_booked_count;

-- 仅在确认无并发写入并完成备份后用于修复（执行前请手工核对上面的差异行）。
-- UPDATE play_session ps
-- LEFT JOIN (
--   SELECT session_id, SUM(party_size) total
--   FROM booking
--   WHERE status IN ('CONFIRMED','CHECKED_IN')
--   GROUP BY session_id
-- ) x ON x.session_id = ps.id
-- SET ps.booked_count = COALESCE(x.total, 0);
