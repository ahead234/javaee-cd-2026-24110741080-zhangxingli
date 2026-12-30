-- ============================================================================
-- 演示 / 截图辅助数据（仅用于教学演示与 docs/screenshots 复现，不要用于生产）
-- 前置：已按顺序执行 sql/schema.sql、sql/seed.sql。
-- 作用：
--   1. 追加 7 间房（R06~R12），使房间总数达到 12 条，可演示分页（每页 10 条 → 2 页）；
--   2. 把 seed.sql 中 OPEN 状态的场次整体平移到“今天起第 6 天”之后的对应日期，
--      保证任意日期演示都能看到可预约场次；
--   3. 为剧本 1 追加一个同剧本的开放场次（默认“今天起第 9 天 19:00”），
--      作为预约改期（BK202610290001 / 场次 1）的目标场次。
-- 截图说明：2026-12-30 执行本脚本时，OPEN 场次平移到 2027-01-05 起，
--          追加场次编号为 SS-20270108-01，与 docs/screenshots/ 中截图一致。
-- 可重复执行：房间用 INSERT IGNORE，追加场次用 WHERE NOT EXISTS 判重。
-- ============================================================================
USE script_booking;

INSERT IGNORE INTO room (room_code, room_name, capacity, location, status, note) VALUES
('R06','暮色六号房',6,'三层北侧','ACTIVE','小型沉浸房'),
('R07','回声七号房',5,'四层东侧','ACTIVE','隔音良好'),
('R08','星轨八号房',8,'四层西侧','ACTIVE','大桌布局'),
('R09','雾屿九号房',6,'五层南侧','MAINTENANCE','检修中'),
('R10','拾光十号房',7,'五层北侧','ACTIVE',NULL),
('R11','夜航十一号房',6,'六层东侧','ACTIVE','可调灯光'),
('R12','晴川十二号房',5,'六层西侧','DISABLED','暂停使用');

-- 把 OPEN 场次整体平移到未来：seed.sql 最早开放场次是 2026-11-01 14:00
UPDATE play_session
   SET start_time = TIMESTAMP(DATE_ADD(DATE(start_time), INTERVAL DATEDIFF(CURDATE(), '2026-11-01') + 6 DAY), TIME(start_time)),
       end_time   = TIMESTAMP(DATE_ADD(DATE(end_time),   INTERVAL DATEDIFF(CURDATE(), '2026-11-01') + 6 DAY), TIME(end_time))
 WHERE status = 'OPEN';

-- 为剧本 1（《雾港来信》）追加一个开放的改期目标场次；编号按日期生成，如 SS-20270108-01
INSERT INTO play_session
  (session_code, script_id, start_time, end_time, capacity, booked_count, room_name, dm_name, unit_price, status, remark)
SELECT CONCAT('SS-', DATE_FORMAT(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '%Y%m%d'), '-01'), 1,
       TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '19:00:00'),
       TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '23:00:00'),
       6, 0, '沉浸一号房', '阿远', 128.00, 'OPEN', '改期演示目标场次'
  FROM DUAL
 WHERE NOT EXISTS (
   SELECT 1 FROM play_session
    WHERE session_code = CONCAT('SS-', DATE_FORMAT(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '%Y%m%d'), '-01')
 );

-- 执行后可用以下语句核对：
-- SELECT COUNT(*) AS rooms FROM room;                         -- 预期 12
-- SELECT session_code, start_time, status, capacity, booked_count FROM play_session WHERE status='OPEN' ORDER BY start_time;
