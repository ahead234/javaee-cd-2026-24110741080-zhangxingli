# 需求规格说明书

| 项 | 内容 |
| --- | --- |
| 项目名称 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 项目类型 | Java EE 课程设计 |
| 作者 / 学号 | 张兴利 / 24110741080 |
| 仓库 | `javaee-cd-2026-24110741080-zhangxingli` |
| 文档版本 | V1.4（2026-12-30，第三轮评语整改：补 Struts 2.5.26 版本兼容性说明、分页参数 `pageSize` 口径与连接池参数外置说明） |
| 技术基线 | Java EE 8（`javax.*`：Servlet 4.0 / JSP 2.3 / JSTL 1.2）+ Struts 2.5.26 + JDBC（MySQL Connector/J 8.0.33）+ MySQL 8.0 + Tomcat 9.0 + JDK 8 + Maven 3.8+ |

### 文档修订记录

| 版本 | 日期 | 修订内容 | 依据 |
| --- | --- | --- | --- |
| V0.1 | 2026-11-03 ～ 2026-11-24 | 明确选题、单门店边界、角色与核心用例（项目骨架随提交 `a410087` 落地） | 实验一～三：项目立项、建库与分层 |
| V0.2 | 2026-11-25 ～ 2026-11-26 | 补充房间实体、预约改期的 6 条业务规则与状态机，补齐异常分支与页面实测验收项 | 实验四、实验五；提交 `9be2581`、`e434719`、`f19e052` |
| V1.0 | 2026-11-30 ～ 2026-12-01 | 交付前自查：补充登录限流、登录回跳、健康检查等需求，范围边界与已知限制对齐实现 | `docs/final-audit.md`；提交 `595346b`、`a87ff2c`、`64fba8c` |
| V1.1 | 2026-12-28 | 按考核大纲重组为正式需求规格说明书：补异常流程与边界场景、需求追踪矩阵、验收标准与实现对应关系 | 课程设计考核大纲；整改见 `docs/iteration-log.md` |
| V1.2 | 2026-12-28 | 按第一次平台评语补全技术基线各组件版本号（Struts 2.5.26 等），展开「基线合规」目标，补验收标准第 9 条的核对项 | 平台第一次评语（需求规格说明书第 1、2 条）；见 `docs/iteration-log.md` 第 8 节 |
| V1.3 | 2026-12-30 | 将「1.2 目标」第 5 点基线合规由长句拆为多行要点并附组件版本对照表（避免长段落被展示截断）；补连接池参数外置说明；验收标准第 7 条单测数由 20 改为 24 | 平台第二次评语（需求规格说明书第 1 条）；见 `docs/iteration-log.md` 第 9 节 |
| V1.4 | 2026-12-30 | 在 1.2 目标第 5 点对照表后补「Struts 2.5.26 兼容性说明」（与 JDK 8 / Servlet 4.0 / Tomcat 9 的版本匹配、未选 2.6/2.7 的原因、升级回归要求）；明确「基线合规」同时约束连接池参数“代码零默认值、仅配置文件提供”；验收标准补页面分页 `pageSize` 用例引用 | 平台第三轮评语（需求规格说明书第 1 条）；见 `docs/iteration-log.md` 第 10 节 |

> 版本演化依据原仓库真实提交记录整理，未改写历史结论；V1.1 仅补充文档结构、异常流程与追踪关系，不改变既有业务规则。

## 1. 项目概述

### 1.1 背景

单店剧本杀门店日常需要同时处理剧本档案、房间资源、场次排期、玩家预约、到店核销和评价管理。若只靠聊天群与纸质登记，容易出现同一房间同一时段重复排期、预约人数超过余位、玩家多次改动场次导致名额账实不符、评价无人审核等问题。

### 1.2 目标

建设一套面向单门店的 B/S 系统，做到：

1. **排期可控**：店长按剧本、房间、时段排期，系统校验房间状态、时间冲突与容量。
2. **预约可管**：玩家在线选场次下单，余位实时准确；支持本人取消与一次改期，名额变化与预约状态在同一事务内完成。
3. **流程闭环**：预约 → 到店核销 → 完成 → 评价 → 审核，全流程状态机可追溯。
4. **管理有据**：后台提供数据报表、操作日志与用户启停，关键写操作留痕。
5. **基线合规**：技术栈固定为 Java EE 8 体系，不使用 Spring Boot / Spring / MyBatis / JPA，不升级到 Jakarta EE 9+ / Tomcat 10+，前端不依赖 CDN：
   - **运行时与容器**：JDK 8、Tomcat 9.0.x（Servlet 4.0 / JSP 2.3，`javax.servlet.*`）；
   - **Web 与视图**：Struts 2.5.26 + JSP 2.3 + JSTL 1.2 + EL（URI 使用 `http://java.sun.com/jsp/jstl/...`，禁止 `jakarta.tags.*`）；
   - **持久层**：原生 JDBC，仅使用 `PreparedStatement`；连接由 `util/Database.java` 内置轻量连接池统一管理，池参数与连接参数唯一来自 `src/main/resources/db.pool.properties`（`db.pool.max` / `db.pool.timeoutMs` / `db.pool.validateTimeoutSeconds` 及 `db.driver` / `db.url` / `db.username` / `db.password`，代码中不保留默认值），可用 `db.properties` 或环境变量覆盖；
   - **数据库**：MySQL 8.0（`utf8mb4`），Connector/J 8.0.33；
   - **构建**：Maven 3.8+，`mvn clean package` 产出 `target/script-booking-system.war`。
   各组件版本与 [README.md](../README.md)「技术栈」表保持一致，对照明细见下表：

| 组件 | 版本 / 坐标 | 约束与核对点 |
| --- | --- | --- |
| Java | JDK 8（`1.8`，本机验证 1.8.0_504） | `pom.xml` 中 `java.version=1.8`；禁止 Java 9+ 语法与 `var` |
| Servlet / JSP | `javax.servlet-api 4.0.1`、`javax.servlet.jsp-api 2.3.3` | `javax.servlet.*` 命名空间，Tomcat 9 提供 |
| JSTL | `javax.servlet:jstl 1.2` | JSP 中 URI 为 `http://java.sun.com/jsp/jstl/core` 与 `.../functions` |
| Struts 2 | `org.apache.struts:struts2-core 2.5.26` | `struts.xml` 中 `struts.action.extension=",action"`，默认空扩展名 |
| JDBC 驱动 | `com.mysql:mysql-connector-j 8.0.33` | 仅通过 `util/Database.getConnection()` 获取连接 |
| 数据库 | MySQL 8.0，`utf8mb4` / `utf8mb4_0900_ai_ci` | 9 张表，CHECK 约束见 `docs/database-design.md` |
| 容器 | Tomcat 9.0.x（本机验证 9.0.122） | 禁止 Tomcat 10+（Servlet 5+ 已改用 `jakarta.*`） |
| 构建 | Maven 3.8+（本机验证 3.9.14） | `maven-war-plugin` 产出 `script-booking-system.war` |
| 连接池配置 | `db.pool.properties`（随包）+ `db.properties` / 环境变量 | 禁止在代码中硬编码部署环境的连接与池参数 |

> **Struts 2.5.26 兼容性说明（答辩重点）**：课程基线固定 JDK 8 + Servlet 4.0（`javax.servlet.*`）+ JSP 2.3 + Tomcat 9。Struts 2.5.26 使用 `javax.servlet` 命名空间，传递依赖（OGNL、FreeMarker 等）均支持 JDK 8，`struts.action.extension=",action"` 与 `struts.action.excludePattern=/health.*` 已在 Tomcat 9.0.122 实测；未选 Struts 2.6（OGNL/参数注入默认策略与依赖调整需整体回归）或 2.7/Struts 7（已转 `jakarta.*`，与 Tomcat 9 不兼容）。版本锁定在 `pom.xml`，升级属于后续维护项；答辩表述见 `docs/defense.md` 6.2 节。

### 1.3 范围

V1.0 面向单门店，包含前台（浏览、注册登录、预约、改期、评价）与后台（报表、剧本、房间、场次、预约接待、评价审核、用户、日志）。支付、短信/邮件通知、多门店隔离、自动成团/解散、第三方登录不在本期范围，详见第 8 节。

## 2. 用户角色与权限

### 2.1 角色定义

| 角色 | 说明 | 主要权限 |
| --- | --- | --- |
| 游客（未登录） | 未注册或未登录访问者 | 浏览剧本与场次、注册、登录、查看协议 |
| `PLAYER` 玩家 | 注册用户或演示玩家账号 | 游客权限 + 创建/查看/取消/改期本人预约 + 评价已完成场次 |
| `STAFF` 店员 | 门店现场人员 | 后台报表（只读）+ 房间列表（只读）+ 预约列表/详情 + 到店、完成、未到店核销 |
| `MANAGER` 店长 | 门店运营负责人 | 报表 + 剧本、房间、场次、预约、评价审核、操作日志 |
| `ADMIN` 管理员 | 系统管理员 | 店长权限 + 用户列表与启停 |
| `VIEWER` 只读用户 | 仅查看后台数据 | 报表与房间列表（只读） |

### 2.2 权限矩阵

| 功能 | 游客 | PLAYER | VIEWER | STAFF | MANAGER | ADMIN |
| --- | :-: | :-: | :-: | :-: | :-: | :-: |
| 浏览剧本 / 场次详情 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| 注册 / 登录 | ✓ | — | — | — | — | — |
| 预约、取消、改期、评价 | — | ✓ | — | — | — | — |
| 后台数据报表 | — | — | ✓ | ✓ | ✓ | ✓ |
| 房间列表（只读） | — | — | ✓ | ✓ | ✓ | ✓ |
| 预约列表 / 详情 / 状态核销 | — | — | — | ✓ | ✓ | ✓ |
| 剧本、房间、场次维护 | — | — | — | — | ✓ | ✓ |
| 评价审核、操作日志 | — | — | — | — | ✓ | ✓ |
| 用户列表与启停 | — | — | — | — | — | ✓ |

权限校验分两层：Struts 拦截器按路由做角色拦截，Service 层再做本人归属与业务状态校验；前端隐藏按钮不作为权限依据。

## 3. 功能需求

### 3.1 账号与认证

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-01 | 注册 | 用户名、手机号、密码、确认密码，须勾选同意《用户协议》与《隐私政策》。用户名唯一、手机号 11 位且唯一（数据库唯一索引兜底）；密码 8–50 位且同时包含字母与数字，两次输入一致；注册成功授予 `PLAYER` 角色，密码以 BCrypt（cost 10）存储。表单带一次性令牌，失败后轮换，防止重复提交。 |
| FR-02 | 登录 | 用户名 + 密码登录，校验账号存在、密码匹配、状态为 `ACTIVE`。登录成功轮换 Session ID，按角色跳转首页；被拦截前的目标地址在登录后按站内白名单回跳，拒绝 `//host`、绝对 URL、反斜杠与换行。 |
| FR-03 | 登录限流 | 同一「账号 + IP」10 分钟内失败 5 次锁定 5 分钟；锁定期间不查库、不校验密码；仅在被锁定那一刻写一条 `LOGIN_LOCKED` 审计日志。登录成功清零计数。 |
| FR-04 | 注销 | 已登录用户 POST 注销，销毁 Session 并回到登录页。 |
| FR-05 | 协议页 | 提供用户协议与隐私政策静态页面，供注册页链接与阅读。 |

### 3.2 前台浏览

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-06 | 剧本列表 | 仅展示状态为 `ACTIVE` 的剧本，支持关键字（标题等）与类型筛选、分页；卡片展示标题、类型、人数范围、时长、难度、标签与评分。 |
| FR-07 | 剧本详情 | 展示剧本完整信息、封面色块、该剧本的开放场次及已发布的公开评价；公开平均分只统计 `PUBLISHED` 评价。 |
| FR-08 | 近期场次 | 展示 `OPEN` 且未开演的场次，按开始时间升序，最多 24 条，显示实时余位。 |
| FR-09 | 场次详情 | 展示场次时间、剧本、房间、DM、单价、容量、已预约人数与余位，提供预约入口（需登录且为玩家）。 |

### 3.3 预约管理（玩家）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-10 | 创建预约 | 在可约场次提交人数、联系人、手机号、备注。人数 ≥ 1 且 ≤ 剧本最多人数且 ≤ 场次余位；同一用户在同一场次最多存在一笔有效预约（`CONFIRMED` / `CHECKED_IN`）。场次行锁 `SELECT ... FOR UPDATE` 内复核后写入预约、同事务更新 `booked_count` 并记操作日志；预约编号唯一。 |
| FR-11 | 我的预约 | 分页展示本人预约，含场次时间、剧本、人数、金额、状态与下单时间。 |
| FR-12 | 预约详情 | 仅本人可看（服务端校验归属），展示预约编号、联系人、人数、单价与金额、状态、原场次与改期次数。 |
| FR-13 | 取消预约 | 仅本人、仅 `CONFIRMED`、且场次尚未开始时允许；取消后状态置为 `CANCELLED_BY_PLAYER`，同事务释放名额并记日志。 |
| FR-14 | 改期 | 仅本人、仅 `CONFIRMED`、距开演 ≥ 2 小时、每笔仅 1 次、目标场次与原场次同剧本且不同场次、目标场次当前可约且余位 ≥ 本单人数、目标场次无本人其他有效预约。事务内锁定原场次与目标场次，原场次 −N、目标场次 +N、改挂 `session_id`、记录 `original_session_id` 与 `reschedule_count`，并记日志；任一步失败整体回滚。 |

### 3.4 评价（玩家）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-15 | 提交 / 修改评价 | 仅本人已完成（`COMPLETED`）的预约可评价，一单一评；总评分 1–5 必填，故事 / DM / 氛围评分为可选 1–5，内容必填并限制长度。新提交为 `PENDING`；仅 `PENDING` 状态允许本人修改。 |
| FR-16 | 我的评价 | 分页展示本人评价及审核状态、审核原因。 |
| FR-17 | 公开评价 | 剧本详情只展示 `PUBLISHED` 评价，用户内容经 `<c:out>` 转义输出。 |

### 3.5 后台工作台

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-18 | 数据报表 | 展示指标卡（开放场次、已确认预约、已到店、待审核评价、预约总数、剧本总数等汇总）与 ECharts 图表：预约趋势、预约状态分布、热门剧本需求、评价状态分布、场次状态分布；数据由 `/admin/api/stats` 以 JSON 提供，图表脚本本地加载，不依赖 CDN。 |

### 3.6 剧本管理（ADMIN / MANAGER）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-19 | 剧本列表 | 按关键字、类型、状态筛选并分页。 |
| FR-20 | 新增 / 编辑剧本 | 维护编号、标题、类型、最少/最多人数、时长、难度、标签、简介、封面与状态。封面支持本地上传（单文件 ≤ 2MB，仅 jpg / png / webp / gif / svg，服务端重命名为随机文件名保存至 `/uploads/covers/`），也保留相对路径存库；人数、时长等做服务端校验。 |
| FR-21 | 启用 / 停用 | 对 `ACTIVE` / `INACTIVE` 切换；停用剧本不可再创建或开放可预约场次。 |

### 3.7 房间管理（ADMIN / MANAGER）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-22 | 房间列表 | 按关键字与状态筛选、分页；`ADMIN/MANAGER/STAFF/VIEWER` 均可只读查看。 |
| FR-23 | 新增 / 编辑房间 | 维护编号、名称、容量（2–30）、位置、状态（`ACTIVE` 可用 / `MAINTENANCE` 检修 / `DISABLED` 停用）、备注。编号与名称创建后只读，服务端忽略前端篡改。 |
| FR-24 | 房间状态变更 | 存在未结束排期的房间不得转为检修或停用；检修 / 停用状态的房间不得用于新排期。 |

### 3.8 场次排期（ADMIN / MANAGER）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-25 | 场次列表 | 按关键字、日期、状态筛选、分页。 |
| FR-26 | 新增 / 编辑场次 | 选择剧本、起止时间、容量、房间、DM、单价、状态与备注。校验：结束时间晚于开始时间；容量在剧本最少/最多人数范围内；已取消或已结束场次不可修改；容量不得小于当前有效预约人数；停用剧本不得创建或开放可预约场次；房间须为可用状态且所选时段无重叠场次。 |
| FR-27 | 取消场次 | 仅未取消、未结束的场次可取消；事务内锁定场次，将关联有效预约（`CONFIRMED` / `CHECKED_IN`）置为 `CANCELLED_BY_STORE`，清零有效容量并记日志。 |

### 3.9 预约接待（ADMIN / MANAGER / STAFF）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-28 | 预约列表与详情 | 按关键字、状态筛选、分页查看预约及详情。 |
| FR-29 | 到店 / 完成 / 未到店 | `CONFIRMED` → `CHECKED_IN`（登记到店）；`CONFIRMED` → `NO_SHOW`（仅场次开始后，释放名额）；`CHECKED_IN` → `COMPLETED`（仅场次结束后，释放有效占位统计）。状态变更同事务更新 `booked_count` 并记日志。 |

### 3.10 评价审核（ADMIN / MANAGER）

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-30 | 评价审核 | 按状态分页查看待审核 / 已发布 / 已隐藏评价；审核时选择 `PUBLISHED` 或 `HIDDEN` 并必须填写原因，记录审核人与审核时间。 |

### 3.11 用户管理与操作日志

| 编号 | 需求 | 说明与规则 |
| --- | --- | --- |
| FR-31 | 用户列表与启停（ADMIN） | 按关键字与状态筛选、分页；可启用 / 禁用用户；禁止管理员禁用自己；被禁用用户无法登录。 |
| FR-32 | 操作日志（ADMIN / MANAGER） | 按关键字分页查看关键操作：操作人、动作、对象类型与 ID、详情、IP、时间。日志写入与业务变更同事务。 |
| FR-33 | 健康检查 | `GET /health` 返回 JSON，应用进程与数据库连接均正常返回 200（`status=UP`），任一异常返回 503；不参与业务鉴权，部署脚本用它探活。 |

## 4. 核心业务规则汇总

| # | 规则 | 约束要点 | 落点 |
| --- | --- | --- | --- |
| 1 | 容量约束 | 预约人数 ≤ 剧本最多人数 且 ≤ 场次余位；`booked_count` 始终在 `0..capacity` | `BookingService`、库表 CHECK |
| 2 | 场次可约 | 仅 `OPEN` 且开演时间在当前时间之后 | `BookingService`、`CatalogAction` |
| 3 | 重复预约 | 同一用户同一场次最多一笔有效预约 | 生成列唯一索引 + 服务层检查 |
| 4 | 取消 | 仅本人、`CONFIRMED`、开演前可取消，取消即释放名额 | `BookingService#cancelByPlayer` |
| 5 | 改期 | 仅本人、`CONFIRMED`、开演前 2 小时截止、每笔 1 次、同剧本、目标余位足够；两侧名额同事务增减 | `BookingService#reschedule` |
| 6 | 排期 | 房间检修/停用不可排期；时间不得重叠；容量不低于已预约人数；停用剧本不可开放 | `SessionService` |
| 7 | 房间状态 | 有未结束排期的房间不得转检修/停用；编号与名称创建后只读 | `RoomService` |
| 8 | 评价 | 仅已完成预约可评、一单一评、评分 1–5、仅 `PENDING` 可改、公开只显示 `PUBLISHED` | `ReviewService` |
| 9 | 核销 | 到店仅 `CONFIRMED`；未到店仅开演后；完成仅 `CHECKED_IN` 且场次结束后 | `BookingService#changeStatus` |
| 10 | 登录 | 账号 + IP 维度：10 分钟 5 次失败锁 5 分钟 | `AuthService`、`LoginThrottle` |
| 11 | 注册 | 用户名/手机号唯一，密码 8–50 位含字母和数字，BCrypt 存储 | `AuthService#register`、`Validators` |
| 12 | CSRF | 所有写操作必须为 POST 且携带 Session 中的 CSRF Token（恒定时间比较） | `AuthInterceptor` |

## 5. 状态机

### 5.1 场次 `play_session.status`

`DRAFT`（草稿）→ `OPEN`（可预约）→ `CLOSED`（停止预约）→ `IN_PROGRESS`（进行中）→ `COMPLETED`（已结束）；`CANCELLED`（已取消）仅由取消操作进入，取消时联动取消关联有效预约。

### 5.2 预约 `booking.status`

- 创建：无 → `CONFIRMED`
- 玩家取消：`CONFIRMED` → `CANCELLED_BY_PLAYER`
- 到店：`CONFIRMED` → `CHECKED_IN`
- 未到店：`CONFIRMED` → `NO_SHOW`（仅开演后）
- 完成：`CHECKED_IN` → `COMPLETED`（仅场次结束后）
- 门店取消场次：`CONFIRMED` / `CHECKED_IN` → `CANCELLED_BY_STORE`

有效占位状态为 `CONFIRMED`、`CHECKED_IN`；`COMPLETED`、`NO_SHOW`、已取消状态不再占用有效名额。

### 5.3 评价 `review.status`

新提交 → `PENDING`；审核 → `PUBLISHED`（公开）或 `HIDDEN`（隐藏）；仅 `PENDING` 允许作者修改。

## 6. 非功能需求

| 编号 | 类别 | 要求 | 实现与验证 |
| --- | --- | --- | --- |
| NFR-01 | 安全 | 防 SQL 注入、XSS、CSRF、会话固定、越权访问 | 全部 `PreparedStatement`；JSP 用 `<c:out>`；CSRF Token 恒定时间比较；登录后 `changeSessionId()`、注销 `invalidate()`；服务层校验归属；CSP、`X-Content-Type-Options`、`X-Frame-Options`、`Referrer-Policy` 响应头 |
| NFR-02 | 安全 | 口令安全与敏感信息保护 | BCrypt 哈希存储；`db.properties`、`.env` 不入库，仅保留 `.example`；`/uploads/**` 需登录访问 |
| NFR-03 | 并发一致性 | 余位不超卖、不出现负容量；改期两侧名额一致 | 场次行锁 `SELECT ... FOR UPDATE` + 事务；`booked_count` 条件更新；`sql/check_booking_capacity.sql` 对账 |
| NFR-04 | 兼容性 | Java EE 8 基线 | JDK 8 编译目标；`javax.*` 命名空间；Tomcat 9；源码与配置中无 `jakarta.*`、无 Tomcat 10+、无 Spring Boot |
| NFR-05 | 可用性 | 页面可用、提示明确；错误不泄露内部细节 | 统一业务异常提示并回显表单；错误页不输出堆栈、SQL、服务器路径；响应式布局；不依赖外部 CDN，离线可演示 |
| NFR-06 | 可部署性 | 独立实例可复现部署，关键配置外置 | `DEPLOY.md` 从零步骤、`deploy/` 模板与 `verify.sh`/`verify.ps1` 五项验证、端口/上下文/数据库口令外置、`/health` 探活 |
| NFR-07 | 可测试性 | 关键规则有自动化单测 | JUnit 5 共 5 个测试类 24 个用例（校验规则、注册校验、登录限流、回跳白名单、分页边界 `PageTest`），`mvn test` 全绿 |
| NFR-08 | 可维护性 | 分层清晰、日志可追溯 | Action → Service → DAO 分层；关键写操作同事务写 `sys_operation_log`；访问日志过滤器记录请求方法、路径、状态码、耗时 |
| NFR-09 | 时间一致性 | 时区统一 | 应用与 JDBC URL 默认 `Asia/Shanghai` |
| NFR-10 | 数据初始化 | 可重复初始化与增量升级 | `sql/schema.sql`、`sql/seed.sql` 与 `upgrade-*.sql` 增量脚本 |

## 7. 数据需求

数据库为 MySQL 8 / InnoDB / `utf8mb4`，共 9 张表：

| 表 | 用途 | 关键字段 / 约束 |
| --- | --- | --- |
| `sys_user` | 用户账号 | `username`、`email`、`phone` 唯一；`status`（`ACTIVE`/`DISABLED`）；`password_hash` |
| `sys_role` | 角色字典 | `role_code` 唯一（`ADMIN`/`MANAGER`/`STAFF`/`PLAYER`/`VIEWER`） |
| `sys_user_role` | 用户-角色关联 | 联合主键，多对多 |
| `script_book` | 剧本档案 | `script_code` 唯一；人数/时长 CHECK；`status`（`PENDING`/`ACTIVE`/`INACTIVE`）；`cover_path` |
| `room` | 房间档案 | `room_code`、`room_name` 唯一；容量 2–30 CHECK；`status`（`ACTIVE`/`MAINTENANCE`/`DISABLED`） |
| `play_session` | 场次排期 | `session_code` 唯一；关联剧本；容量/时间/价格 CHECK；`booked_count` |
| `booking` | 预约单 | `booking_code` 唯一；`active_user_session` 生成列唯一索引限制重复有效预约；`reschedule_count`、`original_session_id` |
| `review` | 评价 | `booking_id` 唯一（一单一评）；评分 CHECK 1–5；`status`（`PENDING`/`PUBLISHED`/`HIDDEN`）；审核人/原因 |
| `sys_operation_log` | 操作日志 | 操作人、动作、对象、详情、IP、时间；按时间和对象建索引 |

表关系：用户—角色多对多；剧本—场次一对多；用户—预约、场次—预约一对多；预约—评价一对一（0..1）；其余审计字段关联用户可空。详细结构与索引见 [数据库设计](database-design.md)。

## 8. 范围边界与不做项

1. 单门店系统，不做多门店数据隔离。
2. 不接入在线支付、短信/邮件通知、微信登录、第三方票务或消息推送。
3. 允许拼场，玩家 1 人起约；是否达到开本最少人数由门店人工确认，不做自动成团/解散。
4. 场次状态由管理人员维护，不做定时任务自动推进状态。
5. 用户管理为后台查询与启停，不提供后台重置密码、细粒度角色分配界面。
6. 不提供剧本、场次、用户的物理删除，通过状态停用/取消保留历史与审计。
7. 已知运行限制（封面文件落在部署目录、登录限流计数为单实例内存等）见 [已知限制](known-limitations.md)。

## 9. 异常流程与边界场景

系统对异常输入统一原则：**服务端校验优先、失败不落库、错误提示可理解、不泄露内部实现**。业务异常由 `BusinessException` 携带中文原因返回表单或通过 flash 消息提示；未预期异常由 Struts 全局异常映射渲染错误页，不输出堆栈、SQL 与服务器路径。

| 编号 | 场景 | 触发方式 | 预期处理 | 实现落点 |
| --- | --- | --- | --- | --- |
| EX-01 | 表单必填缺失 / 超长 | 提交空用户名、空联系人、超长备注等 | 服务端拒绝并回显已填内容，指出具体字段错误 | `Validators.required/optional`、Action 表单错误映射 |
| EX-02 | 非法参数类型 | `id=abc`、`partySize=-1`、非法评分 0 或 6 | 返回 400 或表单提示，不执行写操作 | `BaseAction.requiredLong`、`Validators`、库表 CHECK |
| EX-03 | 重复提交 | 双击提交预约 / 注册 / 评价 | 预约受“同一用户同一场次有效预约唯一”约束兜底；注册表单一次性令牌 + 用户名/手机号唯一；评价按 `booking_id` 唯一拦截 | `booking.active_user_session`、`RegisterAction` 令牌、`ReviewService` |
| EX-04 | 越权访问（水平） | 玩家改 `id` 访问 / 改期 / 评价他人预约 | 服务端校验 `userId` 归属，直接拒绝并提示“无权…” | `BookingService#reschedule`、`BookingAction#detail/cancel`、`ReviewService#save` |
| EX-05 | 越权访问（垂直） | `PLAYER` 访问 `/admin/**`，或 `STAFF` 访问 `ADMIN` 路由 | 未登录跳转 `/login`（记录回跳）；角色不足渲染 403 页面 | `AuthInterceptor`、`struts.xml` 拦截栈 |
| EX-06 | CSRF / 非 POST 写操作 | 缺少或伪造 `csrfToken`，或 GET 调用写接口 | 拦截器拒绝；写操作 Action 检查 `isPost()` | `AuthInterceptor`、各写操作 Action |
| EX-07 | 并发抢最后余位 | 两个请求同时预约仅剩 1 位的场次 | 场次行锁 `SELECT ... FOR UPDATE` 串行化，后到者返回“剩余容量不足”，`booked_count` 不为负 | `BookingService#create`、`SessionDao.changeBookedCount` |
| EX-08 | 改期冲突 / 超时 | 开演前 2 小时内、已改期过、跨剧本、目标余位不足、目标场次已有本人有效预约、原预约状态已变化 | 分别给出明确提示并整体回滚，两侧名额均不变 | `BookingService#reschedule` |
| EX-09 | 排期冲突 | 房间检修/停用、同一房间时段重叠、容量低于已预约人数、停用剧本开放场次 | 服务端拒绝并在排期表单回显原因 | `SessionService#save`、`SessionDao.roomConflict` |
| EX-10 | 取消场次联动 | 取消仍有有效预约的场次 | 事务内将有效预约置为 `CANCELLED_BY_STORE`、清零有效容量、写日志，任一步失败全部回滚 | `SessionService#cancel` |
| EX-11 | 记录不存在 | 访问不存在的剧本 / 场次 / 预约 / 评价 ID | 返回 404 页面或“不存在”业务提示，不泄露表结构 | `*Dao.findById`、`error/404.jsp` |
| EX-12 | 重复注册 / 弱密码 | 用户名或手机号已存在；密码少于 8 位或不含字母数字 | 分别提示“该用户名已被注册”“该手机号已被注册”“密码需 8–50 位且包含字母和数字”；并发注册由唯一索引兜底 | `AuthService#register`、`Validators.password` |
| EX-13 | 登录失败 / 账号禁用 | 连续错误口令；`DISABLED` 账号登录 | 10 分钟 5 次失败锁 5 分钟并记 `LOGIN_LOCKED` 审计；禁用账号提示“账号已被禁用” | `AuthService#authenticate`、`LoginThrottle` |
| EX-14 | 回跳地址注入 | 登录后 `redirect` 参数为 `//evil.com`、绝对 URL、反斜杠或换行 | 拒绝并回落到角色首页 | `WebUtil.safeNext`、`AuthInterceptor` |
| EX-15 | 上传非法封面 | 非图片扩展名、超过 2MB、空文件 | 拒绝并提示支持的类型；文件名由服务端随机生成，不使用原始文件名 | `AdminScriptAction#saveCover`、`managerUploadStack` |
| EX-16 | 数据库连接失败 | MySQL 未启动、口令错误 | 启动时/请求时给出通用错误页；`/health` 返回 503 与 `database=DOWN` | `Database`、`DbErrors`、`HealthServlet` |
| EX-17 | 会话超时 | 30 分钟无操作后访问受保护页面 | 跳转登录页，登录成功后按白名单回跳原地址 | `web.xml` session-config、`AuthInterceptor` |

## 10. 需求追踪矩阵

| 需求 | 主要实现文件 | 验证方式 |
| --- | --- | --- |
| FR-01 注册 | `action/RegisterAction.java`、`service/AuthService.java`、`util/Validators.java` | `RegistrationValidationTest`、`docs/register-test-cases.md` |
| FR-02 / FR-03 / FR-04 登录、限流、注销 | `action/AuthAction.java`、`service/AuthService.java`、`util/LoginThrottle.java` | `LoginThrottleTest`、`WebUtilTest` |
| FR-05 协议页 | `action/LegalAction.java`、`views/legal/*.jsp` | 页面访问 |
| FR-06 ～ FR-09 浏览 | `action/CatalogAction.java`、`dao/ScriptBookDao.java`、`dao/SessionDao.java` | 页面访问、`docs/test-report.md` |
| FR-10 ～ FR-14 预约闭环 | `action/BookingAction.java`、`service/BookingService.java`、`dao/BookingDao.java` | 页面实测（改期两侧名额核对）、`sql/check_booking_capacity.sql` |
| FR-15 ～ FR-17 评价 | `action/ReviewAction.java`、`service/ReviewService.java`、`dao/ReviewDao.java` | 页面实测、代码核验 |
| FR-18 报表 | `action/AdminAction.java`、`action/StatsAction.java`、`service/AdminService.java`、`assets/js/admin-charts.js` | 页面与 `/admin/api/stats` |
| FR-19 ～ FR-21 剧本 | `action/AdminScriptAction.java`、`service/ScriptService.java`、`dao/ScriptBookDao.java` | 页面实测 |
| FR-22 ～ FR-24 房间 | `action/AdminRoomAction.java`、`service/RoomService.java`、`dao/RoomDao.java` | `docs/ai-review.md` 运行验证表 |
| FR-25 ～ FR-27 场次 | `action/AdminSessionAction.java`、`service/SessionService.java`、`dao/SessionDao.java` | 页面实测、`docs/final-audit.md` |
| FR-28 ～ FR-29 核销 | `action/AdminBookingAction.java`、`service/BookingService.java#changeStatus` | 代码核验、页面实测 |
| FR-30 评价审核 | `action/AdminReviewAction.java`、`service/ReviewService.java#moderate` | 代码核验 |
| FR-31 / FR-32 用户与日志 | `action/AdminAction.java`、`service/AdminService.java`、`dao/OperationLogDao.java` | 页面实测、`docs/final-audit.md` |
| FR-33 健康检查 | `web/HealthServlet.java`、`deploy/verify.sh`、`deploy/verify.ps1` | `DEPLOY.md` 第 8 节、`verify.sh` 五项检查 |

## 11. 验收标准

| # | 验收项 | 验收方式 |
| --- | --- | --- |
| 1 | 账号注册、登录、禁用用户拦截、登录限流生效 | 页面操作 + JUnit（`RegistrationValidationTest`、`LoginThrottleTest`） |
| 2 | 玩家可浏览剧本/场次并完成预约、取消、改期闭环 | 页面操作；改期后核对两侧场次 `booked_count` 与预约 `reschedule_count` |
| 3 | 容量与并发规则生效 | 最后余位并发预约仅一人成功；`check_booking_capacity.sql` 返回空集 |
| 4 | 排期规则生效（房间检修、时间冲突、容量、停用剧本） | 后台表单直接提交（含绕过前端 POST）均被服务端拒绝并提示 |
| 5 | 预约状态机与评价闭环正确 | 到店/未到店/完成时间条件、一单一评、仅 `PENDING` 可改、审核后公开展示 |
| 6 | 权限与越权防护 | 不同角色访问越权路由返回 403/跳转；他人预约、评价操作被拒绝 |
| 7 | 单元测试通过 | `mvn clean package`：24 个用例全部通过（校验规则 3、注册校验 7、登录限流 5、回跳白名单 5、分页边界 4），产出 WAR |
| 8 | 部署与健康检查通过 | 按 `DEPLOY.md` 独立部署；`deploy/verify.sh` 五项全过；`/health` 返回 `status=UP`、`database=UP` |
| 9 | 基线合规 | 源码与配置检索 `jakarta`、`tomcat-10`、`spring-boot` 命中为 0；`pom.xml` 中 `struts2-core` 版本为 `2.5.26`、`javax.servlet-api` 为 `javax` 坐标；`mvn clean package` 在 JDK 8 下通过 |
