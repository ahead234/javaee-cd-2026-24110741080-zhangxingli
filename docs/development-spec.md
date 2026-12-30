# 架构设计说明书

| 项 | 内容 |
| --- | --- |
| 项目名称 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 作者 / 学号 | 张兴利 / 24110741080 |
| 文档版本 | V1.4（2026-12-30，第三轮评语整改：连接池参数改为配置文件唯一来源、代码零默认值；补 Struts 2.5.26 兼容性说明与调用链异常路径） |
| 技术基线 | Java EE 8（`javax.*`）+ Struts 2.5.26 + JSP 2.3 + JSTL 1.2 + JDBC + MySQL 8 + Tomcat 9 + Maven 3.8+ |
| 关联文档 | [需求规格说明书](requirements.md)、[数据库设计说明书](database-design.md)、[接口清单](routes.md)、[测试报告](test-report.md)、[AI_LOG](../AI_LOG.md) |

### 文档修订记录

| 版本 | 日期 | 修订内容 | 依据 |
| --- | --- | --- | --- |
| V0.1 | 2026-11-03 ～ 2026-11-24 | 初稿：单门店 B/S 分层（Controller → Service → DAO → MySQL → JSP）、Servlet 阶段包结构、状态机初版 | 实验一～三；提交 `a410087`、`b0746c6` |
| V0.2 | 2026-11-25 ～ 2026-11-26 | 复评修正：Web 层由 Servlet 迁移为 Struts 2 Action，补拦截器栈与权限矩阵、房间模块、预约改期事务与两侧名额同步设计 | 实验四、实验五；提交 `9be2581`、`e434719`、`f19e052` |
| V1.0 | 2026-11-30 ～ 2026-12-01 | 与实现对齐：补 `SecurityFilter` / `AccessLogFilter`、`/health` 排除规则、配置外置与登录限流/回跳设计 | `docs/final-audit.md`；提交 `595346b`、`a87ff2c`、`64fba8c`、`642dd32` |
| V1.1 | 2026-12-28 | 按课程设计考核大纲补全为正式架构设计说明书：增加技术选型与备选方案取舍依据、扩展性分析（新增一类业务的改动面）、非功能设计对应表、文档与代码一致性核对表 | 考核大纲环节五；整改见 [docs/iteration-log.md](iteration-log.md) |
| V1.2 | 2026-12-28 | 新增 5.7 节“数据库连接池设计”，替换“未接连接池”的旧限制说明，与 `util/Database.java` 实现对齐 | 平台第一次评语（架构与数据库文档第 2 条）；流程见 `docs/iteration-log.md` 第 8 节 |
| V1.3 | 2026-12-30 | 5.7 节配置读取改为四级优先级（环境变量 > `db.properties` / `-Dscriptbooking.config` > `db.pool.properties` 随包默认 > 代码兜底），说明 `db.pool.properties` 为连接池参数配置文件；补分页收敛工具 `util.Page#clampPage`；单测计数 20 → 24（新增 `util.PageTest` 4 个边界用例） | 平台第二次评语（架构与数据库文档第 2 条、可演示性第 1 条）；流程见 `docs/iteration-log.md` 第 9 节 |
| V1.4 | 2026-12-30 | 5.7 节改为“`db.pool.properties` 唯一默认来源、`Database.java` 零硬编码默认值、缺项快速失败”，补 `db.pool.validateTimeoutSeconds` 与 `DB_POOL_VALIDATE_TIMEOUT_SECONDS`；4 节增补 Struts 2.5.26 与 JDK 8 / Servlet 4.0 / Tomcat 9 的兼容性说明；5.8 节补分页参数命名统一（`pageSize`）与调用链小节 | 平台第三轮评语（需求 1、架构与数据库 2、功能实现 1、接口一致性 1/2、答辩准备 2）；见 `docs/iteration-log.md` 第 10 节 |

> 说明：V0.2 的“Servlet → Struts 2”是原仓库实际发生的架构迁移（提交 `b0746c6` 及后续提交），本文按迁移后的代码为准；V1.1 补齐此前文档缺失的选型依据与一致性核对，不改变实现。

## 1. 设计目标与约束

**第一约束是课程基线**：必须使用 Java EE 8（`javax.servlet.*`）、JSP、JDBC、MySQL 8 与 Tomcat 9，不引入 Spring Boot、Jakarta EE 9+ 或 Tomcat 10+。所有选型都在此约束内比较，而不是先选框架再找理由。

| 目标 | 设计应对 | 验证方式 |
| --- | --- | --- |
| 业务规则正确、不被前端绕过 | 规则集中在 Service，Action 只做参数绑定与转发；数据库约束兜底 | 代码核验 + 页面直接 POST 测试 |
| 余位与预约强一致 | 场次行锁 + 单事务更新预约与 `booked_count` | 事务代码核验 + 对账 SQL |
| 分层清晰、职责单一 | 包按层划分，依赖方向固定为 action → service → dao → model/util | 包结构与 import 检查 |
| 可复现部署 | WAR + 独立 Tomcat 实例，端口/上下文/口令外置，`/health` 探活 | `DEPLOY.md`、`deploy/verify.sh` |
| 可维护、可留痕 | 关键写操作同事务写 `sys_operation_log`；AI 输出留档审查 | 日志表、`docs/ai-draft/`、`docs/ai-review.md` |

## 2. 总体架构

### 2.1 分层与请求链路

```
浏览器（JSP + 原生 CSS/JS + 本地 ECharts）
   │  HTTP（POST 写操作带 CSRF Token）
   ▼
SecurityFilter        编码 UTF-8、安全响应头、静态资源缓存头、/uploads/** 与 /lab3/** 登录保护
AccessLogFilter       非静态请求的方法、路径、状态码、耗时、会话状态
   ▼
StrutsPrepareAndExecuteFilter（struts.xml：publicStack / playerStack / managementStack / staffStack / managerStack / managerUploadStack / adminStack）
   │  AuthInterceptor：登录校验、角色校验、POST CSRF 恒定时间比较
   ▼
Action（action/*Action.java）        读参数、调 Service、设请求属性、转发或重定向
   ▼
Service（service/*Service.java）     服务端校验、归属校验、状态机、事务边界、操作日志
   ▼
DAO（dao/*Dao.java）                 JDBC + PreparedStatement + 结果集映射（JdbcMapping）
   ▼
MySQL 8（9 张表，InnoDB / utf8mb4）
   ▲
JSP 视图（/WEB-INF/views，JSTL + EL，不直接访问）     JSON 接口（/admin/api/stats）、HealthServlet（/health，绕过 Struts）
```

各层职责与禁止事项：

| 包 | 职责 | 不允许 |
| --- | --- | --- |
| `filter` | `SecurityFilter`（编码、安全头、缓存头、受保护静态资源）、`AccessLogFilter`（访问日志） | 不承载业务规则 |
| `interceptor` | `AuthInterceptor`：登录、角色（`roles` 参数按路由配置）、CSRF | 不做本人归属判断（由 Service 做） |
| `action` | 参数绑定与校验入口、调用 Service、设置请求属性、返回结果名 / `redirectUrl` | 不拼 SQL、不写事务、不做最终授权判断 |
| `service` | 业务规则、归属校验、状态流转、事务与日志、抛 `BusinessException` | 不依赖 `HttpServletRequest`（登录限流除外，仅取 IP 与 session 标识由 Action 传入） |
| `dao` | SQL 与 ResultSet 映射，全部 `PreparedStatement` | 不写事务控制、不写业务判断 |
| `model` | `User`、`ScriptBook`、`Room`、`PlaySession`、`Booking`、`Review`、`OperationLog`、`Metric`、`Page` | 不含持久化逻辑 |
| `util` | `Database`（连接与配置）、`DbErrors`、`Validators`、`LoginThrottle`、`WebUtil`、`CodeGenerator`、`Sets`（JDK 8 集合兼容）、`Page` | — |
| `web` | `HealthServlet`：进程 + 数据库连通性，JSON 输出；经 `struts.action.excludePattern=/health.*` 放行 | 不经 Struts |
| `exception` | `BusinessException`（携带用户可读中文原因） | 不暴露 SQL / 堆栈 |

### 2.2 包结构（源码实测）

`src/main/java/com/example/scriptbooking/` 共 51 个类：`action` 14、`service` 7、`dao` 9、`model` 8、`util` 8、`filter` 2、`interceptor` 1、`web` 1、`exception` 1；`src/main/webapp` 下 JSP/JSPF 35 个；`src/test/java` 下 5 个测试类、24 个 `@Test`（`ValidatorsTest` 3、`RegistrationValidationTest` 7、`LoginThrottleTest` 5、`WebUtilTest` 5、`PageTest` 4）。

### 2.3 路由与权限拦截栈

按 `struts.xml` 配置（详见 [接口清单](routes.md)）：

| 栈 | 允许角色 | 用于 |
| --- | --- | --- |
| `publicStack` | 不校验角色（登录态与 CSRF 通用检查仍生效） | 登录、注册、协议页、前台目录、详情 |
| `playerStack` | `PLAYER` | 预约创建/详情/取消/改期、我的预约、我的评价、评价提交 |
| `managementStack` | `ADMIN / MANAGER / STAFF / VIEWER` | 报表页、报表 JSON、房间只读列表 |
| `staffStack` | `ADMIN / MANAGER / STAFF` | 预约列表/详情/状态核销 |
| `managerStack` | `ADMIN / MANAGER` | 剧本、房间、场次、评价审核、日志 |
| `managerUploadStack` | `ADMIN / MANAGER`，单文件上限 2MB | 剧本保存（含封面上传） |
| `adminStack` | `ADMIN` | 用户列表与启停 |

授权分两层：拦截器按路由做角色拦截（未登录跳 `/login` 并记录回跳，角色不足渲染 403）；Service 再校验数据归属（预约/评价是否本人）与业务状态。前端隐藏按钮不作为权限依据。

## 3. 模块划分与职责

| 模块 | Action / 入口 | Service | DAO | 需求编号 |
| --- | --- | --- | --- | --- |
| 认证与账号 | `AuthAction`（`/login`、`/logout`）、`RegisterAction`（`/register`）、`LegalAction`（`/terms`、`/privacy`） | `AuthService`、`LoginThrottle` | `UserDao`、`OperationLogDao` | FR-01 ～ FR-05 |
| 前台目录 | `CatalogAction`（`/scripts`、`/scripts/detail`、`/sessions`、`/sessions/detail`） | 无（只读查询直连 DAO，无状态变更） | `ScriptBookDao`、`SessionDao`、`ReviewDao` | FR-06 ～ FR-09 |
| 剧本 | `AdminScriptAction`（`/admin/scripts`、`form`、`save`、`status`） | `ScriptService` | `ScriptBookDao` | FR-19 ～ FR-21 |
| 房间 | `AdminRoomAction`（`/admin/rooms`、`form`、`save`、`status`） | `RoomService` | `RoomDao` | FR-22 ～ FR-24 |
| 场次 | `AdminSessionAction`（`/admin/sessions`、`form`、`save`、`cancel`） | `SessionService` | `SessionDao`、`BookingDao`、`RoomDao` | FR-25 ～ FR-27 |
| 预约 | `BookingAction`（`/bookings/create`、`detail`、`cancel`、`reschedule`、`/my/bookings`）、`AdminBookingAction`（`/admin/bookings`、`detail`、`status`） | `BookingService` | `BookingDao`、`SessionDao` | FR-10 ～ FR-14、FR-28 ～ FR-29 |
| 评价 | `ReviewAction`（`/my/reviews`、`/reviews/create`）、`AdminReviewAction`（`/admin/reviews`、`moderate`） | `ReviewService` | `ReviewDao`、`BookingDao` | FR-15 ～ FR-17、FR-30 |
| 后台报表与日志 | `AdminAction`（`/admin/dashboard`、`users`、`users/status`、`logs`）、`StatsAction`（`/admin/api/stats`） | `AdminService` | 用户、预约、场次、评价、日志 DAO | FR-18、FR-31、FR-32 |
| 健康检查 | `HealthServlet`（`/health`） | — | `Database` 连通性检查 | FR-33 |

## 4. 技术选型与取舍

选型以“课程基线 + 本项目规模（单门店、教学环境、单人开发）+ 可解释性”为准则。下表给出每个决策点的备选方案与放弃理由。

| # | 决策点 | 备选方案 | 最终选择 | 选择依据 / 放弃理由 |
| --- | --- | --- | --- | --- |
| 1 | Web 框架 | Servlet + JSP 手写路由；Struts 2.5；Spring MVC；Spring Boot 3 | **Struts 2.5.26** | 课程要求 Java EE 8 且允许 Struts 2；相比手写 Servlet，Action 映射、拦截器栈（权限复用）和参数绑定省去大量样板，权限可按栈配置而非每个 Servlet 重复判断。Spring MVC 需额外引入 Spring 上下文，学习与排障成本高于课程收益；Spring Boot 3 / Tomcat 10 已切换到 `jakarta.*`，违反基线 |
| 2 | 视图层 | JSP + JSTL + EL；Thymeleaf；Vue 前后端分离 | **JSP + JSTL 1.2 + EL** | JSP 属于 Java EE 8 原生视图，与 Struts Action 转发模型直接配合；JSTL 的 `<c:out>` 默认转义，XSS 防护成本低。前后端分离会引入前端工程与跨域/令牌复杂度，对 9 张表的管理系统收益有限 |
| 3 | 持久层 | 原生 JDBC；MyBatis；JPA/Hibernate | **原生 JDBC + `PreparedStatement` + 手写 DAO** | 本项目 SQL 不多但事务与行锁语义关键（`SELECT ... FOR UPDATE`、条件更新、生成列唯一约束），手写 JDBC 能精确控制每条 SQL 与事务边界，不引入 ORM 隐式 SQL；MyBatis 虽可映射 SQL，但需新增依赖与配置文件，课程已明确要求体现 JDBC 分层与防注入 |
| 4 | 数据库 | MySQL 8；H2；PostgreSQL | **MySQL 8 / InnoDB / utf8mb4** | 课程指定；需要 CHECK 约束、生成列与唯一索引（`active_user_session` 条件唯一预约）、行锁与 `DECIMAL` 金额，MySQL 8 均原生支持 |
| 5 | 运行容器 | Tomcat 9；Tomcat 10+；Jetty | **Tomcat 9.0.x** | Servlet 4.0 / JSP 2.3 对应 `javax.*` 命名空间，符合基线；Tomcat 10+ 已迁移至 `jakarta.*`，直接排除 |
| 6 | 口令存储 | 明文；MD5/SHA 摘要；BCrypt | **jBCrypt（cost 10）** | 加盐慢哈希抗彩虹表与离线爆破；cost 10 在登录体验与安全性之间平衡；BCrypt 自带盐，不额外设计盐字段 |
| 7 | 登录限流 | 不限制；数据库计数；JVM 内存（`LoginThrottle`）；Redis | **JVM 内存计数 + 审计日志** | 单实例教学部署，内存计数无额外依赖，锁定期内不查库、不校验密码，可防止撞库和拖慢 BCrypt；多实例会按实例独立，已列入 [已知限制](known-limitations.md) 并注明生产可用 Redis 或网关限流 |
| 8 | 会话与 CSRF | Cookie 存状态；`HttpSession`；JWT | **`HttpSession` + Session 内 CSRF Token** | 服务端会话可登录后 `changeSessionId()` 防会话固定、注销 `invalidate()`；JWT 无法主动失效，对本项目过重；CSRF Token 为 256 位随机值，POST 恒定时间比较，覆盖所有写操作 |
| 9 | 图表 | 服务端渲染图片；CDN ECharts；本地 ECharts | **本地 ECharts + `/admin/api/stats` JSON** | 数据与视图分离，图表脚本放仓库内本地加载，无外网也能演示答辩；CDN 在离线或网络受限时不可用 |
| 10 | 构建与测试 | Maven；Gradle；手工 IDE 构建 | **Maven + JUnit 5** | 课程常用、依赖与生命周期清晰；`mvn clean package` 可重复构建并跑 24 个单测，WAR 命名固定为 `script-booking-system.war`；JUnit 5（Jupiter）用于校验规则、登录限流与回跳白名单 |
| 11 | 部署形态 | 直接丢进 Tomcat `webapps`；独立 Tomcat 实例 + 外置配置；Docker Compose | **独立 Tomcat 9 实例（主路线），Docker 留作备选** | 独立实例可把端口、上下文路径、数据库口令通过 `setenv` 与环境变量外置，`.env` 与 `db.properties` 不入库，且不占用全局 `CATALINA_HOME`；Docker 在本机因 WSL 被安全策略禁用无法实跑，只保留配置不写成已验证 |
| 12 | 架构风格 | 单体分层；微服务；DDD 四层 | **单体分层（action / service / dao / model）** | 业务规模小（9 张表）、单门店部署，微服务带来网络与运维成本，与课程目标不符；按层分包已能满足职责分离与权限/校验集中；后续若拆分模块，现有包边界可作为拆分线 |

> **Struts 2.5.26 版本选型说明（兼容性考量）**：课程基线同时固定了 JDK 8、Servlet 4.0（`javax.servlet.*`）、JSP 2.3、Tomcat 9 与 Java EE 8。Struts 2.5.26 属于 2.5.x 线，使用 `javax.servlet` 命名空间，`struts2-core` 的传递依赖（OGNL、FreeMarker、XDOCLET 等）均可在 JDK 8 上运行，`struts.action.extension=",action"` 与 `struts.action.excludePattern=/health.*` 的行为在本仓库已实测（Tomcat 9.0.122）；其拦截器栈（`publicStack` 等 7 套）与 JSP 标签 URI 均按 `javax` 版 JSTL 1.2 验证通过。未选 Struts 2.6/2.7：2.6 起对 OGNL 与参数注入的默认限制、部分 API 与依赖版本有调整，需要重新回归全部 Action 与拦截器配置；2.7/Struts 7 已转向 `jakarta.*`，与 Tomcat 9 基线不兼容。选型固定 2.5.26 并锁定在 `pom.xml`，升级需整体回归，属于后续维护项，不影响本课程设计的基线合规与可复现性。

## 5. 关键设计

### 5.1 状态机

- **场次**：表单允许 `DRAFT` / `OPEN` / `CLOSED` / `IN_PROGRESS` / `COMPLETED`；`CANCELLED` 只能由 `/admin/sessions/cancel` 进入，取消时锁定场次并在同一事务中取消关联 `CONFIRMED` / `CHECKED_IN` 预约、清零有效容量、写日志。
- **预约**：创建 → `CONFIRMED`；玩家取消 `CONFIRMED` → `CANCELLED_BY_PLAYER`（仅本人、开演前）；到店 `CONFIRMED` → `CHECKED_IN`；未到店 `CONFIRMED` → `NO_SHOW`（仅开演后）；完成 `CHECKED_IN` → `COMPLETED`（仅场次结束后）；门店取消场次 → `CANCELLED_BY_STORE`。有效占位状态为 `CONFIRMED` / `CHECKED_IN`。
- **评价**：首次提交 → `PENDING`；仅 `PENDING` 允许作者修改；审核 → `PUBLISHED` 或 `HIDDEN`，必须填写原因与审核人；公开平均分只统计 `PUBLISHED`。

规则细则见 [需求规格说明书第 4、5 节](requirements.md)。

### 5.2 事务与并发容量

`BookingService.create` 的事务顺序：

1. 关闭自动提交；
2. `SELECT ... FOR UPDATE` 锁定 `play_session` 行；
3. 在锁内复查场次 `OPEN`、开始时间、剧本人数上限与剩余容量；
4. 同一连接内检查玩家在该场次是否已有有效预约；
5. 插入 `booking`；
6. 条件更新 `booked_count`，由 `0 <= booked_count <= capacity` 的 CHECK 兜底；
7. 写 `sys_operation_log` 后提交；任何异常整体回滚。

取消、改期（原场次 −N、目标场次 +N、改挂 `session_id`、记录 `original_session_id` 与 `reschedule_count`）、场次取消、未到店、完成等所有改变有效占位的操作，都与日志在同一事务中提交或回滚。`sql/check_booking_capacity.sql` 用于核对 `booked_count` 与有效预约人数之和。

**取舍**：没有使用应用层缓存或消息队列，余位以数据库 `booked_count` 为唯一事实来源，行锁串行化同一场次的并发下单；代价是热点场次吞吐受限于单行锁，但对单门店教学规模足够，且避免缓存与数据库不一致问题。

### 5.3 拼场规则

允许拼场：单个订单 1 人起约，不强制订单达到剧本最少人数；场次容量须在剧本人数范围内，全部有效订单人数之和不得超过容量；是否达到开本最少人数由门店人工确认，不提供自动成团/解散任务（现状与取舍见需求文档第 8 节）。

### 5.4 安全设计

| 风险 | 措施 | 落点 |
| --- | --- | --- |
| SQL 注入 | 全部 `PreparedStatement` 参数绑定；动态筛选条件用占位符拼接，不拼用户输入 | `dao/*Dao.java` |
| XSS | JSP 输出统一 `<c:out>`（或 EL 在 JSP 中的转义输出）；评价内容不按原始 HTML 渲染；`SecurityFilter` 下发 CSP | `views/**`、`SecurityFilter` |
| CSRF | 写操作全部 POST；Session 内 256 位随机 Token；`AuthInterceptor` 恒定时间比较；拦截失败拒绝请求 | `AuthInterceptor` |
| 会话固定 / 会话泄露 | 登录成功 `changeSessionId()`；注销 `invalidate()`；Cookie 设 HttpOnly；30 分钟会话超时 | `AuthService`、`web.xml` |
| 水平越权（IDOR） | 预约、评价操作强制传当前用户 ID，Service 校验 `booking.userId == 当前用户`；前端隐藏按钮不作为依据 | `BookingService`、`ReviewService` |
| 垂直越权 | Struts 拦截栈按路由限定角色；`roles` 不满足渲染 403 | `struts.xml`、`AuthInterceptor` |
| 暴力破解 / 撞库 | 按「账号 + IP」10 分钟内 5 次失败锁定 5 分钟；锁定期内不查库、不校验密码；锁定时刻写 `LOGIN_LOCKED` 审计 | `LoginThrottle`、`AuthService` |
| 开放重定向 | 登录回跳参数经站内白名单校验，拒绝 `//host`、绝对 URL、反斜杠与换行 | `WebUtil.safeNext`、`AuthInterceptor` |
| 文件上传 | 单文件 ≤ 2MB；仅 jpg/png/webp/gif/svg；服务端随机重命名后保存至 `/uploads/covers/`；`/uploads/**` 需登录访问 | `AdminScriptAction`、`SecurityFilter`、`struts.xml` |
| 敏感信息泄露 | 密码只存 BCrypt 哈希；`db.properties` 与 `.env` 不入库（仅保留 `.example`）；错误页不输出堆栈、SQL 与服务器路径；日志键名脱敏 | `validators`/`AuthService`、`.gitignore`、`error/*` |
| 点击劫持 / 嗅探 | 响应头 `X-Frame-Options`、`X-Content-Type-Options`、`Referrer-Policy`、CSP | `SecurityFilter` |

### 5.5 异常与错误处理

- 业务异常统一抛 `BusinessException`（中文可读原因），由 Action 捕获后回填表单字段错误或 flash 消息，不落库；
- 未被捕获的异常由 `struts.xml` 全局异常映射渲染 `error.jsp`，不输出堆栈、SQL、路径；
- 未知路由返回 404；无权限渲染 403；参数错误返回表单提示或 400；
- DAO 层异常经 `DbErrors.fail` 包装为运行时异常，保留原因但不直接展示给用户；
- 数据库连接失败时 `/health` 返回 503（`database=DOWN`），便于部署脚本判定。

### 5.6 时间、编码与 JDK 8 适配

- 应用与 JDBC URL 默认 `Asia/Shanghai`；生产部署要求 JVM、Tomcat 与 MySQL 时区一致；
- 全链路 UTF-8：`SecurityFilter` 设置请求/响应编码，`struts.i18n.encoding=UTF-8`，页面 `pageEncoding`；
- 编译级别 1.8：`pom.xml` 用自定义属性 `java.version=1.8` 配置 `source/target`（不使用 JDK 9+ 的 `release` 参数，避免被全局 Maven 配置覆盖）；
- 不使用 Java 9+ API：`Set.of` 由 `util.Sets.of` 替代，`String.isBlank` 由 `trim().isEmpty()` 替代；
- 依赖版本均兼容 JDK 8：MySQL Connector/J 8.0.33、JUnit Jupiter 5.10.3、Servlet API 4.0.1、JSP API 2.3.3、JSTL 1.2、jBCrypt 0.4、Struts 2.5.26；
- 字节码经 `javap` 核验为 major version 52。

### 5.7 数据库连接池设计（`util/Database.java`）

为在不引入第三方依赖的前提下避免每次请求都新建物理连接，`util/Database.java` 内置了一个轻量连接池，**对 DAO / Service 保持原有调用方式不变**（仍是 `try (Connection c = Database.getConnection())`）：

| 设计点 | 实现 | 说明 |
| --- | --- | --- |
| 配置读取 | 环境变量（`DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` / `DB_POOL_VALIDATE_TIMEOUT_SECONDS`）> `db.properties`（或 `-Dscriptbooking.config` 外部文件）> `db.pool.properties`（`src/main/resources/` 随 WAR 打包的**唯一默认来源**） | **`Database.java` 内不保留任何默认数值或连接串**：连接池 `db.pool.max` / `db.pool.timeoutMs` / `db.pool.validateTimeoutSeconds` 与连接参数 `db.driver` / `db.url` / `db.username` / `db.password` 全部来自 `db.pool.properties`（可被外部配置或环境变量覆盖）；`db.pool.*` 与 `db.driver` 缺项、非数字或 `<= 0` 时由 `required()` / `positiveInt()` 在类加载阶段抛出 `IllegalStateException` / `ExceptionInInitializerError`（快速失败），`db.url` / `db.username` / `db.password` 在首次建立物理连接时按同样规则校验（`password` 允许空串但键必须存在）；错误信息包含缺失的环境变量名与配置键；`db.pool.properties` 随 WAR 位于 `WEB-INF/classes/` |
| 借出 | 优先 `IDLE.poll()` 复用空闲连接；空闲为空且 `CREATED < MAX` 时新建；已达上限则 `poll(timeout)` 等待 | 借出前 `isValid(validateTimeoutSeconds)` 校验（秒数来自配置，默认 2），失效连接丢弃并递减计数 |
| 池满处理 | 等待超过 `timeoutMs` 抛 `SQLException` → 包装为 `BusinessException("数据库连接繁忙：...")` | 避免高并发下请求线程无限等待；`DbErrors` 与全局异常处理照旧生效 |
| 归还 | 动态代理拦截 `Connection.close()`：回滚未提交事务 → 恢复 `autoCommit=true` → 放回 `IDLE` | DAO 的 try-with-resources 无需改动；重复 `close()` 幂等；归还后再使用代理会抛 `SQLException` |
| 事务兼容 | `BookingService` / `SessionService` / `ReviewService` 在 `setAutoCommit(false)` 的事务连接上 `close()` 时自动回滚并复位 | 未提交事务不会被下一个借用者看到 |
| 释放 | JVM 退出钩子调用 `Database.shutdown()` 关闭空闲连接；`createdCount()` / `idleCount()` / `maxPoolSize()` 供健康检查与排障 | 进程退出不泄漏数据库连接 |
| 生产演进 | 保持 `Database.getConnection()` 门面不变，可替换为 Tomcat JNDI DataSource / HikariCP | 影响面集中在单个类 |

一致性核对：`Database.java` 完整实现上述逻辑（`loadPoolDefaults()` 读 `db.pool.properties`、`required()` 必填校验、`positiveInt/positiveLong` 严格解析、借出、归还、丢弃、代理、关闭钩子、计数方法，全类无连接池默认数值与连接串字面量）；`db.pool.properties` 随 WAR 打包到 `WEB-INF/classes/`（含 `db.pool.max=10`、`db.pool.timeoutMs=5000`、`db.pool.validateTimeoutSeconds=2` 与本地连接默认值）；`db.properties.example` 列出连接池配置项并注明“`db.pool.properties` 是唯一默认来源、代码无兜底”；`DEPLOY.md` 第 6 节给出 `db.pool.properties` / `db.properties` / `DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` / `DB_POOL_VALIDATE_TIMEOUT_SECONDS` 的配置来源与覆盖顺序。

### 5.8 列表分页与越界收敛（`util/Page`）

所有后台列表（房间、场次、预约、评价、剧本、用户、操作日志）共用同一套分页约定：

| 设计点 | 实现 | 说明 |
| --- | --- | --- |
| 分页模型 | `util/Page<T>`：`items`、`total`、`page`、`pageSize`、`totalPages`、`hasPrevious` / `hasNext` | 构造时对 `total` 取 `Math.max(0L, total)`、`pageSize <= 0` 归一为 1，并调用 `clampPage(page, pageSize, total)` |
| 越界页码收敛 | `Page.clampPage(int requestedPage, int pageSize, long total)`：`total == 0` → 返回 1；否则收敛到 `[1, totalPages]` | DAO 先查 `COUNT(*)`，再用收敛后的页码计算 `OFFSET` 并写入 `Page.page`，避免“页码越界时列表为空、页码仍显示越界值” |
| 每页条数白名单 | `AdminRoomAction.resolvePageSize()`：仅接受 10 / 20 / 50，其余（含 `99`、`0`、负数、空串、非数字）回落 10；`pageSize` 按 `String` 绑定，避免类型转换异常；页面用 `selectedPageSize` 回显归一后的值，`pagination.jspf` 翻页链接携带归一后的 `pageSize` | 防止任意 `pageSize` 拉全表与非法输入导致 500；`page` 在 `BaseAction` 中按 `String` 绑定，`pageNo()` 对空/负数/非数字回落 1 并封顶 100000 |
| 视图组件 | `views/common/pagination.jspf`：上一页 / 下一页 / 页码 / 总数，基于 `Page` 的只读属性 | 各列表页 `<%@ include %>` 复用，无脚本片段 |
| 测试 | `util/PageTest`：越界页码收敛到末页、0 / 负页码归一为 1、空结果停在第 1 页、非法 `pageSize` 回落 1 | 4 个用例，`mvn test` 通过；页面级交互用例见 `docs/iteration-log.md` 5.4 节 PG-01 ～ PG-08 与 `docs/test-report.md` TC-F-13 |

### 5.9 调用链与异常处理（JSP 表单 → Struts Action → Service → DAO）

**（1）分页查询调用链（GET `/admin/rooms?keyword=房&pageSize=10&page=2`）**

| 步骤 | 组件 / 位置 | 做了什么 | 关键点 |
| --- | --- | --- | --- |
| 1 | `views/admin/rooms.jsp` 筛选表单 `<form method="get" action=".../admin/rooms">` | 提交 `keyword`、`status`、`pageSize` 三个查询参数；分页条 `views/common/pagination.jspf` 生成 `?page=2&keyword=房&pageSize=10` | 表单字段名与后端 setter 同名：`pageSize`（**不使用 `limit`**），`keyword`/`status` 原样回显 |
| 2 | `SecurityFilter` → Struts 过滤器 | UTF-8 编码、安全响应头；`GET /admin/rooms` 经 `managementStack` 的 `AuthInterceptor` 校验已登录且角色为 ADMIN / MANAGER / STAFF / VIEWER | 未登录 → 302 `/login`；角色不足 → 403 `error/403.jsp`，不进入 Action |
| 3 | `AdminRoomAction` 参数绑定 | Struts 按请求参数名调用 `setKeyword`、`setStatus`、`setPageSize(String)`；`page` 在 `BaseAction` 中同样按 `String` 绑定（避免 `?page=abc` / `?pageSize=abc` 在 Struts 类型转换阶段失败返回 500） | 绑定层不做类型转换；合法性判定集中在 `pageNo()` 与 `resolvePageSize()`，任何非法值都有明确回落值，不进入异常页 |
| 4 | `AdminRoomAction#list()` | `roomDao.findPage(keyword, status, pageNo(), resolvePageSize())`；`pageNo()` 将 `page` 归一为 `1..100000`，`resolvePageSize()` 白名单 10/20/50，其余回落 10 | 两个收敛都在 Action 层完成，DAO 收到的 `pageSize` 必为白名单值 |
| 5 | `RoomDao#findPage` | 先 `SELECT COUNT(*)`（`bindFilter` 绑定 `?='' OR ... LIKE CONCAT('%',?,'%')`）；`Page.clampPage(page, pageSize, total)` 把越界页码收敛到 `[1, totalPages]`；再 `LIMIT ? OFFSET ?` 用 `PreparedStatement.setInt` 绑定 `pageSize` 与 `(currentPage-1)*pageSize` | 参数命名与 SQL 占位符全部走 `PreparedStatement`，无字符串拼接；`SQLException` → `DbErrors.fail("查询房间列表失败", e)` 转 `BusinessException` |
| 6 | `Page<Room>` → `AdminRoomAction.result` → `rooms.jsp` | JSTL `<c:forEach items="${result.items}">` 输出行；`pagination.jspf` 用 `result.page/totalPages/hasPrevious/hasNext` 渲染并将 `param.pageSize` 带入下一页链接 | 页面只读属性，不重新查库；非法 `page=99` 时显示收敛后的第 2 页而不是空列表 |

**（2）表单提交调用链（POST `/admin/rooms/save` 保存房间）**

1. `views/admin/room-form.jsp` 提交 `POST`，隐藏域携带 `sessionScope.csrfToken`，字段 `roomCode/roomName/capacity/location/status/note`；有文件上传的剧本封面走 `managerUploadStack`（`multipart/form-data`，≤ 2MB）。
2. `SecurityFilter` 设置编码与安全头 → Struts 拦截器栈：`AuthInterceptor` 先校验登录与角色（`managerStack` 要求 ADMIN / MANAGER），再对 POST 做 CSRF 恒定时间比较；失败分别返回 `login`（302）或 403。
3. Struts 将请求参数写入 `AdminRoomAction` 的字段（`setId/setRoomCode/...`），调用 `method="save"` → `AdminRoomAction#save()`。
4. `save()` 组装 `Room` 后调用 `roomService.save(room, currentUser(), clientIp())`；`RoomService#save` 先 `validate()`（`Validators.required/range(2,30)/oneOf`），再查重（`RoomDao.codeExists/nameExists`）、已有记录时 `ensureNoUnfinishedSession(...)` 校验未结束排期，最后 `roomDao.insert/update` 并写 `sys_operation_log`。
5. DAO 使用 `try (Connection c = Database.getConnection())` + `PreparedStatement` 执行；连接来自连接池，`close()` 归还并回滚未提交事务。SQL 异常由 `DbErrors.fail(...)` 转成中文可操作提示的 `BusinessException`。
6. 成功：Action `flash("success", "房间保存成功")` + `redirectTo("/admin/rooms/form?id=" + savedId)` 返回 `redirect`（302）。业务异常：`catch (BusinessException e)` → `setError(e.getMessage())`、回填 `room` 返回 `input`，页面在同一表单回显错误并保留已填字段，不写库。
7. 异常路径汇总：`BusinessException` → Action 捕获并回显（表单页 `input` 或 flash + 302）；`AuthInterceptor` 失败 → `login` 结果 302 或 403；`notFound()`/`methodNotAllowed()` → 404/405；未捕获异常（含 `RuntimeException`）→ `struts.xml` 的 `global-exception-mappings`（`java.lang.Throwable → error`）渲染 `error/error.jsp`，不输出堆栈/SQL。

> 改期提交的同构链路（`reschedule.jsp` → `POST /bookings/reschedule` → `playerStack` 登录 + CSRF → `BookingAction#reschedule` → `BookingService#reschedule` 事务 → `BookingDao#reschedule` 条件 UPDATE）见 `docs/defense.md` 6.3 节「调用链专项」。

## 6. 扩展性分析

考核要求回答“新增一类业务需改动多少处”。以“新增一类与房间同级的资源——**剧本主题（theme）管理**”为例，按现有分层需要改动：

| 层 / 文件 | 改动内容 | 是否必须 |
| --- | --- | --- |
| `sql/schema.sql` + `sql/upgrade-theme.sql` | 建表、唯一约束、CHECK | 是 |
| `model/Theme.java` | 实体与字段 | 是 |
| `dao/ThemeDao.java` | `PreparedStatement` 增删改查与分页 | 是 |
| `service/ThemeService.java` | 校验与唯一性检查 | 是 |
| `action/AdminThemeAction.java` | 列表 / 表单 / 保存 / 状态 | 是 |
| `struts.xml` | 新增 `/admin/themes` 包与 `managerStack` | 是 |
| `views/admin/themes.jsp`、`theme-form.jsp` | 列表与表单视图 | 是 |
| `views/common/header.jspf`（后台导航菜单） | 菜单入口 | 是 |
| `docs/routes.md`、`docs/database-design.md` | 接口与库表文档同步 | 是（文档） |

即**业务代码 5 个文件 + 配置 1 处 + 视图 2～3 个 + SQL 1 个**，约 10 处改动，全部属于“新增文件 + 集中注册”，不需要改认证、授权、CSRF、分页、日志、错误处理、会话、过滤器等横切代码。原因：

1. **横切逻辑在拦截器栈与 Action 基类**：新模块直接复用 `managerStack`（登录 + 角色 + CSRF）与 `BaseAction`（参数取整、`redirectTo`、`notFound`/`forbid`/`badRequest` 返回、flash 提示、一次性 token）；
2. **业务规则集中在 Service**：修改既有规则（如改期条件）只改 `BookingService`，Action 与 JSP 不需要跟着改；
3. **SQL 集中在 DAO**：库表字段调整只影响对应 DAO 与模型，不会扩散到视图；
4. **视图按模块分目录**：`/WEB-INF/views/admin/*.jsp`，新增模块不触碰其他页面。

**分层代价**：简单只读页面（如前台目录）不走 Service 而直连 DAO，是为了避免无规则的空转发；一旦该模块出现写操作，应补 Service，这也说明分层是按“是否承担规则/事务”而非机械套模板。

## 7. 非功能需求的设计对应

| 非功能项 | 设计措施 | 证据 |
| --- | --- | --- |
| 安全性 | 见 5.4；`SecurityFilter` + `AuthInterceptor` + 数据库约束三层防护 | `docs/requirements.md` NFR-01/02、`docs/routes.md` |
| 性能 | 列表分页；筛选列建组合索引；静态资源 `Cache-Control: public, max-age=86400`；报表数据单接口 JSON 一次返回；不依赖外部 CDN | 数据库索引见 `database-design.md`；提交 `56286e4` |
| 并发一致性 | 场次行锁 + 单事务；`booked_count` CHECK 兜底；对账脚本 | `BookingService`、`sql/check_booking_capacity.sql` |
| 可靠性 / 可部署 | 独立 Tomcat 实例、配置外置、`/health` 双条件探活、`deploy/verify.sh` 五项检查与失败退出码 | `DEPLOY.md`、`deploy/` |
| 可维护性 | 按层分包、规则集中 Service、关键写操作审计日志、访问日志过滤器 | 包结构、`sys_operation_log`、`AccessLogFilter` |
| 可测试性 | 校验、限流、回跳白名单、分页收敛做成无容器依赖的静态/工具方法，JUnit 5 直接测试（24 个用例，含 `PageTest` 4 个分页边界用例） | `src/test/java` |
| 兼容性 | JDK 8 编译目标 + Java EE 8 命名空间，无 `jakarta.*`；源码检索为 0 | `pom.xml`、`docs/final-audit.md` |
| 可用性 / 无障碍 | 表单错误回显、明确中文提示、响应式布局、键盘可操作；不泄露内部错误 | `views/**`、`BusinessException` |
| 数据可初始化 | `schema.sql`（9 张表）/ `seed.sql` / 6 个 `upgrade-*.sql` 增量脚本 | `sql/` |

## 8. 与代码一致性核对

为回应“架构文档复评修正与代码不一致部分”，下表给出文档关键断言与源码的对应关系（可逐条 grep 核对）：

| 文档断言 | 代码 / 配置证据 | 状态 |
| --- | --- | --- |
| Web 层为 Struts 2 Action（非早期 Servlet） | `src/main/resources/struts.xml`、`action/*Action.java`（14 个） | 已核对 |
| 权限由拦截器栈按路由控制，共 7 个栈 | `struts.xml` `<interceptor-stack>` 7 个 + `<package>` 分组 | 已核对 |
| `AuthInterceptor` 做登录、角色、CSRF 校验 | `interceptor/AuthInterceptor.java` | 已核对 |
| `SecurityFilter` 下发 CSP 等安全头并保护 `/uploads/**` | `filter/SecurityFilter.java` | 已核对 |
| 事务中行锁 + `booked_count` 同事务更新 | `service/BookingService.java`、`dao/SessionDao.java` | 已核对 |
| 条件唯一预约由生成列 `active_user_session` 实现 | `sql/schema.sql` `booking.active_user_session` + `uk_booking_active` | 已核对 |
| 共 9 张表，含 `room` 表 | `sql/schema.sql`（`CREATE TABLE` 9 次） | 已核对 |
| 24 个单测、5 个测试类 | `src/test/java/**`（`@Test` 计数 24，`PageTest` 覆盖越界页码收敛、0/负页码、空结果、非法 pageSize） | 已核对 |
| `/health` 绕过 Struts 由 `HealthServlet` 处理 | `web/HealthServlet.java`、`struts.xml` `struts.action.excludePattern=/health.*` | 已核对 |
| 登录限流为 JVM 内存计数，按账号 + IP | `util/LoginThrottle.java`、`service/AuthService.java` | 已核对 |

**V1.1 修正的前次不一致**：

1. 旧文档仍写 “Servlet Controller / `AuthServlet` / `BookingServlet`”，而代码已迁移为 `AuthAction` / `BookingAction`；本文与 `requirements.md`、`routes.md` 已统一按 Struts 2 Action 描述；
2. 旧路由清单缺 `/register`、`/admin/rooms/**`、`/bookings/reschedule`、`/admin/api/stats`、`/health` 等，已按 `struts.xml` 补齐；
3. 旧数据库文档缺 `room` 表及注册手机号/邮箱、改期字段，已按 `schema.sql` 补齐为 9 张表；
4. 旧已知限制仍写“登录无限流 / 无封面上传 / 无注册”，与实现相反，已删除过期条目并重写为当前真实限制。

## 9. 已知架构限制

- 单实例部署：登录限流计数在 JVM 内存，多实例时各实例独立；
- 封面文件保存在部署目录 `/uploads/covers/`，重新部署会丢失；
- 连接池为自研轻量实现（`util/Database.java`，上限默认 10、无空闲连接收缩与 JMX 指标）；生产可保持门面不变替换为 JNDI DataSource / HikariCP；
- 无后台调度器，场次状态由人工维护；
- 无缓存/消息队列，热点场次下单依赖单行锁串行化；
- 容器化文件配置完整但因开发机禁用 WSL 未实跑，正式路线为独立 Tomcat 9 实例。

完整清单见 [docs/known-limitations.md](known-limitations.md)。
