# AI_LOG · AI 辅助开发使用日志

| 项 | 内容 |
| --- | --- |
| 项目 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 作者 / 学号 | 张兴利 / 24110741080 |
| AI 工具 | CodeBuddy 内置编程助手（对话式代码生成、报错解释、SQL 与 JSP 片段生成） |
| 模型 | DeepSeek-V4.1-Flash |
| 使用周期 | 2026-11 ～ 2026-12 |
| 技术基线 | Java EE 8（`javax.*`）+ Struts 2.5.26 + JSP 2.3 + JSTL 1.2 + JDBC + MySQL 8 + Tomcat 9 + JDK 8 |

## 1. 使用原则与工作流程

**基线约束（每次对话先声明）**

- 只使用 Java EE 8 / `javax.servlet.*`、Struts 2.5、JSP + JSTL 1.2、原生 JDBC、MySQL 8、Tomcat 9；
- 禁止引入 `jakarta.*`、Tomcat 10+、Spring Boot 3、MyBatis / JPA 等越界依赖或框架；
- 一次只要求产出一个文件或一个明确问题，避免大段代码无法逐行核对；
- AI 生成的代码不得直接进入 `src/`，必须先留档、审查、修改并在本机运行验证。

**四段式流程**

1. **Prompt 摘要**：写明任务、输入输出与技术约束；
2. **AI 原始输出**：原样留档到 `docs/ai-draft/`（不参与编译与部署），作为审查证据；
3. **人工审查与修改**：逐行判断基线冲突、安全、正确性、可维护性问题，决定采纳 / 修改 / 拒绝，并写入 [docs/ai-review.md](docs/ai-review.md)；
4. **运行验证**：`mvn test`、部署后页面实测、数据库核对；未验证的结论不写入文档。

**分工原则**

- 交给 AI：样板代码（DAO 字段映射、getter/setter、JSP 表单骨架）、解释异常栈、列举测试边界组合、数据库 DDL 草稿；
- 不由 AI 决定：版本与依赖选型、事务边界与并发控制、权限与归属校验、最终是否采纳；
- 所有对外结论以命令输出或实际页面运行结果为准，不采用 AI 口述的运行结果。

## 2. 使用记录总览

| # | 阶段 | 任务 | Prompt 摘要 | AI 输出要点 | 处置 | 证据 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 实验四 · 房间实体 | 房间 DAO | 用 Java 写一个房间管理的 DAO，支持分页查询和新增房间 | 懒汉式单例 `RoomDao`，`Statement` 字符串拼接 SQL，硬编码连接串与明文密码，手写 `close()` + `printStackTrace()`，字段映射 `roomName` | **修改后采用**；最终实现 `src/main/java/com/example/scriptbooking/dao/RoomDao.java`，AI 草稿 `docs/ai-draft/RoomDao.draft.java`。**关键修改点**：`Statement` 拼串 → `PreparedStatement` 占位符（防 SQL 注入）、`DriverManager` 硬编码连接 → `Database.getConnection()` 连接池、懒汉式单例 → 无状态类直接 `new`、驼峰列名 → 下划线列名、手工 `close()` + `printStackTrace()` → try-with-resources + `DbErrors.fail()`、2 个方法 → 9 个方法。与草稿的 6 点逐项区别：① 去掉单例 `getInstance()`；② 改调 `Database.getConnection()`（连接池，配置走 `db.properties` / 环境变量）；③ `PreparedStatement` + `CONCAT('%',?,'%')`，分页参数由 `bindFilter` 续接下标；④ try-with-resources + `DbErrors.fail()`；⑤ `map(ResultSet)` 用 `room_name` 等下划线列名；⑥ 方法扩为 `findPage/findById/findByName/findAll/codeExists/nameExists/insert/update/updateStatus`。逐点对照表见 `docs/ai-review.md` 3.1 节 | `docs/ai-draft/RoomDao.draft.java`、`docs/ai-review.md` 3.1 节 |
| 2 | 实验四 · 房间实体 | 房间列表 JSP | 写一个带分页和状态标记的房间列表 JSP | scriptlet 中 `RoomDao.getInstance()` 取数、`jakarta.tags.core` URI、`jakarta.servlet.*` 导入 | 拒绝越界部分：删 scriptlet、改 JSTL 1.2 URI、数据由 `AdminRoomAction.list()` 提供 | `docs/ai-draft/rooms.draft.jsp`、`docs/ai-review.md` |
| 3 | 实验四 · 方案讨论 | 房间改名后历史场次处理 | 房间改名后，历史场次里的旧房间名怎么处理 | 建议 `UPDATE play_session SET room_name=? WHERE room_name=?` 级联更新 | 拒绝：跨表改写历史排期、无事务无审计；改为编号与名称创建后只读 | `docs/ai-review.md` |
| 4 | 实验四 · 能力实测 | 生成 `room` 建表 SQL | 按字段写 `room` 表建表语句 | DDL 结构可用，含 `created_at` / `updated_at` 的 `ON UPDATE CURRENT_TIMESTAMP` | 采纳并统一到 `sql/upgrade-room.sql` / `sql/schema.sql` 风格 | `sql/schema.sql` |
| 5 | 实验四 · 能力实测 | 解释编译/运行报错 | 解释 `ClassNotFoundException: jakarta.servlet.http.HttpServletRequest` | 指出包名变更，但建议升级到 Tomcat 10 | 只采纳诊断，拒绝升级建议；改回 `javax.*` 并删除越界 import | `docs/ai-review.md` 第 2 节 |
| 6 | 实验五 · 预约改期（`BookingReschedule`） | 改期功能初稿 | 给预约加改期功能，把 `booking.session_id` 换成新场次 | 直接拼串 `UPDATE booking SET session_id=... WHERE id=...`，返回 `Map`，仅 `printStackTrace()`，`canReschedule` 不接收当前用户且判断写在 JSP | **拒绝并重写**；最终实现 `service/BookingService#reschedule` + `dao/BookingDao#reschedule` + `action/BookingAction#reschedule` + `views/booking/reschedule.jsp`，AI 草稿 `docs/ai-draft/BookingReschedule.draft.java`。**关键修改点**：拼串 UPDATE → `PreparedStatement` 占位符；无事务单条 UPDATE → 事务内「按场次 id 升序锁两侧 → 原场次 −N、目标 +N → 条件 UPDATE 改挂并累加 `reschedule_count` → 写 `BOOKING_RESCHEDULE` 日志」；`void` 返回 + `BusinessException`；服务端归属校验 + 6 条业务规则；try-with-resources 归还连接池。与草稿的逐点对照（分层入口、连接与事务、并发锁序、SQL 写法、权限归属、规则校验、异常与返回值）见 `docs/ai-review.md` **3.2 节** | `docs/ai-draft/BookingReschedule.draft.java`、`docs/ai-review.md` 3.2 节、`BookingService#reschedule` |
| 7 | 实验五 · 预约改期 | 改期名额处理 | 改期时原场次和新场次剩余名额怎么处理 | 回答“改期不影响名额，容量按场次单独算” | 拒绝：原场次名额会被永久占用，且可能掩盖超卖；改为事务内原场次 −N、目标场次 +N，并校验目标余位 | `docs/ai-review.md` 第 2 节第 2、4 条 |
| 8 | 实验五 · 预约改期 | 改期限制条件 | 改期要限制哪些条件 | 只给出“新场次要有余位”，漏掉开演时间、改期次数、同剧本、归属校验 | 拒绝：按业务规则补齐 6 条服务端校验 | `docs/ai-review.md`、`BookingService#reschedule` |
| 9 | 实验五 · 部署 | 部署排查方法 | 部署后页面访问异常怎么快速定位 | 建议先 `curl -I` 看状态码，再决定查代码还是查页面 | 采纳：据此发现本机全局代理劫持导致 502，`--noproxy "*"` 后恢复 200 | 实验五记录 / 本文件第 5 节 |
| 10 | 实验五 · 部署 | 容器化方案 | 用 Docker Compose 一键起应用和数据库 | 建议用 `docker compose up -d --build` 部署 Tomcat 9 + MySQL 8 | 不适用：本机 `wsl.exe` 被安全策略禁用，Docker 引擎无法启动；改用独立 Tomcat 9 实例，`Dockerfile` / `docker-compose.yml` 仅留作备选 | `Dockerfile`、`docker-compose.yml` |
| 11 | 实验六 · 搭档项目部署 | 排查建议 | 搭档项目部署步骤与测试基线 | 建议“先 `mvn clean test` 跑通基线再打包”；给出容器路线建议 | 前者适用于本项目先单测后打包的流程并采纳；容器建议仍因 WSL 不可用而拒绝 | `docs/test-report.md` |
| 12 | 实验七 · 健康检查加固 | `/health` 被 Struts 拦截返回 404 | `/health` 404，AI 建议在 web.xml 的 Struts filter 中加 `excludePattern` init-param | 给出 web.xml init-param 方案 | 不适用：Struts 2.5 只读取 `struts.action.excludePattern` 常量；改到 `struts.xml` 后 200。AI 未意识到空扩展名 action 约定会吃掉无扩展名路径 | `src/main/resources/struts.xml`、`HealthServlet` |
| 13 | 实验七 · 健康检查加固 | 容器内健康检查命令 | 容器健康检查怎么写 | 建议用 `curl -f` | 不适用：`tomcat:9.0-jdk8-temurin` 镜像不保证含 curl/wget；改用 bash `/dev/tcp` 发 HTTP/1.0 请求 | `Dockerfile` |
| 14 | 实验七 · 部署架构 | 是否迁移 Spring Boot 3 | 是否把项目升级到新版本框架 | 多次建议迁移到 Spring Boot 3 / Tomcat 10+ | 拒绝：课程基线固定 Java EE 8 + `javax.*`，迁移需全量改包名、改 Struts 版本并重跑用例 | 实验七部署决策说明 |
| 15 | 实验八 · 交付前自查 | 登录限流单测与回跳白名单边界 | 为登录失败限流、登录后回跳白名单列举测试边界 | 给出阈值前放行、阈值后锁定、成功清零、按 IP/账号隔离、站内路径放行、`//host` / 绝对 URL / 反斜杠 / 换行拒绝等用例 | 采纳为测试设计输入，人工核对实现并落地 | `LoginThrottleTest`、`WebUtilTest` |

> **BookingReschedule 记录定位（回应第三轮评语 AI 使用记录第 1 条）**：本表第 **6、7、8** 条均为预约改期（`BookingReschedule`）的 AI 使用记录——第 6 条为改期功能初稿（含最终实现与草稿的修改要点），第 7 条为“改期名额如何处理”的错误结论及拒绝理由，第 8 条为“改期限制条件”的遗漏及补齐；另见第 3 节第 5、6 条基线/设计冲突、第 4.2 节人工修改对照表与 `docs/ai-review.md` 3.2 节逐点对照。**不存在缺少 BookingReschedule 记录的情况**，此处在总览表后补充索引便于核对。

> 说明：表中“实验四 / 五 / 六 / 七 / 八”为课程设计推进阶段，对应审查与交付文档已随本仓库保留（`docs/ai-review.md`、`docs/final-audit.md` 等）；原始实验报告文档不在本仓库内。

## 3. 基线冲突与处置（AI 输出不可直接使用）

| # | AI 输出 | 冲突点 | 处置 | 验证 |
| --- | --- | --- | --- | --- |
| 1 | `import jakarta.servlet.http.HttpServletRequest` | Tomcat 9 仅提供 `javax.servlet.*`；`jakarta.*` 属 Jakarta EE 9+，编译失败 | 删除该 import，取 IP 改由 `WebUtil.clientIp(javax.servlet.http.HttpServletRequest)` | `mvn clean package` 通过；源码检索 `jakarta` 命中 0 |
| 2 | JSP 中 `uri="jakarta.tags.core"` | JSTL 3.0 URI；本项目 JSTL 1.2 只认 `http://java.sun.com/jsp/jstl/core`，运行时报无法解析绝对 URI | 改回 `javax` 版 URI，与 `common/header.jspf` 一致 | 页面正常渲染，房间列表正常输出 |
| 3 | JSP scriptlet 直连 `RoomDao.getInstance()` 取数 | 绕过 Action → Service → DAO 分层，视图层持有 request 参数 | 拒绝；页面只消费 `${result.items}`，取数交给 `AdminRoomAction.list()` | 列表页与分页链接可用 |
| 4 | 房间改名时级联 `UPDATE play_session SET room_name=?` | 跨表改写历史排期，无事务、无审计；误改后历史订单指向错误房间 | 拒绝；房间编号与名称创建后只读，仅允许改容量 / 位置 / 备注 / 状态 | 编辑页只读字段灰底；服务端强制保留原编号与名称 |
| 5 | 改期用字符串拼接 `UPDATE booking SET session_id=...` | 两个参数均来自请求，存在 SQL 注入；`targetSessionId=1 OR 1=1` 可改全表 | 拒绝；改为 `PreparedStatement` 占位符 + `setLong` 绑定 | SQL 注入用例提交被按字面值处理，未扩大影响 |
| 6 | 改期只更新预约，“名额不用动” | 原场次 `booked_count` 不减、新场次不加，余位与实际人数永久偏离；无事务 | 拒绝；事务内原场次 −N、目标场次 +N、改挂预约、写审计日志四步同提交 | 改期后原场次 2→0、目标场次 0→2，数据库核对一致 |
| 7 | `canReschedule(bookingId, userId)` 不传当前用户，判断写在 JSP `<c:if>` | 水平越权（IDOR）：改 URL 的 `id` 即可改他人预约；前端判断可绕过 | 拒绝；`reschedule(bookingId, userId, targetSessionId, ip)` 强制传当前用户，服务层校验 `snapshot.getUserId() != userId` 直接拒绝 | 他人 `id` 提交被拒 |
| 8 | Spring Boot Actuator / 升级 Tomcat 10 / 迁移 Spring Boot 3 | 破坏 Java EE 8 基线（`javax.*` → `jakarta.*`、引入新框架） | 拒绝；健康检查用自写 `HealthServlet`，继续 Tomcat 9 + Struts 2.5 | `/health` 返回 `status=UP`、`database=UP` |

## 4. 人工修改记录（AI 代码不可直接使用）

### 4.1 房间模块（`RoomDao.draft.java`、`rooms.draft.jsp`）

| # | AI 原始写法 | 人工修改 | 理由 |
| --- | --- | --- | --- |
| 1 | `"... LIKE '%" + keyword + "%'"` 字符串拼接 | `PreparedStatement` + `CONCAT('%',?,'%')` | 防 SQL 注入，复用执行计划 |
| 2 | 硬编码连接串、账号、明文密码 | 调用 `Database.getConnection()`，参数由 `db.properties` / 环境变量提供 | 凭据不得进入代码库 |
| 3 | 手工 `close()`，`catch (Exception) { printStackTrace() }` | try-with-resources + `DbErrors.fail(...)` | 避免异常路径泄漏连接、吞异常导致列表静默为空 |
| 4 | `rs.getString("roomName")` | `rs.getString("room_name")` | 列名须与 DDL 一致，否则运行期报 1054 Unknown column |
| 5 | 懒汉式单例 `getInstance()` | 无状态 DAO，每次 `new` | 无共享状态，单例无必要且需考虑线程安全 |

### 4.2 预约改期（`BookingReschedule.draft.java`）

| # | AI 原始写法 | 人工修改 | 理由 |
| --- | --- | --- | --- |
| 1 | 拼串 UPDATE `booking` | `PreparedStatement` 参数绑定 | 防 SQL 注入 |
| 2 | 只改预约表，名额不动 | `BookingService` 事务内锁原场次与目标场次，两侧 `changeBookedCount`（−N / +N），写日志同提交 | 余位是预约的派生数据，必须同源；`BETWEEN 0 AND capacity` 由库侧兜底 |
| 3 | 归属校验缺失 / JSP 判断 | 服务端强制传入当前用户并校验归属 | 授权必须在服务端 |
| 4 | 返回 `Map<String,Object>` | 返回 `void`，由 Action 组装提示 | 避免字符串 key 猜值，保留类型安全 |
| 5 | 未校验目标场次余位与改期条件 | 补齐 6 条规则：本人、`CONFIRMED`、开演前 2 小时、每笔 1 次、同剧本、目标余位 ≥ 人数 | 满足业务规则并由单测与页面实测覆盖 |

## 5. 部署与运维环节的 AI 建议

| AI 建议 | 判断 | 处置与验证 |
| --- | --- | --- |
| 部署后先用 `curl -I` 拿状态码，再判断是服务问题还是页面问题 | 有用 | 采纳；据此发现本机全局代理劫持导致 502，加 `--noproxy "*"` 后 200 |
| 用 Docker Compose 一键起应用和数据库 | 不适用（本机环境） | 本机 `wsl.exe` 被安全策略禁用，Docker 引擎不可用；改用独立 Tomcat 9 实例部署，容器文件保留为备选 |
| 用 `mvn clean test` 先跑通基线再打包 | 有用 | 采纳；将环境问题与代码问题分离 |
| 在 `web.xml` 的 Struts filter 中加 `excludePattern` init-param 让 `/health` 绕过 Struts | 不适用（框架行为） | Struts 2.5 的 `InitOperations` 只读取常量 `struts.action.excludePattern`；改为 `struts.xml` 常量后 `/health` 返回 200 |
| 容器健康检查用 `curl -f` | 不适用（镜像约束） | `tomcat:9.0-jdk8-temurin` 镜像不保证有 curl/wget；改用 bash `/dev/tcp` 发 HTTP/1.0 请求 |
| 健康检查改用 Spring Boot Actuator，或升级到 Tomcat 10 / Spring Boot 3 | 不适用（基线约束） | 拒绝；自写 `HealthServlet`，保持 Java EE 8 + `javax.*` 基线 |

## 6. 经验总结

1. **可信的部分**：样板代码（DAO 映射、表单骨架）、报错翻译、测试边界列举——答案确定，能被编译器和单测当场证伪。
2. **不可轻信的部分**：版本与依赖判断（默认按 Jakarta EE 9+ / Spring Boot 3 输出）、并发与事务细节（改期名额处理直接给出错误结论）、SQL 拼接与异常处理习惯。这类错误不一定在编译期暴露，往往在部署或并发场景才暴露。
3. **有效的约束**：在 prompt 中显式声明技术基线、一次只产出一个文件、要求逐行可解释；对任何 `import` 与新增依赖先检查是否跨过基线。
4. **验证优先**：所有采纳的改动都经过 `mvn test`、页面实测或数据库核对；AI 给出的运行结果不作为证据。
5. **留痕价值**：保留原始草稿与逐条审查结论（`docs/ai-draft/`、`docs/ai-review.md`），使“AI 写了什么、改了什么、为什么改、改完能否运行”可回查。

## 7. 证据索引

| 文件 / 目录 | 内容 |
| --- | --- |
| [docs/ai-review.md](docs/ai-review.md) | 房间管理、预约改期的 AI 初稿、基线冲突与逐条审查结论 |
| `docs/ai-draft/RoomDao.draft.java` | AI 生成的房间 DAO 原始草稿（不参与编译） |
| `docs/ai-draft/rooms.draft.jsp` | AI 生成的房间列表 JSP 原始草稿（不参与编译） |
| `docs/ai-draft/BookingReschedule.draft.java` | AI 生成的预约改期原始草稿（不参与编译） |
| [docs/requirements.md](docs/requirements.md) | 需求文档（业务规则与验收标准） |
| [docs/development-spec.md](docs/development-spec.md) | 架构与开发设计说明 |
| [docs/database-design.md](docs/database-design.md) | 数据库设计 |
| [docs/final-audit.md](docs/final-audit.md) | 交付前审查记录与证据 |
| [docs/test-report.md](docs/test-report.md) | 测试报告 |
| [DEPLOY.md](DEPLOY.md) | 部署手册（含部署故障分支） |

## 8. 声明

- 本日志记录的 AI 建议、初稿与审查结论均来自实际开发过程，原始 AI 输出保存在于 `docs/ai-draft/`，未做事后美化。
- 所有进入 `src/` 的代码均经人工审查、修改与本地构建 / 运行验证；AI 生成内容未直接作为最终交付。
- 未使用 AI 生成虚假的运行截图、命令输出或测试结果；报告中所有通过结论均对应可复现的命令、单测或页面操作。
