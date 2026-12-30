# 文档评审与整改台账

| 项 | 内容 |
| --- | --- |
| 项目 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 作者 / 学号 | 张兴利 / 24110741080 |
| 文档版本 | V1.0（2026-12-28） |
| 用途 | 对应考核大纲“需求与设计文档迭代（三次评审）”“中期检查（第 6 周、第 10 周）”“整改台账与闭环率” |

> **说明**：本台账依据仓库真实提交记录（2026-11-03 ～ 2026-12-01 共 27 次提交）、`docs/ai-review.md`、`docs/final-audit.md` 及各版本文档整理，属自查式评审与整改留痕；平台评审的评语与得分以平台记录为准。若收到新的评审意见，在本表追加行并给出整改落点与验证方式，不覆盖、不改写已有结论。

## 1. 评审轮次总览

| 轮次 | 时间 | 阶段 / 节点 | 评审对象与版本 | 发现问题 | 已闭环 | 转入后续处理 |
| --- | --- | --- | --- | :-: | :-: | :-: |
| 第一轮（初评） | 2026-11-03 ～ 2026-11-25 | 立项～实验三/四：需求 v0.1（边界与角色） | 需求与分层设计初稿、项目骨架、数据库初版 | 5 | 5 | 0 |
| 第二轮（复评） | 2026-11-25 ～ 2026-11-26 | 实验四、实验五：需求 v0.2（异常流程与验收标准） | 需求 v0.2、房间模块、改期设计、架构复评（与代码一致性） | 6 | 6 | 0 |
| 第三轮（终评） | 2026-11-28 ～ 2026-12-28 | 实验七、八与交付自查；2026-12-28 按考核大纲对标 | 需求/架构/数据库/接口/测试/AI_LOG/答辩材料全套文档 | 14 | 12 | 2 |
| **合计** | — | — | — | **25** | **23** | **2** |

闭环率：**23 / 25 = 92%**（2 项为环境受限或需后续迭代，见第 5 节，不是文档漏项）。

## 2. 第一轮评审（初评）：需求 v0.1 的边界与角色

**评审重点**（对应大纲）：需求 v0.1 是否界定了边界与角色；分层是否落地。

| 编号 | 发现问题 | 整改措施（文件 / 方法） | 状态 | 证据 |
| --- | --- | --- | --- | --- |
| R1-01 | 需求没有界定系统范围，未说明单门店、不接支付/短信/多门店等“不做项” | `docs/requirements.md` 新增 1.3 范围、第 8 节范围边界与不做项（7 条） | 已闭环 | 需求文档 V1.1；提交 `a410087` 起 |
| R1-02 | 角色只有“玩家/管理员”两类，权限边界不清 | 需求 2.1 角色定义（游客/PLAYER/VIEWER/STAFF/MANAGER/ADMIN）、2.2 权限矩阵；`sys_role` 枚举与 `struts.xml` 拦截栈对应 | 已闭环 | `sql/schema.sql`、`struts.xml`、需求 2.2 |
| R1-03 | 视图层直接取数、登录判断分散，分层职责混杂（实验三遗留） | `b0746c6`：场次查询参数对象化（`dao/SessionQuery`）、统一登录判断、新增 `filter/AccessLogFilter`；后续页面只消费 Action 提供的数据 | 已闭环 | 提交 `b0746c6`；`docs/ai-review.md` 冲突 #3 |
| R1-04 | `play_session.room_name` 为自由文本，房间无档案、无容量与可用状态 | 设计新增 `room` 表（容量 2–30 CHECK、状态机）与房间模块，`sql/upgrade-room.sql`、`RoomDao`、`RoomService`、`AdminRoomAction` | 已闭环 | 提交 `9be2581`、`e434719`、`7f38853` |
| R1-05 | 文档只罗列框架名，未给出选型依据 | 架构文档 V1.1 新增第 4 节“技术选型与取舍”：12 个决策点的备选方案、选择与放弃理由 | 已闭环 | `docs/development-spec.md` 第 4 节 |

## 3. 第二轮评审（复评）：需求 v0.2 的异常流程与验收标准

**评审重点**：需求 v0.2 是否补齐异常流程与验收标准；架构文档是否修正与代码不一致部分；AI 初稿审查结论。

| 编号 | 发现问题 | 整改措施（文件 / 方法） | 状态 | 证据 |
| --- | --- | --- | --- | --- |
| R2-01 | 房间改名会牵连历史场次；AI 建议 `UPDATE play_session SET room_name=?` 级联改写 | 拒绝级联更新；`RoomService#save` 编辑时强制保留原 `roomCode`/`roomName`；编辑页只读字段灰底；已知限制中说明文本引用取舍 | 已闭环 | `docs/ai-review.md` 冲突 #4；提交 `8e20902`、`e434719` |
| R2-02 | AI 初稿使用 `jakarta.servlet.*` 与 `jakarta.tags.core`（JSTL 3.0 URI），与 Tomcat 9 / JSTL 1.2 基线冲突 | 删除越界 import，JSP 改回 JSTL 1.2 URI；封装 `WebUtil.clientIp(javax.servlet.http.HttpServletRequest)`；源码 `grep jakarta` 为 0 | 已闭环 | `docs/ai-review.md` 冲突 #1/#2；`docs/final-audit.md` 检查项 7 |
| R2-03 | 预约改期初稿只改 `booking.session_id`，名额不动、无事务、无归属校验、字符串拼接 SQL | 重写 `BookingService#reschedule`：行锁 + 事务内原场次 −N / 目标场次 +N + 改挂场次 + 记录 `original_session_id`/`reschedule_count` + 审计日志；补齐 6 条服务端校验；`PreparedStatement` | 已闭环 | 提交 `f19e052`；`docs/ai-review.md` 审查 #1～#5、规则验证表 7 条 |
| R2-04 | 需求缺少异常流程与可检验的验收标准 | 需求 V1.1 新增第 9 节异常流程与边界场景（EX-01 ～ EX-17，每条含触发、预期、实现落点）、第 11 节验收标准（9 项） | 已闭环 | `docs/requirements.md` 第 9、11 节 |
| R2-05 | 排期保存未校验房间可用状态，检修房间仍可排期 | 提交 `7f38853` 增加房间状态校验；`SessionService#save` + `RoomService` 校验互相闭合 | 已闭环 | 提交 `7f38853`；`docs/ai-review.md` 运行验证表第 5 行 |
| R2-06 | 需求缺少与实现的双向追踪，评审时无法快速核对“哪条需求落在哪个类” | 需求新增第 10 节需求追踪矩阵（FR → 实现文件 → 验证方式）；架构文档新增第 8 节一致性核对表 | 已闭环 | `docs/requirements.md` 第 10 节；`docs/development-spec.md` 第 8 节 |

## 4. 第三轮评审（终评）：交付自查与考核大纲对标

**评审重点**：交付前仓库与文档一致性；考核大纲的文档完整性、选型依据、测试证据、AI 留痕与答辩材料。

| 编号 | 发现问题 | 整改措施（文件 / 方法） | 状态 | 证据 |
| --- | --- | --- | --- | --- |
| R3-01 | `README.md` 内容错位为部署手册，克隆后首屏看不到项目说明与启动方式 | 提交 `642dd32` 重写为项目首页，部署细节并入 `DEPLOY.md`（新增 4.1 / 5.1 / 10 节） | 已闭环 | `docs/final-audit.md` 问题 1 |
| R3-02 | 登录无失败限制，可无限试口令；BCrypt 慢哈希可被用于消耗 CPU | 新增 `util/LoginThrottle`：账号 + IP 10 分钟 5 次失败锁 5 分钟，锁定期不查库；锁定时刻写 `LOGIN_LOCKED` 审计；单测 5 条 | 已闭环 | 提交 `595346b`；`LoginThrottleTest` |
| R3-03 | 会话超时后从深链接进登录，成功后只落到角色首页 | `AuthInterceptor` 记录原目标，登录后优先回跳；`WebUtil.safeNext` 做站内白名单（拒绝 `//host`、绝对 URL、反斜杠、换行）；单测 5 条 | 已闭环 | 提交 `a87ff2c`；`WebUtilTest` |
| R3-04 | `/health` 被 Struts 空扩展名约定拦截返回 404 | `struts.xml` 配置 `struts.action.excludePattern=/health.*`；`HealthServlet` 输出 JSON；验证脚本可探活 | 已闭环 | 提交 `64fba8c`；`deploy/verify.sh` |
| R3-05 | 仓库跟踪了构建产物、崩溃日志与 IDE 配置 | 提交 `499a68e` 退出跟踪并补 `.gitignore` | 已闭环 | `docs/final-audit.md` 检查项 10 |
| R3-06 | 架构文档仍写早期 Servlet（`AuthServlet`/`BookingServlet` 等），与 Struts 2 代码不一致 | 重写 `docs/development-spec.md`：改为 Action → Service → DAO 分层、7 个拦截栈、`SecurityFilter`/`AccessLogFilter`、`/health` 排除规则；第 8 节列出修正的 4 类不一致 | 已闭环 | 本仓库文档修订提交；`docs/development-spec.md` 第 8 节 |
| R3-07 | 路由清单缺注册、房间、改期、报表 JSON、`/health` 等路由，且未说明异常与权限栈 | 重写 `docs/routes.md`：按 `struts.xml` 全量核对 38 个 Struts 映射 + 4 个非 Struts 入口，补接口编号、参数、权限、响应、异常、JSON 字段 | 已闭环 | 本仓库文档修订提交；`docs/routes.md` |
| R3-08 | 数据库文档缺 `room` 表及注册手机号/邮箱、改期字段，无索引与查询匹配分析 | 重写 `docs/database-design.md`：9 张表逐字段、范式与反范式取舍、索引与查询匹配、容量估算、升级脚本对照 | 已闭环 | 本仓库文档修订提交；`docs/database-design.md` |
| R3-09 | 已知限制列表过期（仍写无限流、无封面上传、无注册，与实现相反） | 重写 `docs/known-limitations.md`：删除已实现项，只保留真实的单实例、上传目录、容器未实跑等 12 条 | 已闭环 | 本仓库文档修订提交 |
| R3-10 | 测试报告停留在早期（3 个单测、端到端未执行），未反映 20 个单测与部署验证 | 重写 `docs/test-report.md` V2.0：20 个单测用例明细、构建/基线、部署与配对验证、功能/异常/权限/一致性用例、缺陷记录、未执行项如实标注 | 已闭环 | 本仓库文档修订提交；`docs/test-report.md` |
| R3-11 | 缺少正式需求规格说明书与 AI 使用日志在仓库首页的入口 | 新增 `docs/requirements.md`、`AI_LOG.md` 并在 `README.md` 增加 AI 使用声明与文档索引 | 已闭环 | 本仓库文档修订提交；`README.md` |
| R3-12 | 缺少答辩材料（陈述稿、演示脚本、AI 使用说明、质询准备），且无 `v1.0` 标签 | 新增 `docs/defense.md`；文档定稿后打 `v1.0` 标签 | 已闭环 | `docs/defense.md`；仓库标签 `v1.0` |
| R3-13 | 封面文件落在部署目录，重新部署会丢失 | 已在 `DEPLOY.md` 5.1 记录规避方式并列入 `docs/known-limitations.md`；根治需独立读取 Servlet | 转入后续 | `docs/known-limitations.md` 第 7 条 |
| R3-14 | 容器路线（`Dockerfile` / `docker-compose.yml`）未实跑 | 与代码相关的配置保留，文档明确标注“未实跑、备选路线”，正式路线为独立 Tomcat 实例 | 转入后续 | `docs/known-limitations.md` 第 12 条；`docs/test-report.md` TC-D-06 |

## 5. 中期检查记录（两条节点自查）

> 按大纲，中期检查在第 6 周与第 10 周各 5 分，包含“阶段目标完成度”与“问题定位与改进计划的可行性”。以下按仓库真实提交阶段整理，节点时间以教学安排为准。
>
> **演示截图存放路径**：`docs/screenshots/`（共 20 张，原图清单与复现步骤见 [`docs/screenshots/README.md`](screenshots/README.md)）。截图均为 2026-12-30 实际运行 `target/script-booking-system.war`（独立 Tomcat 9.0.122 + MySQL 9.0 演示库 + Chrome 159）得到，非设计稿或合成图；中期检查功能点与截图的对应关系见 5.3，房间分页控件测试用例见 5.4。

### 5.1 阶段一（第 6 周节点，对应 2026-11-03 ～ 2026-11-24 提交）

| 项 | 内容 |
| --- | --- |
| 阶段目标 | 完成选题、需求边界与角色、数据库初版、分层骨架；能本地构建、连接数据库并跑通登录与列表 |
| 完成度 | 已完成：项目骨架（`a410087`）、分层与查询对象化（`b0746c6`）、角色/权限矩阵与需求 v0.1、`schema.sql` 初版与 `seed.sql`；未完成：房间档案、改期、部署脚本（转入下一阶段） |
| 发现的问题 | ① 房间为自由文本，排期无法校验房间容量与检修状态；② 视图层存在 scriptlet 取数，分层不彻底；③ 需求未定义异常流程与验收标准 |
| 改进计划（具体到文件与方法） | ① 新增 `room` 表与 `model/Room`、`dao/RoomDao`、`service/RoomService`、`action/AdminRoomAction`；② `CatalogAction` 改为只传结果集，删除 JSP scriptlet，查询参数对象化到 `dao/SessionQuery`；③ 补 `BookingService#reschedule` 事务与 6 条规则；④ 在 `requirements.md` 增补异常流程（EX-01 ～ EX-17）与验收标准 |
| 落实证据 | 提交 `9be2581`、`e434719`、`f19e052`、`7f38853`、`b0746c6`；`docs/ai-review.md` 运行验证表 |

### 5.2 阶段二（第 10 周节点，对应 2026-11-25 ～ 2026-12-01 提交）

| 项 | 内容 |
| --- | --- |
| 阶段目标 | 完成预约改期闭环、房间与排期校验、评价审核、后台报表；具备可复现部署与健康检查；完成交付前自查 |
| 完成度 | 已完成：改期（`f19e052`）、房间与排期校验（`e434719`、`7f38853`）、部署手册与 `/health`（`9b9f1ab`、`64fba8c`）、配置外置（`2798e07`）、登录限流（`595346b`）、回跳白名单（`a87ff2c`）、交付审查（`1413a1c`）、配对部署闭环（`1598c53`） |
| 发现的问题 | ① 部署时 `/health` 被 Struts 拦截 404；② 登录无失败限制；③ 深链接回跳丢失；④ README 错位；⑤ 文档仍停留在 Servlet 阶段，与 Struts 代码不一致 |
| 改进计划（具体到文件与方法） | ① `struts.xml` 增加 `struts.action.excludePattern=/health.*`；② 新增 `util/LoginThrottle` 并接入 `AuthService#authenticate`，`LoginThrottleTest` 覆盖 5 个边界；③ `AuthInterceptor` 存回跳地址 + `WebUtil.safeNext` 白名单，`WebUtilTest` 覆盖 5 个用例；④ 重写 README（`642dd32`）；⑤ 2026-12-28 统一修订 `development-spec.md`、`routes.md`、`database-design.md`、`known-limitations.md`、`test-report.md` 并新增 `requirements.md`、`AI_LOG.md`、`defense.md`、本台账 |
| 落实证据 | 上述提交及本仓库文档修订提交；`docs/final-audit.md`、`docs/pair-deploy-handoff.md`、`docs/test-report.md` |

### 5.3 中期演示功能点与截图路径

| 演示功能点 | 页面 / 路由 | 截图文件（`docs/screenshots/`） | 检查点 |
| --- | --- | --- | --- |
| 登录入口与表单 | `/login` | `01-login.png` | 账号口令登录，统一入口 |
| 后台数据报表 | `/admin/dashboard` | `02-dashboard.png` | 指标卡 + 本地 ECharts 图表（无 CDN） |
| 房间列表分页（默认每页 10 条） | `/admin/rooms`、`/admin/rooms?page=2` | `03-rooms-page1.png`、`04-rooms-page2.png` | 12 条分 2 页；页码、总数、上一页/下一页状态正确 |
| 每页条数切换 | `/admin/rooms?pageSize=20` | `04b-rooms-page-size20.png` | 12 条一页显示，分页条隐藏，下拉回显 20 条 |
| 越界页码收敛（缺陷修复） | `/admin/rooms?page=99` | `04c-rooms-page-out-of-range.png` | 收敛到第 2 / 2 页并返回 2 行，不出现空列表 |
| 关键词筛选与空态 | `/admin/rooms?keyword=推理`、`?keyword=不存在的房间` | `05-rooms-filter.png`、`05b-rooms-empty.png` | 过滤结果 1 条不显示分页；无结果有空态提示 |
| 分页链接保持筛选与每页条数 | `/admin/rooms?keyword=房&pageSize=10` → 下一页 | `04d-rooms-keyword-page2.png` | URL 保留 `keyword` 与 `pageSize`，筛选框回显“房” |
| 玩家预约与改期 | `/my/bookings`、`/bookings/detail?id=1`、`/bookings/reschedule?id=1` | `06`、`07`、`08`、`09`、`10` | 改期前 CONFIRMED → 改期成功（已改期 1 次、入口消失）→ 二次改期被拦截 |
| 前台场次列表 | `/sessions` | `11-sessions.png` | 未来场次、余位展示 |
| 健康检查 | `/health` | `12-health.png` | `status=UP`、`database.status=UP` |
| 后台预约列表与详情 | `/admin/bookings`、`/admin/bookings/detail?id=1` | `13-admin-bookings.png`、`14-admin-booking-detail.png` | 显示改期后的场次；状态处理按钮按角色展示 |
| 现场状态转换 | `/admin/bookings/detail?id=3` | `15-booking-checked-in.png`、`16-booking-complete-rejected.png` | CONFIRMED → CHECKED_IN 成功；场次未结束点完成被拒 |

**代表截图**：

<img src="screenshots/03-rooms-page1.png" alt="房间列表第 1 页：12 条分 2 页，每页 10 条" width="700">

<img src="screenshots/04-rooms-page2.png" alt="房间列表第 2 页：2 条记录，页码 2/2" width="700">

<img src="screenshots/04c-rooms-page-out-of-range.png" alt="越界页码 page=99 收敛到第 2 页" width="700">

### 5.4 房间管理分页控件前端交互测试用例（PG-01 ～ PG-08）

对照实现：`dao/RoomDao.java#findPage`（count 后 `Page.clampPage` → `LIMIT ? OFFSET ?`）、`action/AdminRoomAction.java#list`（`pageSize` 白名单 10/20/50）、`views/admin/rooms.jsp`（关键词/状态/每页条数筛选栏）、`views/common/pagination.jspf`（上一页/下一页并保留 keyword/genre/status/date/pageSize）。测试环境同 5.3，数据为 `seed.sql` + `demo-screenshot-data.sql`（12 间房）。测试日期 2026-12-30。

| 编号 | 用例 | 输入 / 操作 | 预期结果 | 实测结果 | 截图 |
| --- | --- | --- | --- | --- | --- |
| PG-01 | 默认首页 | `GET /admin/rooms` | 第 1 页返回 10 行；分页文案“第 1 / 2 页 · 共 12 条”；上一页禁用、下一页可点 | 通过（10 行、文案一致） | `03-rooms-page1.png` |
| PG-02 | 翻到第 2 页 | 点击「下一页」或 `GET /admin/rooms?page=2` | 返回余下 2 行（R09 检修、R12 停用）；“第 2 / 2 页”；上一页可点、下一页禁用 | 通过（2 行、文案一致） | `04-rooms-page2.png` |
| PG-03 | 关键词筛选 | `GET /admin/rooms?keyword=推理` | 仅 1 行 R02《推理二号房》；结果不足一页时不渲染分页条 | 通过（1 行、无分页条） | `05-rooms-filter.png` |
| PG-04 | 筛选无结果 | `GET /admin/rooms?keyword=不存在的房间` | 显示空态“没有房间记录”；不报错、不显示分页条 | 通过（空态可见） | `05b-rooms-empty.png` |
| PG-05 | 切换每页条数 | `GET /admin/rooms?pageSize=20` | 12 行一页展示；下拉回显“20 条”；`totalPages=1` 不显示分页条 | 通过（12 行、无分页条） | `04b-rooms-page-size20.png` |
| PG-06 | 非法每页条数 | `GET /admin/rooms?pageSize=99` | 白名单外回落默认 10 条；第 1 / 2 页 · 共 12 条；下拉回显 10 条 | 通过（下拉值 10、第 1 / 2 页） | — |
| PG-07 | 页码越界 | `GET /admin/rooms?page=99` | 收敛到最后一页（第 2 / 2 页）并返回该页 2 行；不出现“第 99 / 2 页”空列表 | 修复后通过（2 行、第 2 / 2 页） | `04c-rooms-page-out-of-range.png` |
| PG-08 | 翻页保留筛选条件 | `GET /admin/rooms?keyword=房&pageSize=10` 点击「下一页」 | URL 同时带 `page=2`、`keyword=房`、`pageSize=10`；第 2 页关键词框回显“房”、每页仍为 10 条 | 通过（链接 `/admin/rooms?page=2&keyword=%e6%88%bf&pageSize=10`，回显一致） | `04d-rooms-keyword-page2.png` |

> 单元测试补充：`util/PageTest` 4 个用例覆盖 `clampPage(99,10,12)=2`、页码 0/负数归一、空结果固定第 1 页、非法 `pageSize` 回落为 1；与上述页面用例共同覆盖“后端收敛 + 前端回显”。

## 6. 闭环统计与遗留项

| 类别 | 数量 | 说明 |
| --- | :-: | --- |
| 评审发现问题总数 | 25 | 第一轮 5 + 第二轮 6 + 第三轮 14 |
| 已闭环 | 23 | 均有对应提交或文档落点 |
| 转入后续（非文档漏项） | 2 | R3-13 上传目录外置（需新增独立读取 Servlet）；R3-14 容器路线未实跑（开发机 WSL 禁用） |
| 闭环率 | 92% | 23 / 25 |

**遗留项与后续计划**：

1. **上传封面目录外置**（R3-13）：当前封面保存在部署目录 `/uploads/covers/`，重部署丢失。规避方式见 `DEPLOY.md` 5.1；根治方案是新增独立读取上传目录的 Servlet，并将存储路径外置为配置项，计划在下一版本实现。
2. **容器路线验证**（R3-14）：`Dockerfile` / `docker-compose.yml` 已配置，因开发机 WSL 被安全策略禁用无法实跑；在具备 Docker 的环境按 `DEPLOY.md` 附录 B 验证后，再更新 `docs/test-report.md` TC-D-06 的结果。
3. **答辩前补测**（见测试报告第 12 节）：双会话并发抢最后一位、`check_booking_capacity.sql` 输出、注册页交互抽测；完成后把命令输出补入测试报告，不提前计为通过。

## 7. 证据索引

| 内容 | 位置 |
| --- | --- |
| 需求迭代与异常/验收/追踪 | `docs/requirements.md`（修订记录、第 9 ～ 11 节） |
| 架构复评与一致性核对 | `docs/development-spec.md`（修订记录、第 4、8 节） |
| 数据库与索引迭代 | `docs/database-design.md`（修订记录、第 5 节） |
| 接口清单迭代 | `docs/routes.md`（修订记录、第 0/5 节） |
| AI 初稿与审查结论 | `docs/ai-review.md`、`docs/ai-draft/`、`AI_LOG.md` |
| 交付前检查与缺陷 | `docs/final-audit.md` |
| 测试与缺陷记录 | `docs/test-report.md`（第 3、11、12 节） |
| 配对部署回执 | `docs/pair-deploy-handoff.md`、`README.md` |
| 答辩材料 | `docs/defense.md` |

## 8. 第一次平台评语整改（2026-12-28，平台第 1 轮评语）

> 平台第一次评语按「需求规格说明书 / 架构与数据库文档 / README 与部署说明 / 数据库脚本 / AI 使用记录 / 提交规范」六组给出。逐条核查后：多数被点名的文件实际存在且内容完整（属评阅侧展示截断，如 `DEPLOY.md`、`docs/ai-review.md`、`sql/schema.sql`、表清单表格），本次仍按“让要点一眼可见”的标准补强表述并登记；`Database.java` 无连接池、提交未按批评语拆分等条目属实，已改代码与补文档。整改在修订分支 `fix/review-round1` 完成，按“文档与代码分开提交”拆为 8 个提交后合入 `main`。

| # | 评语来源 | 评语要点 | 核查结论 | 整改落点（文件 / 方法） | 提交 / 验证 |
| --- | --- | --- | --- | --- | --- |
| P1-01 | 需求 1 | 技术基线缺 Struts 2 具体版本 | 表头已有 `Struts 2.5.26`，但各组件版本不够细、与 README「技术栈」表未逐项对齐 | `docs/requirements.md` 表头「技术基线」列出 Servlet 4.0 / JSP 2.3 / JSTL 1.2 / Struts 2.5.26 / Connector/J 8.x / MySQL 8.0 / Tomcat 9.0 / JDK 8 / Maven 3.8+，与 `README.md` 技术栈表一致 | `docs(需求): 补全技术基线版本号与基线合规目标说明` |
| P1-02 | 需求 2 | 「1.2 目标」第 5 点基线合规被截断 | 第 5 点存在但只写到“Struts 2 + JSP”，未列版本与组件 | 展开为完整段落（版本、连接池、禁止项、不依赖 CDN），并在验收标准第 9 条补 `pom.xml` 版本核对项；文档版本升 V1.2 | 同上 |
| P1-03 | 架构与数据库 1 | 「2. 表清单与关系」为空 | 表格 9 行均存在，评阅侧展示截断 | 增加引导句“共 9 张表，定义在 `sql/schema.sql`”，表清单新增「约束 / 索引名」列，逐表列全 `uk_*` / `fk_*` / `ck_*` / `idx_*` 名称；版本升 V1.2 | `docs(数据库): 补充表清单关键约束与余位校验脚本调度方案` |
| P1-04 | 架构与数据库 2 | `Database.java` 不完整、缺连接池 | **属实**：原实现仅 `DriverManager.getConnection()` 直连，文档亦写“未接连接池” | `util/Database.java` 重写为完整轻量连接池（配置/借出/校验/归还回滚/代理/池满超时/关闭钩子/计数），保持 `getConnection()` 签名不变；`db.properties.example` 增 `db.pool.max`、`db.pool.timeoutMs`；`docs/development-spec.md` 新增 5.7 节、`docs/known-limitations.md` 第 8 条同步 | `feat(数据访问): Database 内置轻量连接池并统一连接归还`、`docs(架构): 补连接池设计说明并同步已知限制`；`mvn -B test` 20 用例通过；桩驱动冒烟验证借还/复用/池满超时/归还回滚全部通过 |
| P1-05 | README 与部署 1 | 封面说明未提自动备份 | 原 `README.txt` 仅提示“提前备份”，无脚本与调度 | 新增 `deploy/backup-uploads.sh`（tar.gz）与 `deploy/backup-uploads.ps1`（zip）：只打真实上传文件、临时包改名、保留最近 10 份、目录缺失退出 0；`uploads/covers/README.txt` 补自动备份/恢复/定时命令；`DEPLOY.md` 新增 5.2 节并接入第 5 节发布步骤、附录 C/D | `docs(部署): 新增上传封面自动备份脚本并补全持久化说明`；两脚本实跑通过（正常 / 空目录 / 缺失目录 / 解压恢复） |
| P1-06 | README 与部署 2 | README 列了 DEPLOY.md 但仓库没有 | `DEPLOY.md` 存在（500+ 行，503→580 行区间与 README 链接均有效），属展示截断 | 不改链接；在 `DEPLOY.md` 补 5.2 与附录条目，`README.md` 第 5/8 步接入备份脚本并把文档索引中 DEPLOY 行写清“上传封面自动备份与恢复（5.2）” | 同上 + `docs(README): 补复现步骤与文档检索入口` |
| P1-07 | 数据库脚本 1 | 余位校验脚本缺存储过程 / 定时任务说明 | 脚本只读、无调度说明 | `docs/database-design.md` 新增 9.1 作用与原理、9.2 五类使用场景、9.3 三种调度方案（Linux cron / Windows 任务计划 / MySQL EVENT 写 `sys_operation_log`）、9.4 结果处理；说明不建存储过程的原因 | `docs(数据库): 补充表清单关键约束与余位校验调度方案` |
| P1-08 | 数据库脚本 2 | schema.sql 内容未展示 | `sql/schema.sql` 完整（177 行、9 张表），已核对与文档第 3 节字段一致 | 无需改 SQL；在 `database-design.md` 表清单补约束/索引名列与 `grep -c "CREATE TABLE"` 核对方式，README 复现步骤第 2 步补 `check_booking_capacity.sql` 执行预期（空结果） | 同上 + README 提交；`grep -c "CREATE TABLE" sql/schema.sql` → 9 |
| P1-09 | AI 使用记录 1 | AI_LOG 第 1 条缺 RoomDao 最终版本与草稿区别 | 原「处置」列只写改了什么，未给最终文件路径与 6 点差异 | `AI_LOG.md` 第 1 行「处置」列补最终文件 `dao/RoomDao.java` 与草稿 `docs/ai-draft/RoomDao.draft.java` 的 6 点区别；`docs/ai-review.md` 新增 3.1 节逐点对照表（类形态、连接、SQL、资源异常、列名、方法覆盖） | `docs(AI): 补充 RoomDao 最终实现对照与审查记录索引` |
| P1-10 | AI 使用记录 2 | README 引用的 docs/ai-review.md 找不到 | 文件存在（8.6 KB，含实验四/五两轮审查） | README AI 使用声明补「审查记录文件」条目，列出 `docs/ai-review.md` 与 `docs/ai-draft/` 三个初稿文件的直达链接与内容摘要；`docs/ai-review.md` 补 3.1 节便于检索 | 同上 |
| P1-11 | 提交规范 1 | 提交频率与规范度良好，继续保持 | 肯定项，无需改动 | 本轮继续按 `type(模块): 描述` 规范提交，本次评语整改共 8 个提交 | 见 `git log` |
| P1-12 | 提交规范 2 | 文档与代码分开提交 | 采纳 | 本轮按模块拆分：代码提交（`feat(数据访问)`）与文档提交（需求 / 数据库 / 部署 / AI / 架构 / README / 台账）分离；不出现“代码 + 文档”混在一起的大提交 | 分支 `fix/review-round1` 8 个提交 |

**本轮验证汇总**

- `JAVA_HOME=<JDK 8> mvn -B test`：Tests run: 20, Failures: 0, Errors: 0（连接池改动未改变测试口径，未新增/删减用例）；
- 连接池冒烟（桩 JDBC 驱动，不连真实库）：创建上限 2、池满等待约 200ms 抛“数据库连接繁忙”、归还后复用不新建、归还后代理不可再用、事务连接归还回滚并复位 `autoCommit`、`shutdown()` 清空空闲连接，全部通过；
- 备份脚本：`deploy/backup-uploads.sh` 与 `.ps1` 均在临时部署目录实跑（2 个封面文件 → 压缩包 → 解压恢复），空目录与缺失目录退出码 0；
- 表格/链接：`sql/schema.sql` 的 9 张表约束名与 `database-design.md` 表清单逐项核对；文档内相对链接检查无失效。

## 9. 第二次平台评语整改（2026-12-30，平台第 2 轮评语）

> 平台第二次评语基于提交 `38a93d7`（标签 `v1.1`），按「需求规格说明书 / 架构与数据库文档 / README 与部署说明 / 数据库脚本 / AI 使用记录 / 提交过程 / 可演示性」七组给出。逐条核查：`deploy/backup-uploads.sh`、`deploy/backup-uploads.ps1`、`DEPLOY.md`、`docs/routes.md`、`docs/ai-review.md`、`docs/requirements.md` 1.2 目标第 5 点、`sql/schema.sql` 的 `room` 容量 CHECK 在 `38a93d7` 中均已存在且完整，本轮按“让证据一眼可见”的标准补强索引、拆行与对照表；`Database.java` 池参数默认值仍写在代码常量中、缺少截图与分页交互用例、`defense.md` 缺状态机用例、提交未体现“功能/缺陷分开”的示例等属实项已实际修改。整改在修订分支 `fix/review-round2` 完成，代码、测试、文档分开提交，功能（`feat`）与缺陷修复（`fix`）分开提交。

| # | 评语来源 | 评语要点 | 核查结论 | 整改落点（文件 / 方法 / 截图） | 提交（`type(模块): 描述`）与验证 |
| --- | --- | --- | --- | --- | --- |
| P2-01 | 需求 1 | 「1.2 目标」第 5 点仍截断 | 文件完整（V1.2 时已写全版本、连接池与禁止项），长句在评阅侧展示时被截断 | `docs/requirements.md` 将第 5 点拆为 4 条子要点 + 「组件版本对照表」（JDK 8、Servlet 4.0.1、JSP 2.3.3、JSTL 1.2、Struts 2.5.26、Connector/J 8.0.33、MySQL 8.0、Tomcat 9.0.x、Maven 3.8+、连接池配置）；文档升 V1.3 | `docs(需求): 重排基线合规目标段落并新增组件版本对照表`；`grep -n "基线合规" docs/requirements.md` 可定位，对照表 9 行齐全 |
| P2-02 | 架构与数据库 1 | 表清单缺主键/外键/CHECK | 表清单已有“关键约束/约束名”列，但未按约束类型分栏，评阅侧不易确认 | `docs/database-design.md` 新增 **2.1 主键、外键、唯一与 CHECK 约束明细**：逐表列出主键、外键（共 9 个）、唯一约束、CHECK（共 11 个，含 `room.ck_room_capacity: CHECK (capacity BETWEEN 2 AND 30)`）、普通索引；版本升 V1.3 | `docs(数据库): 表清单补全主键外键与 CHECK 约束明细`；与 `sql/schema.sql` 逐项核对（`grep -c "FOREIGN KEY"`→9、`grep -c "CHECK ("`→11） |
| P2-03 | 架构与数据库 2 | `Database.java` 连接池参数硬编码（第 28 行） | **属实**：默认值 10 / 5000 原写在代码常量中，虽可被 `db.properties` 覆盖但配置来源不直观 | 新增 `src/main/resources/db.pool.properties`（`db.pool.max=10`、`db.pool.timeoutMs=5000`，随 WAR 打包）；`util/Database.java` 启动顺序改为 `db.pool.properties` → `db.properties` / `-Dscriptbooking.config` → 环境变量，`loadPoolDefaults()` 单独读取；`db.properties.example` 注明四级优先级；`docs/development-spec.md` 5.7 节、`docs/known-limitations.md` 第 8 条、`DEPLOY.md` 第 6 节同步 | `feat(数据访问): 连接池参数改由 db.pool.properties 配置文件管理`；`unzip -l target/script-booking-system.war` 含 `WEB-INF/classes/db.pool.properties`；`mvn -B clean package` 24 用例通过；演示实例 `/health` 的 `database.status=UP` |
| P2-04 | README 与部署 1 | 仓库中找不到 `deploy/backup-uploads.sh/.ps1` | **文件存在**：`deploy/backup-uploads.sh`（可执行位 100755）、`deploy/backup-uploads.ps1` 自第一次评语提交 `dd501da` 起已在仓库根 `deploy/` 目录，`38a93d7` 同样存在；属评阅侧未定位到 | 新增 `deploy/README.md` 列出脚本用途、参数、cron/任务计划示例与模板文件；`src/main/webapp/uploads/covers/README.txt` 第 4 点前补“仓库根 `deploy/` 目录”定位；`README.md` 顶部与目录结构、文档索引给出 `deploy/backup-uploads.sh` / `.ps1` 直达链接 | `docs(部署): 补充 deploy 脚本索引与自动备份入口说明`；`git ls-files -s deploy/backup-uploads.*` 可核对权限；两脚本已在第一次评语时实跑通过（正常/空目录/缺失目录/解压恢复） |
| P2-05 | README 与部署 2 | `DEPLOY.md`、`docs/routes.md` 未补充 | **文件存在**：`DEPLOY.md` 约 580 行（含第 3 节独立 Tomcat 实例、第 8 节 `/health` 说明），`docs/routes.md` 43 条接口条目；README 文档索引与顶部入口均有效 | 不改链接；`README.md` 首屏文档索引继续保留并以“部署手册（独立实例 + 健康检查）”标注，新增 `deploy/README.md` 与 `docs/screenshots/README.md` 交叉索引；`DEPLOY.md` 第 6 节增补 `db.pool.properties` 配置来源说明 | 同上 + `docs(架构)` / `docs(数据库)` 提交；文档相对链接检查 0 失效 |
| P2-06 | 数据库脚本 1 | `check_booking_capacity.sql` 缺存储过程/调用时机说明 | 脚本为独立只读 SQL、非存储过程；原注释只有一句“结果应为空”，未列触发条件 | `sql/check_booking_capacity.sql` 头部新增 5 类触发条件/调用时机（初始化后、发布后、定时巡检、异常运维、修复前后）及“非存储过程/非触发器、不自动执行”的定位说明；`docs/database-design.md` 9.2 节注明触发条件已同步到脚本注释，9.3 保留 cron / 任务计划 / MySQL EVENT 三种调度 | `docs(数据库): 明确余位对账脚本触发条件与房间容量约束注释`；演示库执行脚本返回空结果（余位一致） |
| P2-07 | 数据库脚本 2 | `schema.sql` 缺 `room` 容量 CHECK | **约束存在**：`sql/schema.sql` `room` 表已有 `CONSTRAINT ck_room_capacity CHECK (capacity BETWEEN 2 AND 30)`（原第 84 行，现加注释在定义上方） | `sql/schema.sql` 在 `ck_room_capacity` 上方补注释（2~30 人、与 `RoomService#validate` 提示对应）；`docs/database-design.md` 2.1 节与第 11 节一致性核对表突出该约束；`sql/check_booking_capacity.sql` 仍含 `HAVING cached_booked_count <> actual_booked_count` | 同上提交；`grep -n "ck_room_capacity" sql/schema.sql docs/database-design.md` 可核对 |
| P2-08 | AI 使用记录 1 | AI_LOG 第 1 条 RoomDao 差异不够具体 | 原「处置」列已有 6 点差异，但关键修改点（`Statement` → `PreparedStatement`、连接池改造）埋在长句中 | `AI_LOG.md` 第 2 节第 1 条「处置」列改为“最终文件 + 草稿文件 + **关键修改点**（`Statement`→`PreparedStatement` 防注入、`DriverManager`→`Database.getConnection()` 连接池、try-with-resources、下划线列名、去单例、9 个方法）+ 6 点逐项说明”，并指向 `docs/ai-review.md` 3.1 节 | `docs(AI): 补全 RoomDao 修改要点与 BookingReschedule 审查对照`；与 `dao/RoomDao.java`、`docs/ai-draft/RoomDao.draft.java` 逐点可核对 |
| P2-09 | AI 使用记录 2 | `docs/ai-review.md` 仍未补充 | **文件存在**：`docs/ai-review.md` 含实验四 RoomDao 与实验五 BookingReschedule 两轮审查、基线冲突与运行验证，但缺少顶部索引与改期“最终实现 vs 草稿”对照 | `docs/ai-review.md` 顶部新增「审查记录总览」（RoomDao / BookingReschedule 对应章节与文件路径）；新增 **3.2 BookingReschedule 最终实现与 AI 草稿逐点对照**（连接/事务/名额两侧增减/归属校验/异常处理/返回值）；`README.md` AI 使用声明与文档索引继续给出直达链接 | 同上提交；`grep -n "审查记录总览\|3.2" docs/ai-review.md` 可定位 |
| P2-10 | 提交过程 1 | 功能开发与缺陷修复分成不同提交 | 采纳；原历史功能/修复已有区分，本轮给出显式示例并继续按模块拆分 | 本轮实际拆出：`feat(房间模块): 房间列表支持每页条数切换并保持筛选条件`、`fix(房间模块): 修复分页越界时列表为空且页码错乱`、`test(分页): 新增 Page 分页边界单元测试`；文档类按需求/数据库/架构/部署/AI/答辩/迭代/README 分别提交，不混入代码提交 | 见 `git log --oneline 38a93d7..`；提交信息统一 `type(模块): 描述` |
| P2-11 | 提交过程 2 | 缺少演示截图存放路径 | 属实；此前只有 `docs/ai-draft` 等文字证据，无截图目录 | 新增 `docs/screenshots/`（20 张真实页面截图）与 `docs/screenshots/README.md`（环境、清单、复现步骤、脱敏说明）；新增 `sql/demo-screenshot-data.sql` 复现 12 间房与未来场次；`docs/iteration-log.md` 第 5 节新增“演示截图存放路径”说明与 5.3 功能点—截图对照表 | `docs(演示): 新增真实运行页面截图、复现说明与演示数据脚本` + 本提交；截图由实际运行 WAR 的 Chrome 无头模式截取（1440×900） |
| P2-12 | 可演示性 1 | 房间分页缺前端交互演示与测试用例 | 属实；房间列表分页原有实现，但本轮前无每页条数切换、无越界页码修复、无页面级用例记录 | 代码：`AdminRoomAction` 支持 `pageSize` 白名单 10/20/50，`rooms.jsp` 增加每页下拉框，`pagination.jspf` 翻页保留 pageSize；`Page.clampPage` + 7 个 DAO 收敛越界页码；`PageTest` 4 个单测。文档：`docs/iteration-log.md` 5.4 节 PG-01 ～ PG-08 逐条列出操作、预期、实测与截图 | `feat(房间模块)`、`fix(房间模块)`、`test(分页)` + 本提交；页面实测 PG-01 ～ PG-08 全通过（截图 `03`、`04`、`04b`、`04c`、`04d`、`05`、`05b`） |
| P2-13 | 可演示性 2 | 改期状态机缺演示证据 | 属实；`defense.md` 原只有演示脚本与文字规则，无截图与用例表 | `docs/defense.md` 新增 4.1「预约改期与状态转换演示证据（真实截图）」（改期前/候选/改期后/二次拦截 + 到店成功、提前完成被拒，内嵌 6 张截图与数据库核对值）与 4.2「预约改期与状态机测试用例（ST-01 ～ ST-10、RS-01 ～ RS-10）」；3.3 补充 `sql/demo-screenshot-data.sql` 入口 | `docs(答辩): 补充预约改期与状态机测试用例及截图证据`；改期实测：`reschedule_count 0→1`、`session_id 1→8`、原场次 `booked_count 4→2`、目标 `0→2`，日志 `BOOKING_RESCHEDULE`；到店实测 `BOOKING_STATUS_CHECKED_IN`，提前完成提示“场次结束前不能标记完成” |

**本轮验证汇总（2026-12-30）**

- 构建与单测：`JAVA_HOME=<JDK 8> mvn -B clean package` → `Tests run: 24, Failures: 0, Errors: 0`，产出 `target/script-booking-system.war`（约 17 MB，含 `WEB-INF/classes/db.pool.properties`）；
- 运行验证：独立 Tomcat 9.0.122 实例（`CATALINA_BASE=.tmp_ui/tomcat-base-r2`，端口 18080）+ MySQL 9.0.1 演示库 `script_booking_ui`；`/health` 返回 `status=UP`、`database.status=UP`；
- 房间分页实测：12 间房默认 10 条/页 → 第 1/2 页各 10/2 行；`pageSize=20` → 12 行无分页；`pageSize=99` 回落 10；`page=99` 收敛第 2/2 页 2 行；`keyword=房&pageSize=10` 翻页后 URL 保留参数且表单回显“房”/10 条；
- 改期与状态机实测：`BK202610290001` 改期前后数据库核对如上，二次改期被拦截；`BK202610300001` 登记到店成功（`CHECKED_IN`），未结束点“标记完成”被拒并提示“场次结束前不能标记完成”；
- 余位对账：`sql/check_booking_capacity.sql` 在演示库执行返回空结果；文档相对链接检查 0 失效；`sql/schema.sql` 9 张表、9 个外键、11 个 CHECK 与文档 2.1 节一致。

**遗留说明**：平台评语中“文件未找到/内容截断”的条目，经核对均存在于 `38a93d7`，本轮以索引、拆分展示、内嵌对照的方式降低复评时的误判概率；如后续平台仍提示某文件“未展示”，优先核对平台抓取的分支/路径与文件大小（例如 `docs/screenshots/` 约 1.1 MB、`DEPLOY.md` 约 22 KB），而不是重复改内容。
