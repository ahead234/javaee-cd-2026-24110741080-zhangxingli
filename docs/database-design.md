# 数据库设计说明书

| 项 | 内容 |
| --- | --- |
| 项目名称 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 数据库 | MySQL 8.0 / InnoDB / `utf8mb4`（`utf8mb4_0900_ai_ci`） |
| 库名 | `script_booking` |
| 文档版本 | V1.4（2026-12-30，第三轮评语整改：在「2. 表清单与关系」显式标注 `room` 容量业务规则与 `CHECK (capacity BETWEEN 2 AND 30)` 落点，并与 `sql/schema.sql` 逐字核对） |
| 关联文档 | [需求规格说明书](requirements.md)、[架构设计说明书](development-spec.md)、[接口清单](routes.md) |

### 文档修订记录

| 版本 | 日期 | 修订内容 | 依据 |
| --- | --- | --- | --- |
| V0.1 | 2026-11-03 ～ 2026-11-24 | 初版 8 张表（用户、角色、剧本、场次、预约、评价、日志等）与状态字段 | 实验一～三；提交 `a410087` |
| V0.2 | 2026-11-25 ～ 2026-11-26 | 新增 `room` 房间表（含容量 2–30 CHECK 与状态）；预约表新增 `original_session_id`、`reschedule_count` 以支撑改期 | 实验四、实验五；`sql/upgrade-room.sql`、`sql/upgrade-booking-reschedule.sql` |
| V1.0 | 2026-11-30 ～ 2026-12-01 | 补充注册手机号/邮箱唯一约束与对应升级脚本；同步 9 张表最终结构 | `sql/upgrade-register-phone.sql`、`sql/upgrade-user-email.sql` |
| V1.1 | 2026-12-28 | 按考核大纲补全为数据库设计说明书：逐表字段清单、范式与反范式说明、索引与查询匹配分析、容量估算与升级脚本对照；修正前版遗漏的 `room` 表与字段 | 考核大纲环节五；整改见 [docs/iteration-log.md](iteration-log.md) |
| V1.2 | 2026-12-28 | 表清单补「约束 / 索引名」列并注明与 `schema.sql` 的对应；补应用侧连接池说明；新增 `check_booking_capacity.sql` 的使用场景、调度方案与告警处置（9.1 ～ 9.4） | 平台第一次评语（架构与数据库文档第 1 条、数据库脚本第 1 条）；流程见 `docs/iteration-log.md` 第 8 节 |
| V1.3 | 2026-12-30 | 新增 2.1 节「主键 / 外键 / 唯一 / CHECK 约束明细表」，逐表列出约束类型、字段与约束名；明确 `room.ck_room_capacity` 的 `CHECK (capacity BETWEEN 2 AND 30)` 位置；9.2 注明触发条件已写入脚本头部注释；补 `sql/demo-screenshot-data.sql` 与截图证据入口 | 平台第二次评语（架构与数据库文档第 1 条、数据库脚本第 1、2 条）；见 `docs/iteration-log.md` 第 9 节 |
| V1.4 | 2026-12-30 | 在 2 节表清单下新增「业务规则 · 房间容量」显式说明（`CHECK (capacity BETWEEN 2 AND 30)` 与 `RoomService#validate` 的应用层/数据库层双层校验）；表清单第 5 行 `room` 关键约束列同步写出完整表达式；更正第 1 节第 7 条连接池说明为“参数唯一来源于 `db.pool.properties`，代码无默认值” | 平台第三轮评语（架构与数据库文档第 1、2 条）；见 `docs/iteration-log.md` 第 10 节 |

## 1. 设计目标与约束

1. **强一致优先**：余位（`booked_count`）与预约状态在同一事务内维护，数据库约束兜底，不能出现负数或超卖；
2. **约束下沉**：能由数据库表达的规则（唯一、外键、CHECK、条件唯一）尽量下沉，服务层负责给出可读提示；
3. **保留历史**：核心业务数据不做物理删除，用状态字段表达停用/取消/隐藏，保证预约、评价与审计可追溯；
4. **支持审计**：关键写操作在同事务写 `sys_operation_log`；
5. **MySQL 8 特性合理使用**：CHECK 约束、生成列（条件唯一索引）、`DECIMAL` 金额、`ENUM` 枚举、`ON UPDATE CURRENT_TIMESTAMP`；
6. 表数量控制在 9 张，不预先拆分不存在的扩展点；
7. **连接管理**：应用侧不引入第三方连接池，由 `com.example.scriptbooking.util.Database` 内置轻量连接池复用物理连接（借出前 `isValid` 校验、归还时回滚未提交事务并恢复 `autoCommit`）；**连接池参数（`db.pool.max` / `db.pool.timeoutMs` / `db.pool.validateTimeoutSeconds`）与连接参数只来自配置文件 `db.pool.properties`（可被 `db.properties` 或环境变量覆盖），`Database.java` 内不保留任何默认数值**，池参数与驱动缺项或非法值在应用启动（类加载）时快速失败，`db.url` / `db.username` / `db.password` 在首次建立物理连接时校验。对账脚本走一次性短连接，执行完即断开。设计见 [架构设计说明书 5.7 节](development-spec.md)。

## 2. 表清单与关系

共 **9 张表**，均定义在 `sql/schema.sql`（`grep -c "CREATE TABLE" sql/schema.sql` → 9），逐表用途与关键约束如下，字段级明细见第 3 节：

| # | 表 | 用途 | 关键约束 | 约束 / 索引名（与 `sql/schema.sql` 一致） |
| --- | --- | --- | --- | --- |
| 1 | `sys_user` | 用户账号 | `username`、`email`、`phone` 唯一；`password_hash` 为 BCrypt 哈希；状态 `ACTIVE/DISABLED` | `uk_sys_user_username`、`uk_sys_user_email`、`uk_sys_user_phone` |
| 2 | `sys_role` | 角色字典 | `role_code` 唯一：`ADMIN/MANAGER/STAFF/PLAYER/VIEWER` | `uk_sys_role_code` |
| 3 | `sys_user_role` | 用户-角色多对多 | `(user_id, role_id)` 联合主键，外键关联用户与角色 | 联合主键 `(user_id, role_id)`、`fk_user_role_user`、`fk_user_role_role` |
| 4 | `script_book` | 剧本档案 | `script_code` 唯一；人数与时长 CHECK；状态 `PENDING/ACTIVE/INACTIVE` | `uk_script_code`、`ck_script_players`、`ck_script_duration` |
| 5 | `room` | 房间档案 | `room_code`、`room_name` 唯一；**容量业务规则 `CHECK (capacity BETWEEN 2 AND 30)`**；状态 `ACTIVE/MAINTENANCE/DISABLED` | `uk_room_code`、`uk_room_name`、`ck_room_capacity` |
| 6 | `play_session` | 场次排期 | `session_code` 唯一；`script_id` 外键；容量/时间/价格 CHECK；`0 <= booked_count <= capacity` | `uk_session_code`、`fk_session_script`、`ck_session_capacity`、`ck_session_time`、`ck_session_price` |
| 7 | `booking` | 预约单 | `booking_code` 唯一；用户/场次外键；`party_size > 0`；生成列 `active_user_session` 唯一 | `uk_booking_code`、`uk_booking_active`、`fk_booking_user`、`fk_booking_session`、`ck_booking_party_size` |
| 8 | `review` | 评价 | `booking_id` 唯一（一单一评）；评分 CHECK 1–5；状态 `PENDING/PUBLISHED/HIDDEN` | `uk_review_booking`、`fk_review_booking`、`fk_review_user`、`fk_review_moderator`、`ck_review_rating`、`ck_review_story`、`ck_review_dm`、`ck_review_atmosphere` |
| 9 | `sys_operation_log` | 操作日志 | 操作人外键可空；按创建时间与实体检索 | `fk_log_operator`、`idx_log_created`、`idx_log_entity` |

> **业务规则 · 房间容量（`room.ck_room_capacity`）**：`sql/schema.sql` 的 `room` 表在字段后写明
> `CONSTRAINT ck_room_capacity CHECK (capacity BETWEEN 2 AND 30)`（带中文注释“房间容量约束：2 ~ 30 人”）。
> 这是一条**数据库层兜底的业务规则**：应用层 `RoomService#validate` 先校验并提示“房间容量必须在2到30之间”（表单回显），
> 即使绕过页面直接写库也会被 CHECK 拒绝（MySQL 8.0.16+ 对 CHECK 实际生效）。同一规则在本文 2.1 节约束明细表、3.5 节 `room` 字段表、第 9 节一致性核对表列出，三处与 `sql/schema.sql` 一致；核对命令：`grep -n "ck_room_capacity" sql/schema.sql docs/database-design.md`。

**关系**（ER 简述）：

- `sys_user` N—N `sys_role`（通过 `sys_user_role`）；
- `sys_user` 1—N `booking`；`sys_user` 1—N `review`；`sys_user` 1—N `sys_operation_log`（`operator_id` 可空）；`sys_user` 1—N `review`（`moderated_by` 可空）；
- `script_book` 1—N `play_session`；
- `play_session` 1—N `booking`；
- `booking` 1—0..1 `review`（`uk_review_booking` 保证一单一评）；
- `play_session.room_name` 以**文本**引用 `room.room_name`，不设外键（原因见 3.2 设计取舍）。

```
sys_user ──< sys_user_role >── sys_role
   │ 1
   ├──< booking >──1 play_session >──1 script_book
   │        │ 1
   │        └──0..1 review
   ├──< review
   └──< sys_operation_log
room.room_name ──(文本引用，无外键)── play_session.room_name
```

### 2.1 主键、外键、唯一与 CHECK 约束明细

下表按 `sql/schema.sql` 逐表核对（约束名与建表语句完全一致）；**主键**每表一个，**外键**共 9 个（InnoDB 默认 `RESTRICT`），**CHECK** 共 11 个。MySQL 8.0.16+ 对 CHECK 实际生效，应用层 `Validators` / Service 同时做友好提示，数据库约束作为最后一道兜底。

| 表 | 主键 | 外键（字段 → 引用表.字段） | 唯一约束（字段） | CHECK 约束（表达式） | 普通索引 |
| --- | --- | --- | --- | --- | --- |
| `sys_user` | `id` | 无 | `uk_sys_user_username(username)`、`uk_sys_user_email(email)`、`uk_sys_user_phone(phone)`（NULL 可重复） | 无（状态用 ENUM 限定 `ACTIVE/DISABLED`） | 无 |
| `sys_role` | `id` | 无 | `uk_sys_role_code(role_code)` | 无（角色码用 ENUM 限定 5 种） | 无 |
| `sys_user_role` | `(user_id, role_id)` 联合主键 | `fk_user_role_user(user_id → sys_user.id)`、`fk_user_role_role(role_id → sys_role.id)` | 联合主键已保证唯一 | 无 | 无 |
| `script_book` | `id` | 无 | `uk_script_code(script_code)` | `ck_script_players(min_players > 0 AND max_players >= min_players)`、`ck_script_duration(duration_minutes > 0)` | `idx_script_search(status, genre, title)` |
| `room` | `id` | 无（`play_session.room_name` 为文本引用，不建外键，见 4.2） | `uk_room_code(room_code)`、`uk_room_name(room_name)` | **`ck_room_capacity: CHECK (capacity BETWEEN 2 AND 30)`**（`sql/schema.sql` `room` 表定义末尾，带注释） | 无 |
| `play_session` | `id` | `fk_session_script(script_id → script_book.id)` | `uk_session_code(session_code)` | `ck_session_capacity(capacity > 0 AND booked_count >= 0 AND booked_count <= capacity)`、`ck_session_time(end_time > start_time)`、`ck_session_price(unit_price >= 0)` | `idx_session_filter(start_time, status, script_id)`、`idx_session_room_time(room_name, start_time, end_time)` |
| `booking` | `id` | `fk_booking_user(user_id → sys_user.id)`、`fk_booking_session(session_id → play_session.id)` | `uk_booking_code(booking_code)`、`uk_booking_active(active_user_session)`（生成列：有效状态时 `user_id:session_id`，实现“同用户同场次仅一笔有效预约”） | `ck_booking_party_size(party_size > 0)` | `idx_booking_user(user_id, created_at)`、`idx_booking_session_status(session_id, status)`、`idx_booking_filter(status, created_at)` |
| `review` | `id` | `fk_review_booking(booking_id → booking.id)`、`fk_review_user(user_id → sys_user.id)`、`fk_review_moderator(moderated_by → sys_user.id)` | `uk_review_booking(booking_id)`（一单一评） | `ck_review_rating(rating BETWEEN 1 AND 5)`、`ck_review_story(story_rating IS NULL OR story_rating BETWEEN 1 AND 5)`、`ck_review_dm(dm_rating IS NULL OR dm_rating BETWEEN 1 AND 5)`、`ck_review_atmosphere(atmosphere_rating IS NULL OR atmosphere_rating BETWEEN 1 AND 5)` | `idx_review_status(status, created_at)`、`idx_review_user(user_id, created_at)` |
| `sys_operation_log` | `id` | `fk_log_operator(operator_id → sys_user.id)`（`operator_id` 可空，系统任务写入时为 NULL） | 无 | 无 | `idx_log_created(created_at)`、`idx_log_entity(entity_type, entity_id)` |

> 核对命令：`grep -n "CONSTRAINT\\|CHECK\\|PRIMARY KEY\\|INDEX" sql/schema.sql`；`room` 表的 `ck_room_capacity` 与文档 3.5 节字段表、`RoomService#validate` 的“房间容量必须在2到30之间”提示三处一致。

## 3. 表结构明细

字段清单与 `sql/schema.sql` 一致，核对方式：`grep -c "CREATE TABLE" sql/schema.sql` → 9。

### 3.1 `sys_user` 用户账号

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `username` | VARCHAR(50) | 否 | `uk_sys_user_username` | 登录名，唯一 |
| `email` | VARCHAR(120) | 是 | `uk_sys_user_email`（NULL 可重复） | 邮箱，唯一 |
| `password_hash` | VARCHAR(100) | 否 | — | BCrypt 哈希（cost 10），不存明文 |
| `display_name` | VARCHAR(60) | 否 | — | 展示名 |
| `phone` | VARCHAR(30) | 是 | `uk_sys_user_phone`（NULL 可重复） | 注册必填 11 位，并发由唯一索引兜底 |
| `status` | ENUM | 否 | 默认 `ACTIVE` | `ACTIVE` / `DISABLED` |
| `created_at` | DATETIME | 否 | 默认当前时间 | 创建时间 |
| `updated_at` | DATETIME | 否 | 默认当前时间，`ON UPDATE` | 更新时间 |

### 3.2 `sys_role` 角色字典

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `role_code` | ENUM | 否 | `uk_sys_role_code` | `ADMIN/MANAGER/STAFF/PLAYER/VIEWER` |
| `role_name` | VARCHAR(40) | 否 | — | 中文显示名 |

### 3.3 `sys_user_role` 用户-角色关联

| 字段 | 类型 | 空 | 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `user_id` | BIGINT | 否 | 联合主键，`fk_user_role_user` | 关联 `sys_user.id` |
| `role_id` | BIGINT | 否 | 联合主键，`fk_user_role_role` | 关联 `sys_role.id` |

### 3.4 `script_book` 剧本档案

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `script_code` | VARCHAR(30) | 否 | `uk_script_code` | 业务编号，唯一 |
| `title` | VARCHAR(120) | 否 | — | 标题 |
| `genre` | VARCHAR(50) | 否 | — | 类型（推理 / 情感 / 机制等） |
| `min_players` / `max_players` | INT | 否 | `ck_script_players`：`min_players > 0 AND max_players >= min_players` | 人数范围 |
| `duration_minutes` | INT | 否 | `ck_script_duration`：`> 0` | 时长（分钟） |
| `difficulty` | ENUM | 否 | 默认 `MEDIUM` | `EASY/MEDIUM/HARD` |
| `tags` | VARCHAR(255) | 是 | — | 标签，逗号分隔 |
| `description` | TEXT | 是 | — | 简介 |
| `cover_path` | VARCHAR(255) | 是 | — | 封面相对路径（上传后为 `/uploads/covers/<随机名>`） |
| `status` | ENUM | 否 | 默认 `PENDING` | `PENDING/ACTIVE/INACTIVE` |
| `created_at` / `updated_at` | DATETIME | 否 | 默认当前时间 / `ON UPDATE` | 时间戳 |

索引：`idx_script_search (status, genre, title)`。

### 3.5 `room` 房间档案

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `room_code` | VARCHAR(20) | 否 | `uk_room_code` | 房间编号，唯一，创建后只读 |
| `room_name` | VARCHAR(60) | 否 | `uk_room_name` | 房间名称，唯一，创建后只读 |
| `capacity` | INT | 否 | `ck_room_capacity`：`BETWEEN 2 AND 30` | 房间容纳人数 |
| `location` | VARCHAR(80) | 是 | — | 位置 |
| `status` | ENUM | 否 | 默认 `ACTIVE` | `ACTIVE` 可用 / `MAINTENANCE` 检修 / `DISABLED` 停用 |
| `note` | VARCHAR(255) | 是 | — | 备注 |
| `created_at` / `updated_at` | DATETIME | 否 | 默认当前时间 / `ON UPDATE` | 时间戳 |

### 3.6 `play_session` 场次排期

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `session_code` | VARCHAR(30) | 否 | `uk_session_code` | 场次编号，唯一 |
| `script_id` | BIGINT | 否 | `fk_session_script` → `script_book.id` | 所属剧本 |
| `start_time` / `end_time` | DATETIME | 否 | `ck_session_time`：`end_time > start_time` | 起止时间 |
| `capacity` | INT | 否 | `ck_session_capacity` 组合约束 | 场次容量 |
| `booked_count` | INT | 否 | 默认 0，`0 <= booked_count <= capacity` | 有效预约人数缓存（派生数据） |
| `room_name` | VARCHAR(60) | 是 | — | 房间名文本快照（见 4.2 取舍） |
| `dm_name` | VARCHAR(60) | 是 | — | 主持人 DM |
| `unit_price` | DECIMAL(10,2) | 否 | 默认 `0.00`，`ck_session_price`：`>= 0` | 单价 |
| `status` | ENUM | 否 | 默认 `DRAFT` | `DRAFT/OPEN/CLOSED/IN_PROGRESS/COMPLETED/CANCELLED` |
| `remark` | VARCHAR(500) | 是 | — | 备注 |
| `created_at` / `updated_at` | DATETIME | 否 | 默认当前时间 / `ON UPDATE` | 时间戳 |

索引：`idx_session_filter (start_time, status, script_id)`、`idx_session_room_time (room_name, start_time, end_time)`。

### 3.7 `booking` 预约单

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `booking_code` | VARCHAR(32) | 否 | `uk_booking_code` | 预约编号，唯一 |
| `user_id` | BIGINT | 否 | `fk_booking_user` → `sys_user.id` | 下单玩家 |
| `session_id` | BIGINT | 否 | `fk_booking_session` → `play_session.id` | 当前场次（改期后指向新场次） |
| `original_session_id` | BIGINT | 是 | — | 改期前场次（仅记录，无外键） |
| `party_size` | INT | 否 | `ck_booking_party_size`：`> 0` | 人数 |
| `reschedule_count` | INT | 否 | 默认 0 | 改期次数（最多 1 次） |
| `contact_name` | VARCHAR(60) | 否 | — | 联系人 |
| `contact_phone` | VARCHAR(30) | 否 | — | 联系电话 |
| `status` | ENUM | 否 | 默认 `CONFIRMED` | `CONFIRMED/CANCELLED_BY_PLAYER/CANCELLED_BY_STORE/CHECKED_IN/COMPLETED/NO_SHOW` |
| `player_note` | VARCHAR(500) | 是 | — | 玩家备注 |
| `active_user_session` | VARCHAR(100) | 是 | 生成列 STORED，`uk_booking_active` 唯一 | 条件唯一：有效状态时为 `user_id:session_id`，否则 NULL |
| `created_at` / `updated_at` | DATETIME | 否 | 默认当前时间 / `ON UPDATE` | 时间戳 |

索引：`idx_booking_user (user_id, created_at)`、`idx_booking_session_status (session_id, status)`、`idx_booking_filter (status, created_at)`、`uk_booking_active (active_user_session)`。

### 3.8 `review` 评价

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `booking_id` | BIGINT | 否 | `uk_review_booking`、`fk_review_booking` | 一单一评 |
| `user_id` | BIGINT | 否 | `fk_review_user` | 评价作者 |
| `rating` | TINYINT | 否 | `ck_review_rating`：1–5 | 总评分 |
| `story_rating` / `dm_rating` / `atmosphere_rating` | TINYINT | 是 | 各自 CHECK：NULL 或 1–5 | 分项评分 |
| `content` | VARCHAR(2000) | 否 | — | 评价内容 |
| `status` | ENUM | 否 | 默认 `PENDING` | `PENDING/PUBLISHED/HIDDEN` |
| `moderation_reason` | VARCHAR(500) | 是 | — | 审核原因（审核时由服务层强制必填） |
| `moderated_by` | BIGINT | 是 | `fk_review_moderator` → `sys_user.id` | 审核人 |
| `created_at` / `updated_at` | DATETIME | 否 | 默认当前时间 / `ON UPDATE` | 时间戳 |

索引：`idx_review_status (status, created_at)`、`idx_review_user (user_id, created_at)`。

### 3.9 `sys_operation_log` 操作日志

| 字段 | 类型 | 空 | 默认 / 约束 | 说明 |
| --- | --- | :-: | --- | --- |
| `id` | BIGINT | 否 | PK, AUTO_INCREMENT | 主键 |
| `operator_id` | BIGINT | 是 | `fk_log_operator` → `sys_user.id` | 操作人（系统动作可空） |
| `action` | VARCHAR(80) | 否 | — | 动作编码（如 `LOGIN_LOCKED`、`BOOKING_CREATE`） |
| `entity_type` | VARCHAR(50) | 否 | — | 对象类型 |
| `entity_id` | BIGINT | 是 | — | 对象 ID |
| `detail` | VARCHAR(1000) | 是 | — | 详情文本 |
| `ip_address` | VARCHAR(45) | 是 | — | 客户端 IP（兼容 IPv6） |
| `created_at` | DATETIME | 否 | 默认当前时间 | 时间 |

索引：`idx_log_created (created_at)`、`idx_log_entity (entity_type, entity_id)`。

## 4. 范式分析与设计取舍

### 4.1 规范化程度

- 全部表主键为单一代理键 `id`，业务编号另设唯一约束；非主属性完全函数依赖于主键，满足 **3NF**；
- `sys_user_role` 为纯关联表，满足 BCNF；角色码用 `sys_role` 字典表而不是在用户表存逗号串，避免多值字段；
- `script_book` 抽取 `min_players/max_players` 而非在预约表冗余剧本信息，预约只引用 `session_id` 再关联剧本，避免更新异常；
- 枚举字段使用 `ENUM` 而非独立字典表（除角色外）：状态值稳定、校验由数据库完成，减少连接；若后续需要状态国际化或动态增减，再抽字典表。

### 4.2 有意保留的冗余与取舍

| 设计 | 是否违反范式 | 原因与一致性保障 |
| --- | --- | --- |
| `play_session.booked_count` 缓存有效预约人数之和 | 是（派生数据） | 余位查询与并发下单必须高频读取，实时 `SUM` 成本高且加锁复杂；所有写路径（创建、取消、改期两侧、场次取消、未到店、完成）都在**同一事务**内更新该字段，并有 `0 <= booked_count <= capacity` CHECK 兜底；`sql/check_booking_capacity.sql` 负责对账 |
| `play_session.room_name` 直接存房间名称文本，不设 `room_id` 外键 | 是（文本引用） | 房间的编号与名称创建后只读，排期现场以“房间名 + 时段”判断冲突；用名称文本可让历史场次与预约不受房间档案调整影响，也简化排期冲突 SQL；代价是无法做数据库级引用完整性，由 `RoomService` 禁止有未结束排期的房间改名/停用兜底 |
| `play_session.dm_name` 存文本 | 否（无 DM 表） | 主持人未建独立档案，属于场次属性 |
| `booking.original_session_id` 不加外键 | 轻微 | 仅作改期历史记录，原场次不会被删除；不加外键避免改期事务中额外的引用检查 |
| `sys_operation_log.detail` 存文本 | 否 | 审计日志按写入时刻快照留痕，不随业务表变化 |
| `active_user_session` 生成列 + 唯一索引 | 否（约束实现手段） | 表达“同一用户同一场次最多一笔有效预约”的条件唯一约束，MySQL 普通唯一索引无法带 WHERE 条件 |

### 4.3 条件唯一预约的实现

```sql
active_user_session VARCHAR(100)
  GENERATED ALWAYS AS (
    CASE WHEN status IN ('CONFIRMED','CHECKED_IN')
         THEN CONCAT(user_id, ':', session_id)
         ELSE NULL END
  ) STORED,
CONSTRAINT uk_booking_active UNIQUE (active_user_session)
```

- 有效预约（`CONFIRMED` / `CHECKED_IN`）生成 `"userId:sessionId"`，重复写入被唯一索引拒绝；
- 已取消、完成、未到店记录生成 `NULL`，不阻止同一用户之后再次预约该场次；
- 服务层仍在场次行锁内主动查询一次，以便返回可读的中文提示，数据库唯一索引作为并发兜底。

## 5. 索引与查询匹配

索引设计原则：只为**实际查询**建索引，优先覆盖“等值过滤列 + 排序列”，避免冗余单列索引。

| 索引 | 列 | 对应查询（DAO） | 匹配说明 |
| --- | --- | --- | --- |
| `idx_script_search` | `(status, genre, title)` | 前台剧本列表 `WHERE s.status='ACTIVE'` + 可选 genre + 标题模糊；后台列表按 status/genre | `status`、`genre` 等值前缀可用；`title LIKE '%kw%'` 前导通配符不能用索引定位，靠前缀过滤缩小范围，数据量小可接受 |
| `idx_session_filter` | `(start_time, status, script_id)` | 后台场次列表按日期/状态筛选并按 `start_time` 排序；前台“近期开放场次” `status='OPEN' AND start_time>NOW() ORDER BY start_time` | 日期范围与 `ORDER BY start_time` 可用索引顺序；剧本详情的 `WHERE ps.script_id=? AND status='OPEN' AND start_time>NOW()` 仅部分命中，若数据量增长建议补 `(script_id, status, start_time)` 复合索引（列入后续优化，不预先加） |
| `idx_session_room_time` | `(room_name, start_time, end_time)` | 排期冲突检查 `WHERE room_name=? AND status<>'CANCELLED' AND start_time<? AND end_time>?`；房间未结束排期检查 | `room_name` 等值 + 时间范围，命中良好 |
| `idx_booking_user` | `(user_id, created_at)` | “我的预约” `WHERE b.user_id=? ORDER BY b.created_at DESC` | 等值 + 排序，避免额外排序 |
| `idx_booking_session_status` | `(session_id, status)` | 场次有效预约统计、场次取消批量更新、对账脚本 | `session_id` 等值 + `status` 过滤 |
| `idx_booking_filter` | `(status, created_at)` | 后台预约列表按状态筛选 + 时间排序 | 等值 + 排序前缀 |
| `uk_booking_active` | `(active_user_session)` | 条件唯一约束与重复预约兜底 | 唯一索引 |
| `uk_booking_code`、`uk_session_code`、`uk_script_code`、`uk_room_code`、`uk_room_name`、`uk_review_booking` | 单列唯一 | 按业务编号/名称精确查找、一单一评 | 唯一索引 |
| `idx_review_status` | `(status, created_at)` | 后台评价审核列表：按 status 分页按 `created_at` 排序 | 等值 + 排序 |
| `idx_review_user` | `(user_id, created_at)` | “我的评价” | 等值 + 排序 |
| `idx_log_created` | `(created_at)` | 操作日志列表按时间倒序、按时间范围筛选 | 排序/范围 |
| `idx_log_entity` | `(entity_type, entity_id)` | 按对象查审计记录 | 等值 + 等值 |

**未建索引的取舍**：

- `review.booking_id` 已有唯一索引，无需重复建；
- 按 `script_id` 查公开评价走 `booking → play_session` 关联，数据量在单店规模（见第 8 节）较小，不额外建覆盖索引；
- `sys_user.username/phone` 的唯一索引同时承担注册查重与登录查询，无需另建普通索引；
- 模糊搜索（剧本标题、预约编号）不建全文索引，避免引入 `FULLTEXT` 分词维护成本。

## 6. 约束与数据一致性

| 机制 | 内容 | 作用 |
| --- | --- | --- |
| 唯一约束 | 用户名、邮箱、手机号、剧本编号、房间编号/名称、场次编号、预约编号 | 业务标识唯一，并发注册由数据库兜底 |
| 唯一约束（业务） | `uk_review_booking` | 一单一评 |
| 条件唯一 | `uk_booking_active (active_user_session)` | 同一用户同一场次最多一笔有效预约 |
| 外键 | 用户-角色、剧本-场次、用户/场次-预约、预约/用户/审核人-评价、操作人-日志、场次-剧本 | 引用完整性；**不设级联删除**，避免误删业务数据 |
| CHECK | 剧本人数/时长、房间容量 2–30、场次容量与余位范围/时间先后/价格非负、预约人数 > 0、评分 1–5 | 数据库层兜底非法值 |
| 事务 + 行锁 | 场次 `SELECT ... FOR UPDATE`；预约与 `booked_count` 同事务；改期两侧名额同事务 | 并发不超卖、不出现负容量、改期两侧一致 |
| 审计 | 关键写操作同事务写 `sys_operation_log` | 可追溯谁在何时对哪条记录做了什么 |

**对账**：`sql/check_booking_capacity.sql` 比较每个场次 `booked_count` 与 `SUM(party_size)`（状态为 `CONFIRMED`、`CHECKED_IN`），结果应为空；脚本附带修复 SQL 默认注释，须停写并备份后人工启用。

## 7. 删除策略

- 不提供剧本、场次、用户、房间的物理删除路由；
- 剧本/用户用状态 `INACTIVE`/`DISABLED` 停用；房间用 `MAINTENANCE`/`DISABLED`；场次用 `CANCELLED`；评价用 `HIDDEN`；
- 外键不配置 `ON DELETE CASCADE`；`schema.sql` 重建时先关 `FOREIGN_KEY_CHECKS` 再 `DROP TABLE`，仅用于初始化脚本；
- 保留历史使预约、评价、审计日志在业务停用后仍可查询。

## 8. 容量估算与性能考虑

单门店教学/小规模运营的估算（非压测结论，用于判断索引与字段长度是否够用）：

| 表 | 预估行数 | 依据 |
| --- | --- | --- |
| `sys_user` | ≤ 1 万 | 单店玩家 + 员工 |
| `script_book` | ≤ 500 | 剧本库规模 |
| `room` | ≤ 50 | 单店房间数 |
| `play_session` | ≤ 1 万 / 年 | 每日 1～30 场 |
| `booking` | ≤ 10 万 / 年 | 场均 10 单以内 |
| `review` | ≤ 5 万 / 年 | 一单一评，非全部评价 |
| `sys_operation_log` | ≤ 50 万 / 年 | 写操作逐条留痕，后续需归档（已知限制） |

在该规模下，单表索引均可常驻内存，分页查询使用 `LIMIT ? OFFSET ?`；报表统计使用 `GROUP BY` 实时聚合，未建汇总表（后续可加按日汇总）。`detail`、`content` 等文本字段长度上限与需求中的输入校验一致。

## 9. 初始化与升级脚本

| 脚本 | 用途 | 备注 |
| --- | --- | --- |
| `sql/schema.sql` | 建库 + 9 张表 + 约束 + 索引 | 先 `DROP TABLE IF EXISTS` 重建，**勿对已有数据的库执行** |
| `sql/seed.sql` | 演示账号（admin/manager/staff/player/viewer/disabled）、剧本、房间、场次、预约、评价、日志 | 固定 ID，仅适合新建教学库；演示口令 `123456`（BCrypt 哈希），上线前清理 |
| `sql/check_booking_capacity.sql` | 余位对账（结果应为空）+ 注释掉的修复 SQL；**文件头部注释列出 5 类触发条件/调用时机** | 每次改预约逻辑后、初始化后、发布后与每日巡检执行（见 9.2） |
| `sql/demo-screenshot-data.sql` | 演示/截图辅助数据：追加 7 间房（共 12 间，用于房间分页）并把 `OPEN` 场次平移到未来、补 1 个同剧本改期目标场次 | 仅在 `schema.sql` + `seed.sql` 之后执行；**不要用于生产**；截图复现见 `docs/screenshots/README.md` |
| `sql/upgrade-room.sql` | 历史库新增 `room` 表 | 对应 V0.2 |
| `sql/upgrade-booking-reschedule.sql` | 历史库为 `booking` 增加 `original_session_id`、`reschedule_count` | 对应 V0.2 改期 |
| `sql/upgrade-register-phone.sql` | 注册手机号唯一约束 | 对应 V1.0 |
| `sql/upgrade-user-email.sql` | 邮箱字段/唯一约束调整 | 对应 V1.0 |
| `sql/upgrade-script-covers.sql` | 将已上传的封面路径迁移到随 WAR 打包的 `/assets/img` 静态图 | 对应封面持久化兼容 |
| `sql/upgrade-cover-pending.sql` | 老库补剧本封面图片与审核状态字段（幂等） | 历史兼容脚本 |
| `sql/reset_passwords.sql` | 重置演示账号口令哈希 | 仅教学环境使用 |

初始化顺序：`schema.sql` → `seed.sql` → `check_booking_capacity.sql`（见 `DEPLOY.md` 第 4 节）。历史库只按需执行对应 `upgrade-*.sql`，不重跑 `schema.sql`。

### 9.1 `check_booking_capacity.sql` 余位对账：作用与原理

`play_session.booked_count` 是为避免每次统计都聚合 `booking` 而保留的冗余计数（见 4.2），由 `BookingService` 在事务内与预约状态同步增减。脚本用同一口径反算：

- 实际已占人数 = `booking` 中 `status IN ('CONFIRMED','CHECKED_IN')` 的 `party_size` 之和（与 `BookingService`、`SessionDao.changeBookedCount` 的口径一致）；
- 若 `booked_count <> 实际已占人数`，说明存在并发漏更新、手工改库或脚本绕过服务层，查询会返回差异行；
- 返回**空结果集即一致**；脚本本身只读（末尾的 `UPDATE` 修复语句默认注释，防止误执行）。

### 9.2 使用场景

| 场景 | 时机 | 目的 |
| --- | --- | --- |
| 回归核对 | 每次修改下单 / 取消 / 改期 / 场次取消逻辑并通过 `mvn test` 后 | 确认事务内两侧名额增减没有漏改 |
| 部署验收 | 执行 `schema.sql` + `seed.sql` 后，以及 `DEPLOY.md` 第 7 节验证时 | 初始化数据与演示数据余位一致 |
| 每日巡检 | 营业结束后定时执行（见 9.3） | 提前发现异常，不等玩家投诉 |
| 现场定位 | 出现“余位为负 / 超卖 / 改期后余位不符”反馈时 | 快速定位差异场次，再决定是否修复 |
| 修复后复核 | 执行注释中的修复 `UPDATE` 之后 | 确认差异归零，且修复需满足“无并发写入 + 已备份” |

> **触发条件核对**：上述 5 类时机已同步写入 `sql/check_booking_capacity.sql` 头部注释（初始化后、发布后、定时巡检、异常/运维、修复前后），脚本不建存储过程、不建触发器，也不在业务事务内自动调用；执行入口与调度见 9.3。

### 9.3 调度方案

本项目**不建存储过程**：对账脚本保持只读、可审查、可重复执行，避免在业务库中留下可写对象；定时执行交给外部调度器，按“只读校验 → 非空即告警 → 人工确认后修复”的闭环处理。以下三种方式任选其一即可：

**方案 A（推荐）：Linux cron + 结果非空告警**

```bash
# 每天 23:30 对账；-N -s 去掉列名与边框，结果为空文件即代表一致
30 23 * * * mysql -uroot -p"$DB_PASS" -N -s --default-character-set=utf8mb4 script_booking \
  < /opt/script-booking/sql/check_booking_capacity.sql \
  > /var/log/script-booking/capacity-$(date +\%F).log 2>&1; \
  [ -s /var/log/script-booking/capacity-$(date +\%F).log ] && \
  echo "余位不一致，见 /var/log/script-booking/capacity-$(date +\%F).log" | \
  mail -s "[雾灯剧场] 余位对账异常" ops@example.com
```

**方案 B：Windows 任务计划程序（与 `DEPLOY.md` 的 Windows 部署一致）**

```powershell
schtasks /Create /SC DAILY /ST 23:30 /TN "script-booking-capacity-check" /F /TR `
  "cmd /c \"mysql.exe --default-character-set=utf8mb4 -uroot -p*** script_booking < D:\deploy\sql\check_booking_capacity.sql > D:\deploy\logs\capacity.log 2>&1\""
```

**方案 C（可选，需 DBA 权限）：MySQL EVENT 写入 `sys_operation_log`**

```sql
-- 需 event_scheduler = ON 且账号有 EVENT 权限；本项目默认未创建该事件，仅作备选方案
SET GLOBAL event_scheduler = ON;
CREATE EVENT IF NOT EXISTS ev_capacity_check
ON SCHEDULE EVERY 1 DAY STARTS TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '23:30:00')
DO
  INSERT INTO sys_operation_log(operator_id, action, entity_type, entity_id, detail, ip_address)
  SELECT NULL, 'CAPACITY_MISMATCH', 'play_session', ps.id,
         CONCAT('booked_count=', ps.booked_count, ', actual=',
                COALESCE(SUM(CASE WHEN b.status IN ('CONFIRMED','CHECKED_IN') THEN b.party_size ELSE 0 END), 0)),
         'mysql-event'
  FROM play_session ps
  LEFT JOIN booking b ON b.session_id = ps.id
  GROUP BY ps.id, ps.booked_count
  HAVING ps.booked_count <> COALESCE(SUM(CASE WHEN b.status IN ('CONFIRMED','CHECKED_IN') THEN b.party_size ELSE 0 END), 0);
```

### 9.4 结果处理

1. **结果为空**：记录“一致”，无需处理；
2. **结果非空**：先保留查询输出（场次 `id`、`session_code`、缓存值与实际值），确认无并发写入与备份后再取消注释执行修复 `UPDATE`，随后重跑脚本确认结果为空；同时排查是否有绕过 `BookingService` 的写入口；
3. **根因修复**：若为代码缺陷（如新增写预约状态的分支未同步 `booked_count`），修 `SessionDao.changeBookedCount` 调用点并补页面/单测验证，修复记录写入 `sys_operation_log` 或运维记录，不靠手工改库收尾。

## 10. 安全与权限

- 仓库只保留 `db.properties.example` 与 `.env.example`，真实口令通过环境变量或部署机本地文件注入，`.gitignore` 排除 `db.properties`、`.env`；
- 应用账号密码仅存 BCrypt 哈希；日志与页面不输出口令、Token；
- 生产部署建议为应用创建最小权限账号（仅 `script_booking` 库的 DML + 必要 DDL），不使用 root；`DEPLOY.md` 第 10 节安全检查清单包含该项；
- 审计日志表不存密码或会话 Token。

## 11. 与代码及需求的一致性核对

| 断言 | 证据 | 状态 |
| --- | --- | --- |
| 9 张表 | `grep -c "CREATE TABLE" sql/schema.sql` → 9 | 已核对 |
| `room` 表存在且容量 CHECK 2–30 | `sql/schema.sql` `room` 表 `CONSTRAINT ck_room_capacity CHECK (capacity BETWEEN 2 AND 30)`（带注释），见 2.1 节 | 已核对 |
| 条件唯一预约生成列 | `sql/schema.sql` `active_user_session` + `uk_booking_active` | 已核对 |
| `booked_count` 与预约同事务更新 | `BookingService`、`SessionDao.changeBookedCount` | 已核对 |
| 索引名与设计文档一致 | `schema.sql` 中 `idx_*` / `uk_*` 名称 | 已核对 |
| 需求中的表字段在库表中有落点 | [需求规格说明书第 7 节](requirements.md) 与本文第 3 节对照 | 已核对 |
