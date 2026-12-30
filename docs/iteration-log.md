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
>
> **第三轮补测（2026-12-30，`fix/review-round3` 构建）**：对 `pageSize` 取 `99`、`0`、`-1`、`abc`，对 `page` 取 `99`、`0`、`-5`、`abc` 逐项请求 `/admin/rooms`：
> - 修复前：`pageSize=abc` 与 `page=abc` 在 Struts 参数类型转换阶段失败，返回 **500 错误页**（属真实缺陷，记为 BUG-12）；`pageSize=99` 虽回落 10 条，但下拉框无 `selected` 回显。
> - 修复后：`page` 与 `pageSize` 改为按 String 绑定并防御解析（`BaseAction#pageNo`、`AdminRoomAction#resolvePageSize`），页面下拉框改用归一后的 `selectedPageSize`；上述 8 个非法请求全部返回 **200**，`pageSize=99/0/-1/abc` 结果均为 10 行、分页“第 1 / 2 页 · 共 12 条”、下拉回显 `10`；`page=99` 为第 2 / 2 页 2 行，`page=0/-5/abc` 为第 1 页 10 行。逐项 JSON 结果与提交记录见第 10 节。

### 5.5 预约改期边界场景实测记录（RS-11 ～ RS-16，第三轮评语补测）

> 回应第三轮评语功能实现第 2 条：在 `iteration-log.md` 补充“原场次已满 / 改期到过去时间 / 同一用户重复改期”等改期场景的测试记录。实际按 6 个场景执行，覆盖这些情形及相邻边界。

**测试环境**：2026-12-30 15:12 ～ 15:22；分支 `fix/review-round3` 构建的 `target/script-booking-system.war`；独立 Tomcat 9.0.122（端口 18080，上下文 `/script-booking-system`）+ MySQL 9.0.1 演示库 `script_booking_ui`（`schema.sql` + `seed.sql` + `demo-screenshot-data.sql` 初始化后追加夹具）；操作账号 `player / 123456`（`user_id=4`，林小舟）；请求由 Node fetch 按真实页面表单（`csrfToken` + `id` + `targetSessionId`）提交，数据库前后用 `mysql` 客户端核对。

**测试夹具（仅写入演示库 `script_booking_ui`，不修改仓库 `seed.sql`；ID 101 起避免与种子数据冲突）：**

```sql
-- 场次：101 原场次已满(2/2)、102/103 正常目标、104 来源、105 目标仅剩 1 位(5/6)、
--       106 来源、107 目标时间在过去(2026-12-20)、108 原场次距开演 1 小时、109/110 用于“目标已有本人预约”
INSERT INTO play_session (id,session_code,script_id,start_time,end_time,capacity,booked_count,room_name,dm_name,unit_price,status,remark) VALUES
(101,'SS-R3-A-SRC',2,'2027-01-20 14:00:00','2027-01-20 18:00:00',2,2,'推理二号房','阿远',128.00,'OPEN','R3测试：原场次已满（2/2）'),
(102,'SS-R3-A-TGT',2,'2027-01-21 19:00:00','2027-01-21 23:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：改期目标场次'),
(103,'SS-R3-A-TGT2',2,'2027-01-22 19:00:00','2027-01-22 23:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：二次改期目标'),
(104,'SS-R3-B-SRC',2,'2027-01-23 14:00:00','2027-01-23 18:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：余位不足来源单'),
(105,'SS-R3-B-FULL',2,'2027-01-24 19:00:00','2027-01-24 23:00:00',6,5,'推理二号房','阿远',128.00,'OPEN','R3测试：目标仅剩1位'),
(106,'SS-R3-C1-SRC',2,'2027-01-25 14:00:00','2027-01-25 18:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：过去时间来源单'),
(107,'SS-R3-C1-PAST',2,'2026-12-20 19:00:00','2026-12-20 23:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：目标场次时间在过去'),
(108,'SS-R3-C2-NEAR',2,DATE_ADD(NOW(),INTERVAL 1 HOUR),DATE_ADD(NOW(),INTERVAL 5 HOUR),6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：原场次距开演不足2小时'),
(109,'SS-R3-E-SRC',2,'2027-01-26 14:00:00','2027-01-26 18:00:00',6,0,'推理二号房','阿远',128.00,'OPEN','R3测试：目标已有本人预约来源单'),
(110,'SS-R3-E-TGT',2,'2027-01-27 19:00:00','2027-01-27 23:00:00',6,2,'推理二号房','阿远',128.00,'OPEN','R3测试：目标已有本人有效预约');
INSERT INTO booking (id,booking_code,user_id,session_id,party_size,reschedule_count,contact_name,contact_phone,status) VALUES
(101,'BK-R3-A',4,101,2,0,'林小舟','13800000001','CONFIRMED'),
(102,'BK-R3-B',4,104,2,0,'林小舟','13800000001','CONFIRMED'),
(103,'BK-R3-FULLTGT',7,105,5,0,'陈默','13800000002','CONFIRMED'),
(104,'BK-R3-C1',4,106,2,0,'林小舟','13800000001','CONFIRMED'),
(105,'BK-R3-C2',4,108,2,0,'林小舟','13800000001','CONFIRMED'),
(106,'BK-R3-E',4,109,2,0,'林小舟','13800000001','CONFIRMED'),
(107,'BK-R3-E-EXIST',4,110,2,0,'林小舟','13800000001','CONFIRMED');
```

**实测结果：**

| 编号 | 场景与请求 | 预期 | 实际响应 | 数据库核对（操作后） | 结论 |
| --- | --- | --- | --- | --- | --- |
| RS-11 | **原场次已满**：`BK-R3-A`（id=101，2 人）所在场次 101 容量 2 / 已约 2，POST `id=101&targetSessionId=102` | 允许改出：原场次释放 2 位、目标 +2 | HTTP **302** → `/bookings/detail?id=101`（成功跳转，与截图 09 同一成功路径） | `booking 101: session_id 101→102, reschedule_count 0→1`；`session 101: booked_count 2→0`；`session 102: booked_count 0→2`；日志新增 `BOOKING_RESCHEDULE`：“改期：SS-R3-A-SRC -> SS-R3-A-TGT，人数=2” | 通过 |
| RS-12 | **目标场次余位不足**：`BK-R3-B`（id=102，2 人）→ 场次 105（容量 6 / 已约 5，仅剩 1 位）；先 GET 改期页，再直接 POST | 候选灰显；POST 被拒 | GET 候选列表 `value=105` 的 radio 带 `disabled`，页面显示“仅剩 1 位”；POST 返回 HTTP **200**，错误提示“**目标场次仅剩 1 位，少于本单人数**” | `booking 102: session_id 仍为 104, reschedule_count=0`；`session 104: 0`、`session 105: 5` 均不变；无新日志 | 通过 |
| RS-13 | **改期到过去时间（目标场次已过期）**：`BK-R3-C1`（id=104，2 人）→ 场次 107（`start_time=2026-12-20 19:00`，状态 `OPEN`）；直接 POST | 被拒 | HTTP **200**，错误提示“**目标场次当前不可预约**” | `booking 104` 仍挂 106、`reschedule_count=0`；`session 107: booked_count=0` 不变；无新日志 | 通过 |
| RS-14 | **原场次距开演不足 2 小时**：`BK-R3-C2`（id=105）所在场次 108 开始时间为 `NOW()+1 小时`；访问改期页 + 直接 POST（目标 103） | 入口预检拦截；直接 POST 由 Service 拒绝 | GET `/bookings/reschedule?id=105` → 302 回详情，flash“该预约当前不可改期：仅已确认、未改期且距开演 2 小时以上的预约可以改期”；直接 POST 返回 HTTP **200**，错误提示“**开演前 2 小时内不可改期，如需调整请联系门店**” | `booking 105` 仍挂 108、`reschedule_count=0`；两侧 `booked_count` 不变；无新日志 | 通过 |
| RS-15 | **同一用户重复改期**：已成功改期 1 次的 `BK-R3-A`（id=101）再次直接 POST `targetSessionId=103`（绕过前端隐藏入口） | 被拒，且与目标是否有余位无关 | HTTP **200**，错误提示“**每笔预约仅可改期一次**” | `booking 101: reschedule_count 仍为 1，session_id 仍为 102`；`session 103: booked_count=0` 不变；`BOOKING_RESCHEDULE` 日志只有 RS-11 产生的那 1 条（entity_id=101） | 通过 |
| RS-16 | **同一用户在目标场次已有有效预约**：`BK-R3-E`（id=106）→ 场次 110（该场次已有同一用户 `BK-R3-E-EXIST`，有效预约） | 被拒 | HTTP **200**，错误提示“**您在目标场次已有有效预约**” | `booking 106` 仍挂 109、`reschedule_count=0`；`session 110: booked_count=2` 不变；无新日志 | 通过 |

**拒绝路径全量复核（操作后一次查询）：** 上表 5 个被拒请求（RS-12 ～ RS-16）均未改变任何预约状态、场次余位与操作日志；`sys_operation_log` 中 `BOOKING_RESCHEDULE` 仅 2 条：`entity_id=1`（既有演示改期）与 `entity_id=101`（RS-11 成功改期）。说明校验在写库之前完成，失败不落半改数据。

**关联截图序列**：`07-booking-before-reschedule.png → 08-reschedule-form.png → 08b-reschedule-selected.png（第三轮补拍，选中目标场次）→ 09-booking-after-reschedule.png（提交成功）→ 10-reschedule-second-attempt.png（二次访问被拦截）`；补拍时复现的改期成功页与既有 `09` 截图 MD5 一致（`f0ee078f99ca743c89ac5090110ffaf8`）。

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

> **平台评语整改闭环（截至第三轮）**：平台第 1 轮 12 条（P1-01～P1-12）、第 2 轮 13 条（P2-01～P2-13）、第 3 轮 14 条（P3-01～P3-14）均已逐条给出落点与验证，分别见第 8、9、10 节。核实为平台侧未见/展示截断的文件类条目以补索引与状态说明处理，不重复改内容；核实为真实缺陷或未彻底整改的条目（如 `Database.java` 残留代码默认值、BUG-12 非法分页参数 500）当轮修改代码并复验。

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

## 10. 第三次平台评语整改（2026-12-30，平台第 3 轮评语）

> 平台第三次评语基于提交 `fc39ea7`（标签 `v1.2`），按「需求规格说明书 / 架构与数据库文档 / 功能实现 / 接口一致性 / 安全与架构质量 / AI 使用记录 / 答辩准备」七组共 14 条给出。逐条核查：
> - **属实并当轮修改**：`Database.java` 池参数“仍为硬编码”——第二轮 `ce5147b` 虽已将 `db.pool.max` / `db.pool.timeoutMs` 迁到 `db.pool.properties`，但代码内仍保留 `DEFAULT_URL`、`DEFAULT_MAX_POOL_SIZE=10`、`DEFAULT_TIMEOUT_MS=5000`、`VALIDATE_TIMEOUT_SECONDS=2` 与 `root` / 空口令兜底，评语按代码核对仍属硬编码，**本轮彻底移除全部代码默认值并把连接参数一并纳入配置文件**；`defense.md` 缺分页用例与截图序列缺“选中目标场次”帧、`iteration-log.md` 缺改期边界实测、`/health` 响应示例缺失、备份权限未写、并发边界未列、`AI_LOG.md` 改期记录定位不直观，均已补。
> - **核实为平台侧未见/展示截断**：`room` 容量 `CHECK (capacity BETWEEN 2 AND 30)` 在 `sql/schema.sql` 与 `docs/database-design.md` 2.1 节均存在；`RoomDao` / `rooms.jsp` / `AdminRoomAction` 前后端均已用 `pageSize`、无 `limit` 命名；`docs/ai-review.md` 文件实际存在且完整（约 17 KB，含 3.1 / 3.2 两节对照）；`AI_LOG.md` 第 2 节第 6 条即 `BookingReschedule` 记录。上述条目补强索引、拆行与状态说明，不重复改内容。
> - **本轮新发现并修复的真实缺陷**：`?page=abc`、`?pageSize=abc` 因 `Integer` 参数绑定失败返回 HTTP 500，记为 **BUG-12**；改为 `String` 绑定 + 防御解析，12 个 URL 复测全部 200。
>
> 整改在修订分支 `fix/review-round3` 完成，代码 / 部署脚本 / 文档分开提交，`feat`（外置配置、备份权限）与 `fix`（分页缺陷）分开提交。

| # | 评语来源 | 评语要点 | 核查结论 | 整改落点（文件 / 方法 / 截图） | 提交（`type(模块): 描述`）与验证 |
| --- | --- | --- | --- | --- | --- |
| P3-01 | 需求 1 | 「1.2 目标」第 5 点已拆行并附版本对照表，解决截断 | **已解决**：V1.3 已将第 5 点拆为 4 条子要点 + 9 行组件版本对照表，本轮复核仍在 | `docs/requirements.md` 1.2 节保留拆行与对照表，第 5 点“持久层”补全连接池全部配置键；文档升 V1.4 | `docs(需求): 补充 Struts 2.5.26 兼容性说明与分页参数口径`；`sed -n '/基线合规/,/^6\./p' docs/requirements.md` 可核对 |
| P3-02 | 需求 1（建议） | 答辩重点说明 Struts 2.5.26 版本选型的兼容性考量 | 属实；原文档只写版本号，未写“为什么是 2.5.26、为什么不是 2.6/2.7/Struts 7” | `docs/requirements.md` 1.2 节对照表后新增「**Struts 2.5.26 兼容性说明（答辩重点）**」引用块；`docs/development-spec.md` 第 4 节选型表下新增同名说明（`javax.servlet` 命名空间、JDK 8 传递依赖、拦截器栈与 `struts.action.extension` / `excludePattern=/health.*` 在 Tomcat 9.0.122 实测、未选 2.6/2.7 需回归全部 Action 与拦截器配置、2.7/Struts 7 已转 `jakarta.*` 与基线不兼容）；`docs/defense.md` 6.2 增问答“为什么固定 Struts 2.5.26？兼容性怎么保证？” | `docs(需求)`、`docs(架构): 补 Struts 2.5.26 兼容性说明、连接池零默认值与调用链异常路径`、`docs(答辩): 补充分页与改期边界用例、调用链专项与答辩问答` |
| P3-03 | 架构与数据库 1 | `room` 表 `CHECK (capacity BETWEEN 2 AND 30)` 未体现在「2. 表清单与关系」 | **约束与文档均存在**：`sql/schema.sql` 第 85 行 `CONSTRAINT ck_room_capacity CHECK (capacity BETWEEN 2 AND 30)`；`docs/database-design.md` 表清单与 2.1 节自 V1.3 起已列出，但引用块外的说明不够醒目 | `docs/database-design.md` 表清单 `room` 行「关键约束」改为“**容量业务规则 `CHECK (capacity BETWEEN 2 AND 30)`**”；表清单后新增引用块「**业务规则 · 房间容量（`room.ck_room_capacity`）**」：DDL 原文与中文注释、服务层 `RoomService#validate` 提示“房间容量必须在2到30之间”、核对命令 `grep -n "ck_room_capacity" sql/schema.sql docs/database-design.md`；文档升 V1.4 | `docs(数据库): 补充 room 容量 CHECK 业务规则与连接池配置说明`；`grep -n "ck_room_capacity" sql/schema.sql docs/database-design.md` → 均命中 |
| P3-04 | 架构与数据库 2 | `Database.java` 连接池参数仍为硬编码（`util/Database.java` 第 28 行），前两轮已建议外置 | **属实（未彻底）**：第二轮 `ce5147b` 已把 `db.pool.max` / `db.pool.timeoutMs` 迁到 `db.pool.properties`，但代码仍保留池上限 10、超时 5000、`DEFAULT_URL`、`root` / 空口令与 `isValid` 2 秒常量兜底，按代码核对仍属硬编码；**前两轮未彻底改掉的原因**：第二轮只把“可调项”搬进配置文件，保留了代码兜底以免旧部署缺文件启动失败，评语与验收标准（代码内不保留默认值）不一致 | `util/Database.java` 删除全部默认常量与连接串字面量：`DEFAULT_URL`、池上限 / 超时常量移除，`VALIDATE_TIMEOUT_SECONDS` 改为从配置读；`loadPoolDefaults()` 先读 `db.pool.properties`，再读 `db.properties` / `-Dscriptbooking.config`，`required()` / `positiveInt()` / `positiveLong()` 校验 `db.driver`、`db.pool.max`、`db.pool.timeoutMs`、`db.pool.validateTimeoutSeconds`，`openPhysical()` 用 `required("DB_URL","db.url")` / `required("DB_USERNAME","db.username")` / `password()`（`db.password` 键必须存在、空串允许）；新增 `borrowTimeoutMs()`、`validateTimeoutSeconds()`；`db.pool.properties` 增 `db.pool.validateTimeoutSeconds=2` 与本地连接默认 `db.driver` / `db.url` / `db.username` / `db.password`；`db.properties.example`、`DEPLOY.md` 第 6 节、`deploy/setenv.bat.template`、`docs/development-spec.md` 5.7、`docs/known-limitations.md` 第 8 条、`docs/database-design.md` 1 节、`docs/requirements.md` 1.2、`README.md`、`docs/final-audit.md` 第 7 节同步 | `feat(数据访问): 连接池与连接参数全部外置到 db.pool.properties 并快速失败`；`mvn -B clean package` 24 用例通过、WAR 17,078,268 字节且含 `WEB-INF/classes/db.pool.properties`；**快速失败实测**（`target/classes` 副本 + JDK 8 运行）：正常 `max=10 timeoutMs=5000 validateSec=2`；删除配置文件 → `缺少随包配置文件 db.pool.properties`；`db.pool.max=abc` / `0` → `配置项 db.pool.max 必须为正整数，当前值: abc/0`；删除 `db.pool.validateTimeoutSeconds` → 同类报错；`DB_POOL_MAX=7` 覆盖后 `max=7`；`grep -n "DEFAULT_URL\|5000\|\"10\"" Database.java` 无命中 |
| P3-05 | 功能实现 1 | `defense.md` 补充房间分页测试用例（`pageSize` 切换、非法页码输入预期行为） | 属实；`docs/defense.md` 4.2 只有状态机与改期用例，分页用例此前只在 `iteration-log.md` 5.4 节；另实测发现非法 `page` / `pageSize` 返回 500（BUG-12） | `docs/defense.md` 新增 **4.3 房间分页查询测试用例（PG-01～PG-08）**：默认 10 条分页、翻页、筛选、空态、`pageSize=20` 切换、`pageSize=99/0/-1/abc/空` 回落 10 且下拉回显 10、`page=99` 收敛第 2/2 页、`page=0/-5/abc/空` 归一第 1 页、翻页保留 `keyword/pageSize`，每行含操作 / 预期 / 实测 / 截图；代码侧 `BaseAction.page` 与 `AdminRoomAction.pageSize` 由 `Integer` 改 `String` 绑定并防御解析，`rooms.jsp` 用 `selectedPageSize` 回显，`pagination.jspf` 翻页携带 `selectedPageSize`；`docs/test-report.md` TC-F-13 同步 | `fix(分页): 修复非法 page/pageSize 参数触发 500 并统一回显归一值`、`docs(答辩)`、`docs(测试): 同步 BUG-12、改期边界用例与 /health 说明`；修改前 `?page=abc`、`?pageSize=abc` → **HTTP 500**；修改后 12 个 URL 全部 **200**（`pageSize=99/0/-1/abc` → 10 行、第 1/2 页、下拉 10；`page=99` → 2 行、第 2/2 页；`page=0/-5/abc` → 第 1 页 10 行），见 5.4 节第三轮补测 |
| P3-06 | 功能实现 2 | `iteration-log.md` 补充改期测试记录：原场次已满、改期到过去时间、同一用户重复改期 | 属实；5.4 节只有分页用例，改期边界此前只在 `docs/ai-review.md` 有零散记录 | `docs/iteration-log.md` 新增 **5.5 节「预约改期边界场景实测记录（RS-11 ～ RS-16）」**：测试环境与夹具 SQL（场次 id 101–110、预约 id 101–107）、逐条操作 / 预期 / 实测 / 数据库前后对照，覆盖原场次已满改出（RS-11 成功）、目标仅剩 1 位（RS-12）、目标为过去时间（RS-13）、原场次距开演 <2h（RS-14）、同一用户重复改期（RS-15）、目标场次已有本人有效预约（RS-16），并做拒绝路径全量复核；`docs/defense.md` 4.2 增 RS-11～RS-16 六行；`docs/test-report.md` 增 TC-F-14 | `docs(迭代): 记录第三轮评语整改台账与补测数据`、`docs(答辩)`、`docs(测试)`；实测 6 场景：RS-11 HTTP 302 → `/bookings/detail?id=101`，`booking 101: session_id 101→102、reschedule_count 0→1`，`session 101: 2→0`、`session 102: 0→2`，日志 `BOOKING_RESCHEDULE` 1 条；RS-12～RS-16 全部 HTTP 200 并回显对应中文原因（“目标场次仅剩 1 位，少于本单人数”“目标场次当前不可预约”“开演前 2 小时内不可改期，如需调整请联系门店”“每笔预约仅可改期一次”“您在目标场次已有有效预约”），预约、两侧余位与日志均不变 |
| P3-07 | 接口一致性 1 | `RoomDao` 分页查询接口与 JSP 参数命名不一致（前端 `pageSize` 后端 `limit`），建议统一为 `pageSize` 并注明 | **代码中已统一为 `pageSize`，不存在 `limit` 分页参数**：`AdminRoomAction` 字段 `pageSize`、`RoomDao.findPage(keyword, page, pageSize)`、`rooms.jsp` 下拉 `name="pageSize"`、`pagination.jspf` 携带 `pageSize`（第二轮 `feat(房间模块)` 起）；仅文档未写明口径 | `docs/routes.md` API-21 参数列改为 `keyword, status, page, pageSize`，响应说明注明 `pageSize` 白名单 10/20/50、非法值回落 10、页码越界收敛、翻页保留 `keyword` 与 `pageSize`；`docs/development-spec.md` 5.8 节补分页参数命名统一说明（`String` 绑定避免类型转换 500、`selectedPageSize` 回显） | `docs(接口): 统一分页参数为 pageSize 并补充 /health 响应示例`、`docs(架构)`；`grep -rn "limit" src/main/java/com/example/scriptbooking/action src/main/java/com/example/scriptbooking/dao/RoomDao.java src/main/webapp/WEB-INF/views` → **0 行** |
| P3-08 | 接口一致性 2 | `/health` 响应格式未在 `routes.md` 中定义，建议补充响应示例和状态码说明 | 属实；原 API-41 只列字段名、无示例与状态码表，且 `checks.database` 实际为嵌套对象 `{status, costMs, error?}`，文档描述过简 | `docs/routes.md` 修正 API-41 响应字段为 `checks.database.{status, costMs, error}`，并新增 **3.1 节「`/health` 健康检查响应示例与状态码」**：200（正常）与 503（数据库不可用）两段 JSON 示例、状态码与字段约定表（200 / 503 / 404 其他）、字段说明表、`curl --noproxy "*"` 验证命令与实测记录；`docs/test-report.md` TC-E-16 同步 | `docs(接口)`、`docs(测试)`；演示实例 `GET /script-booking-system/health` 实测 HTTP 200，响应 `{"status":"UP","app":"script-booking-system","version":"1.0.0","contextPath":"/script-booking-system","server":"Apache Tomcat/9.0.122","java":"1.8.0_504","uptimeSeconds":406,"time":"2026-12-30 15:25:27+08:00","checks":{"database":{"status":"UP","costMs":1}}}`，结构与文档示例一致 |
| P3-09 | 安全与架构质量 1 | `deploy/README.md` 补充备份文件权限管控说明（如 600） | 属实；原备份脚本未设 `umask` / `chmod`，文档未写权限要求 | `deploy/backup-uploads.sh`：`set -u` 后加 `umask 077`，新建备份目录 `chmod 700`，`mv` 后 `chmod 600 "$DEST"`，头注释补权限说明；`deploy/backup-uploads.ps1`：压缩后 `icacls $dest /inheritance:r /grant:r "${currentUser}:F"`（失败输出黄色警告）；`deploy/README.md` 新增 **第 4 节「备份文件权限管控（必须遵守）」**（Linux 700/600、`stat -c '%a %U:%G %n'` 核对、执行账号应为运行 Tomcat 的同一账号；Windows `icacls` 核对；说明备份包不含数据库口令），原验证与模板章节顺延为第 5、6 节并更新模板参数行 | `feat(部署): 备份脚本收紧备份目录与备份包权限`、`docs(部署): 补充备份文件权限管控说明与连接池配置项`；Git Bash 实跑 `backup-uploads.sh` 生成备份包成功并可解压恢复；**如实说明**：Windows 文件系统测试机上不保留 POSIX 位（`stat` 仍显示 644/755），Linux 上由 `umask 077` + `chmod 600` 保证 600，文档已注明 |
| P3-10 | 安全与架构质量 2 | `known-limitations.md` 注明预约余位校验并发问题风险并准备后续优化方案 | 属实；原 12 条限制未单列余位并发校验边界（只在 `test-report.md` TC-DAT-05 提到未做双会话压测） | `docs/known-limitations.md` 新增 **第 13 条「预约余位并发校验的边界与后续优化」**：现有保障（场次按 id 升序 `FOR UPDATE`、`booked_count` 同事务增减、条件 UPDATE、`CHECK (0 <= booked_count <= capacity)`、`uk_booking_active` 生成列唯一索引）；明确“未做双会话自动化并发压测”的事实；后续优化（接入层限流削峰、多实例下连接池参数与 `createdCount()` / `idleCount()` 监控、Redis 分布式锁或消息队列串行化热点场次、异步缓存需重新设计并压测）；`docs/defense.md` 6.2 / 6.5、`docs/test-report.md` 第 13 节、`README.md` 已知限制同步引用 | `docs(已知限制): 注明预约余位并发校验边界与优化方案`；`grep -n "13\." docs/known-limitations.md` 可定位 |
| P3-11 | AI 使用记录 1 | `AI_LOG.md` 缺 `BookingReschedule` 的 AI 使用记录，需在「2. 使用记录总览」补充 | **记录实际存在**：第 2 节第 6 条即实验五改期记录（最终实现 `BookingService#reschedule`、`BookingDao#reschedule`、`BookingAction#reschedule`、`reschedule.jsp` 与草稿 `docs/ai-draft/BookingReschedule.draft.java`），但原表述压缩在一行、定位不直观 | `AI_LOG.md` 第 2 节第 6 条扩写为“最终实现四文件 + 草稿文件 + 关键修改点（两侧名额同步 `-N/+N`、归属与状态校验、按场次 id 升序行锁、条件 UPDATE、`BOOKING_RESCHEDULE` 日志同事务）+ 指向 `docs/ai-review.md` 3.2 节”；总览表后新增引用块「**BookingReschedule 记录定位**」（第 6、7、8 条均为改期相关记录，不存在缺失） | `docs(AI): 补充 BookingReschedule 使用记录与 ai-review 文件状态说明`；`grep -n "BookingReschedule" AI_LOG.md` 命中第 6 条与定位块 |
| P3-12 | AI 使用记录 2 | `docs/ai-review.md` 仍未补充（持续三轮未整改） | **文件实际存在且完整**：`docs/ai-review.md`（约 17 KB）含顶部「审查记录总览」、3.1 `RoomDao` 对照、3.2 `BookingReschedule` 对照、基线冲突与运行验证（V1.2 起已补充）；评阅侧疑似未取到更新后内容 | `docs/ai-review.md` 标题改为“AI 辅助代码审查记录（房间管理 RoomDao + 预约改期 BookingReschedule）”，头部列出 3 个 draft 文件；新增 **「文件状态与核查说明（回应第三轮评语 AI 使用记录第 2 条）」** 表（文件位置、内容范围、与 `AI_LOG.md` 的对应关系、第三轮核实结论）；`docs/defense.md` 6.3 增问答“`docs/ai-review.md` 到底是什么？”“`AI_LOG.md` 里预约改期的记录在哪里？” | 同上提交、`docs(答辩)`；`ls -l docs/ai-review.md` → 17,354 字节；`grep -n "^## \|^### " docs/ai-review.md` → 含文件状态核查说明、审查记录总览、3.1、3.2 |
| P3-13 | 答辩准备 1 | 演示截图缺预约改期流程的完整截图序列（选择场次 → 改期成功的连续操作） | 属实；原序列 `07` 改期前 → `08` 改期表单（未选中）→ `09` 改期成功，缺“已选中目标场次”的中间帧 | 用当前 WAR 在演示库真实环境补拍 `docs/screenshots/08b-reschedule-selected.png`（改期页选中目标场次 `SS-20270108-01`，可见目标场次余位与提交按钮）；复拍 `09` 与既有文件 MD5 一致（`f0ee078f99ca743c89ac5090110ffaf8`）；`docs/screenshots/README.md` 代码版本行与清单新增 `08b`，复现步骤改为 `07 → 08 → 08b → 09 → 10`；`docs/defense.md` 4.1 增“进入改期页 / 选择目标场次”行并内嵌 `08b` 与连续序列说明 | `docs(演示): 新增改期选中目标场次截图并更新截图清单`、`docs(答辩)`；`docs/screenshots/*.png` 共 **21** 张，`08b` 58,616 字节 |
| P3-14 | 答辩准备 2 | 调用链说明重点准备：JSP 表单提交 → Struts Action → DAO 完整流程，特别是分页参数传递和异常处理路径 | 属实；`docs/defense.md` 原仅架构分层文字说明，无逐级调用链与异常路径 | `docs/defense.md` 新增 **6.4 节「调用链专项：JSP → Struts Action → Service/DAO（分页参数与异常路径）」**：链路一 分页查询 GET 6 步表（`rooms.jsp` 每页下拉 / 翻页链接 → `AdminRoomAction` `String pageSize` 绑定 → `resolvePageSize()` 白名单 10/20/50 回落 → `RoomDao.findPage` → `Page.clampPage` 收敛 → JSP 用 `selectedPageSize` 回显与 `pagination.jspf` 保留参数）；链路二 表单 POST 保存 7 步（隐藏 `csrfToken` → 登录 / 角色 / CSRF 拦截 → Action 绑定 → `RoomService#save` 校验 → `RoomDao` 写入 → 重定向 + flash → 异常与校验失败走 `input` 回显）；改期链路同构说明；每步注明异常分支与实测证据；`docs/development-spec.md` 新增 5.9 节「调用链与异常处理」 | `docs(答辩)`、`docs(架构)`；非法分页 12 个 URL 与改期 RS-12～RS-16 拒绝提示实测与表中异常路径一一对应（见 5.4、5.5 节） |

**本轮验证汇总（2026-12-30）**

- 构建与单测：`JAVA_HOME=<JDK 8> mvn -B clean package` → `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`，产出 `target/script-booking-system.war`（17,078,268 字节，15:24），`unzip -l` 确认含 `WEB-INF/classes/db.pool.properties` 与 `db.properties.example`；
- 配置快速失败（JDK 8 直接运行 `Database` 类初始化，使用 `target/classes` 副本）：正常配置 `max=10 timeoutMs=5000 validateSec=2`；删除 `db.pool.properties` → `IOException: 缺少随包配置文件 db.pool.properties（应位于 WEB-INF/classes/ 根目录）`；`db.pool.max=abc` → `IllegalStateException: 配置项 db.pool.max 必须为正整数，当前值: abc`；`db.pool.max=0` → 同类报错（当前值 0）；删除 `db.pool.validateTimeoutSeconds` → 同类报错；`DB_POOL_MAX=7` → `max=7`；
- 运行验证：独立 Tomcat 9.0.122 实例（端口 18080，上下文 `/script-booking-system`）+ MySQL 9.0.1 演示库 `script_booking_ui`；`GET /script-booking-system/health` → HTTP 200、`status=UP`、`checks.database.status=UP`、`costMs=1`，响应结构与 `docs/routes.md` 3.1 节一致；
- 改期边界实测：RS-11～RS-16 六个场景全部通过（RS-11 成功路径含数据库前后对照；RS-12～RS-16 拒绝且无副作用），见 5.5 节；
- 分页非法参数：修复前 `?page=abc`、`?pageSize=abc` 为 HTTP 500（BUG-12）；修复后 12 个 URL 全部 200，越界 / 非法值回落与下拉回显正确，见 5.4 节第三轮补测；
- 备份权限：Git Bash 下 `deploy/backup-uploads.sh` 生成备份包成功并可解压恢复；Windows 测试机不保留 POSIX 权限位，Linux 上以 `umask 077 + chmod 600` 生效（文档注明）；
- 截图：`docs/screenshots/` 共 21 张，新增 `08b`（58,616 字节），复拍 `09` 与既有文件 MD5 一致；
- 一致性与命名：`grep -n "ck_room_capacity" sql/schema.sql docs/database-design.md` 均命中；`grep -rn "limit"`（Action、`RoomDao`、JSP 视图）0 行；`Database.java` 内无默认数值 / 连接串（仅配置文件提供）。
