# 答辩材料（陈述稿 · 演示脚本 · AI 使用说明 · 质询准备）

| 项 | 内容 |
| --- | --- |
| 项目 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 作者 / 学号 | 张兴利 / 24110741080 |
| 题目编号 | 以抽题记录为准（答辩开场前核对） |
| 仓库版本 | 标签 `v1.2`（含第一、二次平台评语整改；首次提交基线 `v1.0`，`https://github.com/ahead234/javaee-cd-2026-24110741080-zhangxingli`） |
| 对应考核大纲 | 表 4 答辩流程（10 分钟：陈述 3 分钟 + 演示 2 分 20 秒 + 质询 4 分钟）、表 5 评分项 |

## 0. 答辩资格材料自查

| 要求 | 仓库落点 | 自查 |
| --- | --- | --- |
| 完成仓库 `v1.0` 标签发布且必备文件齐全 | 标签 `v1.0`；必备文件见下表 | ☐ 答辩前确认 |
| 提交答辩 PPT、演示脚本与 AI 使用说明 | 本文件第 2、4、5 节（PPT 另按本文件提纲制作） | ☐ 答辩前确认 |
| 必备文档：需求、架构、数据库、接口、测试、AI 日志、部署 | `README.md`、`DEPLOY.md`、`docs/requirements.md`、`docs/development-spec.md`、`docs/database-design.md`、`docs/routes.md`、`docs/test-report.md`、`AI_LOG.md`、`docs/iteration-log.md`、`docs/ai-review.md`、`docs/final-audit.md`、`docs/known-limitations.md` | 齐全 |
| 通过材料完整性核查 | 缺项最迟答辩前一日补齐 | ☐ 答辩前确认 |

## 1. 时间分配（按考核大纲表 4）

| 时段 | 时长 | 环节 | 我要做的事 |
| --- | --- | --- | --- |
| 0:00 — 0:40 | 40 秒 | 身份核验与开场 | 出示证件，报学号、姓名、题目编号，核对抽题记录 |
| 0:40 — 3:40 | 3 分钟 | 设计陈述 | 业务背景与需求要点 → 总体架构与关键技术决策 → AI 使用说明（第 2 节逐字稿） |
| 3:40 — 6:00 | 2 分 20 秒 | 系统演示 | 走通一条主流程 + 现场执行评委指定操作至少一项（第 4 节脚本） |
| 6:00 — 10:00 | 4 分钟 | 质询与应答 | 评委不少于 3 问：需求来源、架构取舍、关键实现、测试结论、AI 使用（第 6 节准备） |

> 时间控制：陈述稿约 750 字（中文正常语速约 240 字/分钟）；演示按第 4 节步骤，**宁可少点一次页面也要在 6:00 前进入质询**，剩余内容留作评委追问时展示。

## 2. 设计陈述逐字稿（3 分钟）

> 按段落计时练习；只记要点，不照读（考核大纲将“照读 AI 生成的答辩问答脚本、无法回应追问”判定为违规）。

**[0:40 — 1:20 业务背景与需求要点]**

老师好，我是张兴利，学号 24110741080，题目是雾灯剧场剧本杀场次管理与预约系统。这是一个单门店的 B/S 管理系统：后台管剧本、房间、场次、预约接待和评价审核，前台让玩家浏览剧本、选场次、下单、改期和评价。选择这个题目是因为单店日常最容易出三类问题：同一房间同一时段重复排期、预约人数超过余位、玩家改期后名额账实不符。需求上我把边界定在单门店、不接支付和通知、允许拼场但不做自动成团；角色分游客、玩家、店员、店长、管理员和只读用户六类，权限矩阵在 `docs/requirements.md` 第 2 节。

**[1:20 — 2:40 总体架构与关键技术决策]**

技术基线按课程要求固定为 Java EE 8、Struts 2.5、JSP、JDBC、MySQL 8、Tomcat 9。请求链路是过滤器做编码和安全头，Struts 拦截器栈做登录、角色和 CSRF 校验，Action 只做参数绑定和转发，业务规则、归属校验和事务都在 Service，DAO 全部用 `PreparedStatement`，JSP 放在 `WEB-INF` 下不能直接访问。三个关键决策说明一下：第一，余位没有用缓存，`play_session.booked_count` 是唯一事实来源，下单时用 `SELECT ... FOR UPDATE` 锁场次行，预约、余位和操作日志在同一个事务里提交，库侧还有 `0 <= booked_count <= capacity` 的 CHECK 兜底；第二，改期要在同一事务里把原场次减 N、目标场次加 N，任一步失败整体回滚；第三，同一用户同一场次只能有一笔有效预约，用生成列 `active_user_session` 加唯一索引实现，服务层再查一次是为了给出可读提示。安全上密码用 BCrypt，登录失败按账号加 IP 限流，写操作全部 POST 带 CSRF Token，越权和角色校验都在服务端。

**[2:40 — 3:40 AI 使用说明与收尾]**

AI 使用方面：我用了 CodeBuddy 编程助手辅助生成样板代码、解释报错和列举测试边界，全部记录在 `AI_LOG.md`。流程是四段：先声明技术基线，AI 输出原样留档到 `docs/ai-draft/`，我逐行审查并修改后写入 `docs/ai-review.md`，最后在本机编译、跑单测或页面实测验证。AI 的结论不直接采用，比如它给改期建议“名额不用动”，这是错的，我改成两侧同事务增减；它生成的代码用了 `jakarta.*`，和 Tomcat 9 冲突，我全部改回 `javax.*` 并检索确认为零。所有进入源码的代码都经过人工修改和验证，我能逐行解释。文档、测试和部署说明都在仓库里，下面开始演示。

## 3. 演示前准备

### 3.1 环境与检查命令

```bash
# 1) 启动独立 Tomcat 9 实例（路径按本机环境；示例端口 18080）
$CATALINA_BASE/bin/startup.bat        # 或 startup.sh

# 2) 一键验证（五项：/health 200、status=UP、database=UP、/login 200、静态资源 200）
bash deploy/verify.sh http://127.0.0.1:18080/script-booking-system
# Windows 也可：powershell -ExecutionPolicy Bypass -File deploy\verify.ps1 -BaseUrl http://127.0.0.1:18080/script-booking-system
```

### 3.2 演示账号（口令统一 `123456`，仅教学环境）

| 账号 | 角色 | 演示用途 |
| --- | --- | --- |
| `player` | PLAYER（林小舟） | 前台预约、改期、评价；已有预约 id=1（场次 id=1，2 人） |
| `player2` | PLAYER（陈默） | 用于验证越权：改 URL 访问他人预约被拒 |
| `manager` | MANAGER | 报表、房间、场次、评价审核 |
| `staff` | STAFF | 预约接待：到店 / 完成 / 未到店 |
| `admin` | ADMIN | 用户列表与日志 |
| `viewer` | VIEWER | 只读后台 |
| `disabled` | DISABLED | 验证禁用账号无法登录 |

### 3.3 演示数据准备（重要）

`sql/seed.sql` 中的场次日期是固定日期（2026-11-01 ～ 11-05）。若答辩当天该日期已过去，`/sessions` 与下单会因“未开演”条件看不到可约场次。演示前在 MySQL 执行以下脚本把演示场次调整到未来，并补一个同剧本改期目标场次（可先执行 `SELECT NOW()` 确认）：

```sql
USE script_booking;

-- 1) 场次 1（剧本 1 / 沉浸一号房 / 已约 4 人）：调整到明天，用于预约与取消演示
UPDATE play_session
   SET start_time = DATE_ADD(NOW(), INTERVAL 1 DAY),
       end_time   = DATE_ADD(DATE_ADD(NOW(), INTERVAL 1 DAY), INTERVAL 4 HOUR)
 WHERE id = 1;

-- 2) 场次 2（剧本 2 / 推理二号房 / 已约 3 人）：调整到后天，保持不同房间不冲突
UPDATE play_session
   SET start_time = DATE_ADD(NOW(), INTERVAL 2 DAY),
       end_time   = DATE_ADD(DATE_ADD(NOW(), INTERVAL 2 DAY), INTERVAL 3 HOUR)
 WHERE id = 2;

-- 3) 为剧本 1 增加一个可改期目标场次（推理二号房、3 天后，与场次 2 不重叠）
INSERT INTO play_session
  (session_code, script_id, start_time, end_time, capacity, booked_count,
   room_name, dm_name, unit_price, status, remark)
VALUES
  ('SS-DEMO-RS', 1,
   DATE_ADD(NOW(), INTERVAL 3 DAY),
   DATE_ADD(DATE_ADD(NOW(), INTERVAL 3 DAY), INTERVAL 4 HOUR),
   6, 0, '推理二号房', '阿远', 128.00, 'OPEN', '答辩改期演示用');
```

执行后按 `sql/check_booking_capacity.sql` 对账应返回空集。也可直接执行仓库中的 `sql/demo-screenshot-data.sql`：它会把 `seed.sql` 的 OPEN 场次按当前日期平移到未来、追加 7 间房（共 12 间，便于演示房间分页）并追加同剧本改期目标场次（编号按日期生成，如 `SS-20270108-01`），与 `docs/screenshots/` 的截图数据一致。也可在答辩现场用 `manager` 登录后台新建同剧本未来场次替代第 3 步（顺便展示排期校验，但耗时约 20 秒，建议提前准备）。

### 3.4 浏览器预置

- 标签页 1：登录页 `/login`；标签页 2：`/health`（展示 JSON）；标签页 3：仓库页面（GitHub 提交记录与 `AI_LOG.md`，用于回应 AI 使用质询）；标签页 4：`docs/ai-review.md`（可选）；
- 浏览器缩放 100%，关闭无关通知；预先登录 `manager` 一次再退出，确认会话与数据库可用；
- 如网络不稳定，提前录一段 2 分钟本地演示录屏作为回退（答辩时优先现场操作，录屏只在环境故障时说明情况后播放）。

## 4. 系统演示脚本（2 分 20 秒）

**主流程（一条闭环，约 95 秒）**：

| 步骤 | 操作 | 讲解要点 | 时间 |
| --- | --- | --- | --- |
| D1 | 打开 `/login`，用 `player / 123456` 登录 | 登录后轮换 Session ID；右上角显示角色 | 10s |
| D2 | 进入 `/sessions`（近期场次），点场次 1 详情 → 点“预约” | 余位实时来自 `booked_count`；仅 `OPEN` 且未开演可见 | 15s |
| D3 | 填 1 人、联系人、11 位手机号提交 | 成功跳到预约详情；提示已生成预约编号 | 15s |
| D4 | 进入“我的预约” → 打开该预约详情 → 点“改期”，选 `SS-DEMO-RS`（或演示数据脚本生成的 `SS-20270108-01`）提交 | 事务内原场次 −N、目标场次 +N；详情显示改期次数 = 1，改期入口消失（见 4.1 节截图 07～10） | 20s |
| D5 | 后台查看该场次余位变化（或直接看场次详情） | 两侧名额一致，可口头报数字（如原余位 2→3、目标 6→5） | 10s |
| D6 | 用 `manager` 登录 → `/admin/dashboard` | 指标卡与 ECharts 图表（本地脚本，无 CDN）；`/admin/api/stats` 提供 JSON | 15s |
| D7 | `/admin/bookings` 选一笔 `CONFIRMED` 预约，用 `staff` 登录点“到店” | 状态机 `CONFIRMED → CHECKED_IN`，同事务记日志 | 10s |
| D8 | 用 `player` 对 `COMPLETED` 预约提交评价 → `manager` 在 `/admin/reviews` 发布（填原因） | 仅已完成可评、一单一评、审核原因必填、公开只显示已发布 | 15s |

### 4.1 预约改期与状态转换演示证据（真实截图）

以下截图取自 2026-12-30 实际运行 `target/script-booking-system.war`（独立 Tomcat 9.0.122 + MySQL 演示库 + Chrome 159）的页面，原始文件与复现步骤见 [`docs/screenshots/README.md`](screenshots/README.md)。演示数据：`player`（林小舟）的预约 `BK202610290001`（id=1，2 人，原场次 `SS-20261101-01` / id=1），改期目标场次 `SS-20270108-01`（id=8）。

| 阶段 | 页面/操作 | 预期 | 实测结果 | 截图 |
| --- | --- | --- | --- | --- |
| 改期前 | `player` → 我的预约 → 预约详情 | 状态 `CONFIRMED`，有「申请改期」按钮，无改期记录；场次 `2027-01-05 14:00` | 与预期一致 | `screenshots/07-booking-before-reschedule.png` |
| 选择目标场次 | 详情点「申请改期」→ 候选列表 | 只列同剧本其他开放场次，显示剩余改期次数 1 次 | 仅 `SS-20270108-01`，剩余 6 位、剩余改期次数 1 次 | `screenshots/08-reschedule-form.png` |
| 提交改期 | 选中目标场次 → 确认改期（事务：原场次 −2、目标 +2、改预约、写日志） | 仍为 `CONFIRMED`；场次变为 `2027-01-08 19:00`；显示“已改期 1 次”；「申请改期」入口消失 | 提示“改期成功，新的场次与名额已生效”；`reschedule_count=1`、`session_id=8`；原场次 `booked_count 4→2`、目标 `0→2`；操作日志 `BOOKING_RESCHEDULE` 1 条 | `screenshots/09-booking-after-reschedule.png` |
| 二次改期 | 再次访问 `/bookings/reschedule?id=1` | 被拒绝，不产生第二次改期 | 跳回详情并提示“该预约当前不可改期：仅已确认、未改期且距开演 2 小时以上的预约可以改期”；数据库 `reschedule_count` 仍为 1 | `screenshots/10-reschedule-second-attempt.png` |
| 后台核对 | `manager` → 预约管理 → `BK202610290001` | 后台显示改期后的场次时间，状态 `CONFIRMED` | 列表显示 `2027-01-08 19:00`、`SS-20270108-01`；详情页可现场登记到店 | `screenshots/13-admin-bookings.png`、`screenshots/14-admin-booking-detail.png` |

**页面证据摘录**：

<img src="screenshots/07-booking-before-reschedule.png" alt="改期前：CONFIRMED，有申请改期入口" width="720">

<img src="screenshots/08-reschedule-form.png" alt="改期候选场次：仅同剧本 SS-20270108-01" width="720">

<img src="screenshots/09-booking-after-reschedule.png" alt="改期成功：场次变更、已改期 1 次、入口消失" width="720">

<img src="screenshots/10-reschedule-second-attempt.png" alt="二次改期被拦截提示" width="720">

**状态转换实测（staff 账号，预约 `BK202610300001` / id=3）**：

| 操作 | 转换 | 预期 | 实测结果 | 截图 |
| --- | --- | --- | --- | --- |
| 后台预约详情点「登记到店」 | `CONFIRMED → CHECKED_IN` | 状态变为 `CHECKED_IN`，提示“预约状态已更新”，写日志 `BOOKING_STATUS_CHECKED_IN`，`booked_count` 不变 | 与预期一致；日志记录“预约状态由CONFIRMED变更为CHECKED_IN” | `screenshots/15-booking-checked-in.png` |
| 再点「标记完成」（场次尚未结束） | `CHECKED_IN → COMPLETED` 被拒 | 不允许提前完成，提示“场次结束前不能标记完成”，状态保持 `CHECKED_IN` | 与预期一致；跳回列表并提示“场次结束前不能标记完成” | `screenshots/16-booking-complete-rejected.png` |

### 4.2 预约状态机与改期测试用例（预期结果）

**A. 状态转换用例**（实现见 `BookingService#changeStatus` / `cancelByPlayer` / `SessionService#cancel`；`*` 为已在本机实测项）

| 编号 | 起始状态 | 触发操作 / 条件 | 预期目标状态 | 预期结果与守卫 | 验证方式 |
| --- | --- | --- | --- | --- | --- |
| ST-01* | `CONFIRMED` | staff 后台「登记到店」（任意时间） | `CHECKED_IN` | 成功；写日志 `BOOKING_STATUS_CHECKED_IN`；名额不变 | 页面实测（截图 15） |
| ST-02* | `CHECKED_IN` | staff 后台「标记完成」，当前时间 < 场次结束时间 | 保持 `CHECKED_IN` | 拒绝，提示“场次结束前不能标记完成”，不写状态变更 | 页面实测（截图 16） |
| ST-03 | `CHECKED_IN` | staff 后台「标记完成」，当前时间 ≥ 场次结束时间 | `COMPLETED` | 成功；`booked_count -= party_size`；写日志 `BOOKING_STATUS_COMPLETED`；之后玩家可评价（一单一评） | 代码核对 + 答辩现场（将场次时间调到过去后演示） |
| ST-04 | `CONFIRMED` | staff 后台「标记未到店」，当前时间 < 场次开始时间 | 保持 `CONFIRMED` | 拒绝，提示“场次开始前不能标记未到店” | 代码核对 + 页面直测（预约 4 为 CONFIRMED 且场次在未来） |
| ST-05 | `CONFIRMED` | staff 后台「标记未到店」，当前时间 ≥ 场次开始时间 | `NO_SHOW` | 成功；`booked_count -= party_size`；写日志 `BOOKING_STATUS_NO_SHOW` | 代码核对 |
| ST-06 | `CONFIRMED` | 玩家本人「取消预约」，场次未开始 | `CANCELLED_BY_PLAYER` | 成功；`booked_count -= party_size`；写日志 `BOOKING_CANCEL_PLAYER`；已有评价入口不可用 | 代码核对 + 页面操作（另建测试预约） |
| ST-07 | `CHECKED_IN` / `COMPLETED` / `NO_SHOW` / `CANCELLED_*` | 玩家「取消预约」或 staff「到店」等 | 保持原状态 | 拒绝：“当前预约状态不允许取消” / “仅已确认预约可以登记到店” / “仅已到店预约可以完成” | 代码核对（`BookingService` 状态判断 + 条件 UPDATE） |
| ST-08 | 任意非 `CONFIRMED` 状态（如已取消） | 取消场次（`SessionService#cancel`） | `CANCELLED_BY_STORE` | 仅影响该场次下 `CONFIRMED` 的预约；`booked_count` 清零；写日志并逐单提示 | 代码核对 + 事务内 `cancelActiveBySession` |
| ST-09 | `COMPLETED` | 玩家提交评价（未评价过） | 预约不变，生成 `PENDING` 评价 | 仅已完成可评；`booking_id` 唯一（`uk_review_booking`）保证一单一评；评分 1–5 | 代码核对 + 数据库唯一约束 |
| ST-10 | 同一用户同一场次 | 已有 `CONFIRMED`/`CHECKED_IN` 时再次预约 | 保持原预约 | 拒绝“您已预约过该场次”；生成列 `active_user_session` + `uk_booking_active` 兜底 | 代码核对 + 唯一索引 |

**B. 改期转换用例**（实现见 `BookingService#reschedule`；`*` 为已在本机实测项）

| 编号 | 前置条件 | 操作 | 预期结果 | 验证方式 |
| --- | --- | --- | --- | --- |
| RS-01* | 本人、`CONFIRMED`、`reschedule_count=0`、距开演 > 2h | 改到同剧本 `SS-20270108-01` | 成功；仍 `CONFIRMED`；`session_id 1→8`、`reschedule_count 0→1`；原场次 `booked_count 4→2`、目标 `0→2`（同事务） | 页面实测（截图 08/09）+ 数据库核对 + 日志 `BOOKING_RESCHEDULE` |
| RS-02* | 同 RS-01，已改期 1 次 | 再次访问改期页 | 详情页不再显示入口；直接访问被拒，提示“该预约当前不可改期：仅已确认、未改期且距开演 2 小时以上的预约可以改期”；`reschedule_count` 仍为 1 | 页面实测（截图 10） |
| RS-03 | `status` 为 `CHECKED_IN` / `COMPLETED` / `CANCELLED_*` | 直接 POST `/bookings/reschedule` | 拒绝“仅已确认的预约可以改期”；状态与名额均不变 | 代码核对（Service 二次判定，不依赖前端） |
| RS-04 | 非本人预约（`player2` 用 `id=1`） | 直接访问/提交改期 | 拒绝“无权修改他人的预约”；Service 校验 `snapshot.getUserId() != userId` | 代码核对 + 现场指定操作 O1 |
| RS-05 | 距原场次开演 ≤ 2 小时（含已开演） | 提交改期 | 拒绝“开演前 2 小时内不可改期，如需调整请联系门店”；不改任何数据 | 代码核对（`startTime.minusHours(2)`） |
| RS-06 | 目标场次属于不同剧本 | 伪造 `targetSessionId` POST | 拒绝“只能在同剧本的不同场次之间改期” | 代码核对 |
| RS-07 | 目标场次非 `OPEN` / 已开演 / 剩余容量 < 本单人数 | 提交改期 | 分别拒绝“目标场次当前不可预约”/“目标场次仅剩 N 位，少于本单人数”；可改期列表对余位不足场次灰显 | 代码核对 + 页面灰显逻辑（`reschedule.jsp`） |
| RS-08 | 目标场次已有该用户的有效预约 | 提交改期 | 拒绝“您在目标场次已有有效预约”；并发下由 `active_user_session` 唯一键兜底并转为同样提示 | 代码核对（`activeExists` + `SQLIntegrityConstraintViolationException`） |
| RS-09 | 改期事务中任一步失败（如并发变更状态） | 提交改期 | 整体回滚：原场次名额不释放、目标名额不占用、预约不变；提示“预约状态已变化，请刷新后重试”或“改期失败，请稍后重试” | 代码核对（`setAutoCommit(false)` + `rollback` + 条件 UPDATE） |
| RS-10 | 两笔反向改期并发 | 同时互改 | 按场次 id 升序 `FOR UPDATE` 加锁，避免死锁；最多一笔成功，另一笔按规则拒绝或回滚 | 代码核对（`Math.min` / `Math.max` 锁序） |

**评委指定操作预案（按大纲“现场执行评委指定操作至少一项”，任选其一二演示）**：

| 编号 | 评委可能指定 | 操作方式 | 预期结果（可口头解释落点） |
| --- | --- | --- | --- |
| O1 | 越权访问他人预约 | `player2` 登录后直接访问 `/bookings/detail?id=1` 或提交改期 | 服务端校验归属，提示无权 / 拒绝；`BookingService#reschedule`、`BookingAction#detail` |
| O2 | 玩家访问后台 | `player` 登录访问 `/admin/dashboard` | 403 页面；`AuthInterceptor` + `playerStack` |
| O3 | 非法参数 | 访问 `/scripts/detail?id=abc`；提交人数 `-1` 或 99 | 400 / 表单提示，不落库；`BaseAction.requiredLong`、`Validators`、CHECK |
| O4 | 无 CSRF 的 POST | 用 curl 不带 `csrfToken` 直接 POST `/bookings/cancel` | 被拦截；`AuthInterceptor` 恒定时间比较 |
| O5 | 房间容量越界 | 后台新增房间容量填 40 | 回显“房间容量必须在2到30之间”；`RoomService.validate` + `ck_room_capacity` |
| O6 | 检修房间排期 | 把某房间转检修，再新建场次选它 | 提示“当前为检修状态，不能安排场次”；`SessionService#save` |
| O7 | 有排期房间停用 | 对 R03（有未结束排期）转停用 | 提示“还有 N 场未结束的排期…”；`RoomService#ensureNoUnfinishedSession` |
| O8 | 场次取消联动 | 取消仍有有效预约的场次 | 关联预约变 `CANCELLED_BY_STORE`，容量清零；`SessionService#cancel` |
| O9 | 容量对账 | 执行 `sql/check_booking_capacity.sql` | 返回空集（如已准备）；说明对账字段来源 |
| O10 | 健康检查 | 浏览器打开 `/health`，或停 MySQL 后再访问 | 200 `status=UP`、`database=UP`；异常时 503、`database=DOWN` |
| O11 | 查看数据库约束 | 展示 `schema.sql` 中 `active_user_session` 生成列与 `uk_booking_active` | 解释条件唯一预约由数据库兜底 |
| O12 | 查看仓库过程 | 打开 GitHub 提交记录、`AI_LOG.md`、`docs/ai-draft/` | 提交按周分布、AI 初稿与最终代码对照 |

## 5. AI 使用说明（口头 30 秒版 + 备查）

**口头版（约 30 秒，可在陈述或质询时使用）**：

> 我使用了 CodeBuddy 编程助手（模型 DeepSeek-V4.1-Flash）辅助开发，主要让它写样板代码、解释报错、列举测试边界，没有让它整包生成项目。每次使用都先在 prompt 里声明 Java EE 8 基线，输出原样留档在 `docs/ai-draft/`，我逐行审查后把采纳、修改、拒绝的理由记到 `docs/ai-review.md` 和 `AI_LOG.md`，最后用编译、单测或页面实测验证。比如改期功能它最初说名额不用动，我拒绝并改成两侧同事务增减；它生成过 `jakarta.*` 包名和 JSTL 3.0 的 URI，我全部改回 `javax.*` 并检索确认零命中。进源码的每一行我都能解释。

**备查要点**：

| 问题 | 回答依据 |
| --- | --- |
| 用了什么工具、模型 | CodeBuddy 内置编程助手，DeepSeek-V4.1-Flash；`AI_LOG.md` 信息表 |
| 使用范围 | 样板代码（DAO 映射、JSP 表单骨架）、报错解释、SQL/DDL 草稿、测试边界枚举；**不交给 AI 决定**：版本与依赖选型、事务与并发控制、权限与归属校验、是否采纳 |
| 用了多少次 | `AI_LOG.md` 第 2 节逐条记录 15 条（含 prompt 摘要、输出要点、处置、证据） |
| 发现了哪些问题 | 8 项基线/设计冲突（`AI_LOG.md` 第 3 节）：`jakarta.*`、JSTL 3.0 URI、JSP scriptlet 取数、房间改名级联更新、SQL 拼串、改期名额不动、归属校验缺失、Spring Boot 3/Actuator 建议；另有人工修改对照表（第 4 节） |
| 怎么证明不是代做 | ① 原始 AI 初稿与最终代码差异可逐行对照（`docs/ai-draft/` vs `src/`）；② 每项修改有理由和验证记录（`docs/ai-review.md`）；③ 页面实测与单测可现场复跑；④ 可现场解释任意类的方法与调用链 |
| 未内化的部分 | 无照读稿；本文件为要点提纲，答辩前已按仓库代码练习并用自己话复述 |

## 6. 质询应答准备（按大纲五类）

### 6.1 需求来源

| 可能的问题 | 应答要点 | 可展示证据 |
| --- | --- | --- |
| 为什么选这个题目？解决什么问题？ | 单店剧本杀排期与预约；三类痛点：重复排期、超卖、改期账实不符 | 需求 1.1 背景、1.2 目标 |
| 边界怎么定的？为什么不做支付/短信/多门店？ | 课程周期内先保证核心业务闭环与规则正确；支付/通知涉及外部依赖与合规，多门店需要租户隔离，均列入不做项 | 需求第 8 节 7 条 |
| 改期为什么要求开演前 2 小时、只能一次？ | 门店需要留出备场与拼场时间；限制一次避免反复占位；规则写在 `BookingService#reschedule` 并在页面候选列表与 POST 两端都校验 | 需求 FR-14、`isReschedulable` |
| 为什么允许拼场但不做自动成团？ | 单店以人工确认开本更符合实际；自动成团/解散需要定时任务与通知，超出本期范围，列入不做项与已知限制 | 需求 5.3 拼场规则、已知限制第 3 条 |
| 需求怎么保证和实现一致？ | 需求追踪矩阵 FR → 文件 → 验证方式；架构文档第 8 节一致性核对表 | `docs/requirements.md` 第 10 节 |

### 6.2 架构取舍

| 可能的问题 | 应答要点 | 可展示证据 |
| --- | --- | --- |
| 为什么用 Struts 2 而不是 Spring MVC / Spring Boot？ | 课程基线 Java EE 8 + Tomcat 9；Struts 2 的 Action 映射与拦截器栈能集中做权限/CSRF，比手写 Servlet 少样板；Spring Boot 3 已用 `jakarta.*`，违反基线；权衡写在架构文档第 4 节 | `docs/development-spec.md` 第 4 节 #1/#5 |
| 为什么用原生 JDBC 不用 MyBatis/JPA？ | 需要精确控制行锁与事务（`SELECT ... FOR UPDATE`、条件更新、生成列唯一），手写 SQL 每条可解释；ORM 隐式 SQL 不利于并发正确性与课程目标 | 架构文档 #3；`BookingService#create` |
| `booked_count` 是冗余字段，为什么保留？如何保证一致？ | 余位高频读取与并发下单需要单行原子更新；所有写路径同事务更新 + CHECK 兜底 + 对账脚本；取舍写在数据库文档 4.2 | `docs/database-design.md` 4.2、第 6 节 |
| 为什么登录限流放内存？多实例怎么办？ | 单实例教学部署，内存计数零依赖且锁定期不查库；多实例按实例独立，已在已知限制声明，生产可换 Redis 或网关限流 | `util/LoginThrottle`、已知限制第 9 条 |
| 新增一类业务要改多少处？ | 以主题管理为例约 10 处：SQL 1、model/dao/service/action 4、`struts.xml` 1、JSP 2～3、导航片段 1、文档；认证/授权/CSRF/分页/日志等横切复用，不用改 | 架构文档第 6 节 |
| 分层有没有跨层调用？ | 前台目录只读查询由 Action 调 DAO（无规则/事务，已在架构文档说明）；写操作全部经 Service；DAO 不控制事务；JSP 不含 SQL | 架构文档 2.1、6 |

### 6.3 关键实现

| 可能的问题 | 应答要点 | 可展示证据 |
| --- | --- | --- |
| 两个请求同时抢最后一位怎么办？ | 事务内 `SELECT ... FOR UPDATE` 锁场次行，串行化复查余位；`booked_count` 条件更新 + CHECK；同一用户同场次由生成列唯一索引兜底 | `BookingService#create`、`SessionDao.findById(..., forUpdate=true)`、`schema.sql` |
| 改期怎么防止名额不一致？ | 同一事务：锁原场次与目标场次 → 校验 6 条规则 → 原场次 −N、目标 +N → 改挂预约并记 `original_session_id`/`reschedule_count` → 写日志；异常整体回滚 | `BookingService#reschedule`；实测原场次 2→0、目标 0→2 |
| 怎么防越权（水平/垂直）？ | 水平：Service 强制传当前用户 ID 校验归属（他人 `id` 被拒）；垂直：`struts.xml` 拦截栈按路由角色 + 403；前端隐藏按钮不作为依据 | `AuthInterceptor`、`BookingService`、`ReviewService` |
| CSRF 怎么做的？ | 登录后 Session 存 256 位随机 Token；所有写操作 POST 且拦截器恒定时间比较；GET 不产生写副作用 | `AuthInterceptor`、`BaseAction.isPost()` |
| 密码和会话安全？ | BCrypt cost 10；登录成功 `changeSessionId()`；注销 `invalidate()`；HttpOnly；30 分钟超时 | `AuthService`、`web.xml` |
| `/health` 为什么绕过 Struts？ | `struts.action.extension` 含空扩展名，`/health` 会被当 action 导致 404；在 `struts.xml` 配 `struts.action.excludePattern=/health.*`，`HealthServlet` 检查进程与数据库 | `struts.xml` 常量、`HealthServlet` |
| 封面怎么上传？有什么风险？ | 单文件 ≤ 2MB，仅 jpg/png/webp/gif/svg，服务端随机重命名存 `/uploads/covers/`，访问需登录；重部署丢失是已知限制并给了规避方式 | `AdminScriptAction#saveCover`、`SecurityFilter`、已知限制 7 |
| 条件唯一预约怎么实现的？ | 生成列 `active_user_session`：有效状态拼接 `userId:sessionId`，否则 NULL；唯一索引允许多个 NULL；服务层再查一次给提示 | `schema.sql` |
| 数据库时间/金额怎么处理？ | 时区统一 `Asia/Shanghai`；金额 `DECIMAL(10,2)` 不用浮点；时间条件在 Service 用 `LocalDateTime` 比较 | 架构文档 5.6、`schema.sql` |

### 6.4 测试结论

| 可能的问题 | 应答要点 | 可展示证据 |
| --- | --- | --- |
| 测试做了什么？ | 20 个 JUnit 5 单测（校验、注册、限流、回跳）、JDK 8 构建与字节码核对、基线检索、独立 Tomcat 干净克隆七步部署、`verify.sh` 五项、房间 5 场景、改期 7 条规则页面实测 + 数据库核对 | `docs/test-report.md` 第 3 ～ 10 节 |
| 哪些没测？为什么？ | 容器路线未实跑（WSL 禁用）；双会话并发压测与 `check_booking_capacity.sql` 输出未记录（答辩前补）；注册页 R-01 ～ R-19 交互用例未逐条留痕；如实列在第 12 节，不计为通过 | `docs/test-report.md` 第 12 节 |
| 并发/最后一位怎么验证的？ | 目前是代码级保证（行锁 + CHECK + 唯一索引）和改期两侧实测；未做自动化压测，如实说明，答辩前按验收步骤手工执行并补记录 | TC-DAT-05、第 12 节 |
| 搭档部署说明什么？ | 另一台机器（Windows 11 + JDK 11 + Tomcat 9）只凭仓库文档与脚本部署成功、`verify.sh` 五项全过，证明 `DEPLOY.md` 可复现 | `README.md` 配对部署表、`docs/pair-deploy-handoff.md` |
| 有没有测出过缺陷？ | 有 10 条记录，如 seed 哈希与文档口令不一致、`/health` 404、登录无限流、回跳丢失、README 错位；均已修复并留痕 | `docs/test-report.md` 第 11 节 |

### 6.5 AI 使用

| 可能的问题 | 应答要点 |
| --- | --- |
| 哪些是 AI 做的，哪些是你做的？ | AI 做草稿与样板，我定方案、审代码、改错误、验证；没有被采纳的 AI 输出直接进 `src/`，初稿全部在 `docs/ai-draft/` |
| AI 出过错吗？举一个具体例子 | ① 改期说“名额不用动”→ 拒绝，改为两侧名额同事务增减；② 用 `jakarta.*` + JSTL 3.0 URI → 改回 `javax.*` 与 JSTL 1.2；③ 房间改名建议级联更新历史场次 → 拒绝，改编号名称只读；④ SQL 拼串 → 改 `PreparedStatement` |
| 怎么证明 AI_LOG 和实际提交对得上？ | 按提交时间与 `docs/ai-review.md` 留痕对照：`c9c2eb8`（房间 AI 审查）、`2b2e1d2`（改期 AI 审查）、`f19e052`、`e434719` 等，AI_LOG 所列文件均在仓库可查 |
| 现场解释一段代码 | 准备讲 `BookingService#reschedule` 或 `validate` 的调用链：Action 参数 → Service 校验/事务 → DAO `PreparedStatement` → 影响行数判断 → 日志；可打开文件逐行讲 |
| 如果现在让你改一条规则呢？ | 以“改期截止时间从 2 小时改成 4 小时”为例：改 `BookingService` 中的截止时间判断与页面提示（`views/booking/reschedule.jsp`），再到单测或页面复验；规则集中在 Service，改动面小 |

## 7. 现场可能被核对的命令与文件

| 评委可能要求 | 命令 / 位置 |
| --- | --- |
| 看提交过程与分支 | `git log --oneline --graph --decorate`（`main` 分支：首次提交 34 次按周推进，第一次评语整改 8 个提交经 PR #2 合入，第二次评语整改经 `fix/review-round2` 分支合入）；标签 `v1.0`（首次提交）、`v1.1`（第一次评语整改）、`v1.2`（第二次评语整改） |
| 看演示截图 | 打开 `docs/screenshots/`，或看 [`docs/screenshots/README.md`](screenshots/README.md) 的环境与复现说明 |
| 看标签 | `git tag -n` → `v1.0`、`v1.1`、`v1.2` |
| 看 AI 初稿与最终代码差异 | 打开 `docs/ai-draft/RoomDao.draft.java`、`BookingReschedule.draft.java` 与 `dao/RoomDao.java`、`service/BookingService.java` 对照 |
| 看权限配置 | `src/main/resources/struts.xml` 拦截栈与各 `<action>` |
| 看数据库约束 | `sql/schema.sql` 的 `active_user_session`、CHECK、索引 |
| 现场跑单测 | `mvn -B clean test` → `Tests run: 20, Failures: 0` |
| 现场验证部署 | `bash deploy/verify.sh <baseUrl>` → 结果: 全部通过 |
| 看需求到实现的对应 | `docs/requirements.md` 第 10 节追踪矩阵、`docs/development-spec.md` 第 8 节 |
| 看测试与缺陷 | `docs/test-report.md` 第 3、11、12 节 |

## 8. 答辩前检查清单

- [ ] 执行 `mvn -B clean test`，确认 20 个单测全绿
- [ ] `sql/seed.sql` 已导入，演示场次已调整到未来（第 3.3 节 SQL 已执行），并执行 `check_booking_capacity.sql` 返回空集
- [ ] 独立 Tomcat 9 实例启动，`verify.sh` 结果“全部通过”、退出码 0
- [ ] 演练主流程 D1 ～ D8 一遍，确认每一步页面与数据库状态
- [ ] 演练至少 2 项评委指定操作（建议 O1 越权、O3 非法参数、O5 房间容量）
- [ ] 计时练习陈述稿 3 分钟、演示 2 分 20 秒
- [ ] 仓库已打 `v1.0`、`v1.1`、`v1.2` 标签并推送；README 首屏文档索引可点开；`docs/screenshots/` 截图可打开
- [ ] 浏览器标签页、账号口令、录屏回退已准备
- [ ] 关闭无关应用与通知，检查网络与麦克风

## 9. 边界与诚信声明

1. 本文件为答辩准备提纲，**不照读**；所有回答以仓库代码、命令输出与实测结果为准，能现场演示、能打开文件核对。
2. 遇到不确定的问题，不用猜测性结论回答；说明“这一点我需要按代码/数据库再核对”，并当场打开对应文件或命令确认。
3. 测试未执行项（容器路线、并发压测、对账脚本输出、注册页逐条交互）在答辩中如实说明，不把未测说成已测。
4. 不使用他人代做内容；AI 的使用范围、审查过程与修改记录均已在 `AI_LOG.md` 与 `docs/ai-review.md` 留痕，接受与提交记录的比对核查。
