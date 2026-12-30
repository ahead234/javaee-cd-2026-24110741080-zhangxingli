# 雾灯剧场 · 剧本杀场次管理与预约系统

面向单店剧本杀门店的排期与预约系统：后台管剧本、房间、场次、预约与评价，前台供玩家浏览剧本、选场次、下单、改期、评价。课程项目，技术栈固定为 **Java EE 8（`javax.*`）+ Struts 2 + JSP + MySQL 8 + Tomcat 9**，打包为 WAR 部署，不使用 Spring Boot，不使用 Tomcat 10 及以上版本（其 Servlet 命名空间已更换，本项目不适用）。

- 需求文档：[docs/requirements.md](docs/requirements.md)（角色权限、功能需求、业务规则、异常流程、非功能需求、追踪矩阵与验收标准）
- 架构与数据库文档：[docs/development-spec.md](docs/development-spec.md)（架构设计：分层、选型取舍、扩展性、一致性核对）、[docs/database-design.md](docs/database-design.md)（数据库设计：9 张表、范式与索引）、[docs/routes.md](docs/routes.md)（接口清单与权限）
- AI 使用日志：[AI_LOG.md](AI_LOG.md)（AI 工具、使用流程、基线冲突与人工修改记录）
- 评审与整改台账：[docs/iteration-log.md](docs/iteration-log.md)（三次评审、中期检查、整改闭环率）
- 答辩材料：[docs/defense.md](docs/defense.md)（陈述稿、演示脚本、AI 使用说明、质询准备）
- 部署方式：[DEPLOY.md](DEPLOY.md)（从零可复现：独立 Tomcat 实例、端口与路径外置、健康检查）
- 部署脚本清单：[deploy/README.md](deploy/README.md)（[backup-uploads.sh](deploy/backup-uploads.sh) / [backup-uploads.ps1](deploy/backup-uploads.ps1) 上传封面备份、[verify.sh](deploy/verify.sh) / [verify.ps1](deploy/verify.ps1) 部署验证、setenv 与 Tomcat 模板）
- 演示截图：[docs/screenshots/README.md](docs/screenshots/README.md)（21 张真实运行页面截图：房间分页、预约改期连续操作含选中目标场次、状态转换等，含环境与复现步骤）
- 部署交接单：[docs/pair-deploy-handoff.md](docs/pair-deploy-handoff.md)
- 已知限制：[docs/known-limitations.md](docs/known-limitations.md)

## AI 使用声明

本项目在开发过程中使用了 AI 编程助手（CodeBuddy 内置助手，模型 DeepSeek-V4.1-Flash）辅助编码，特此声明：

- **使用范围**：生成样板代码（DAO 字段映射、JSP 表单骨架）、解释编译/运行报错、列举测试边界、SQL/DDL 草稿。版本与依赖选型、事务与并发控制、权限与归属校验、最终是否采纳由本人决定。
- **使用流程**：每次先声明 Java EE 8 基线；AI 原始输出原样留档于 [`docs/ai-draft/`](docs/ai-draft/)（不参与编译）；逐行审查并修改后记入 [`docs/ai-review.md`](docs/ai-review.md)（AI 代码审查记录，其中 3.1 节为 `RoomDao`、3.2 节为 `BookingReschedule` 最终实现与 AI 草稿的逐点对照）；最后经 `mvn test`、页面实测或数据库核对验证。
- **审查记录文件**：[`docs/ai-review.md`](docs/ai-review.md)（房间管理与预约改期两轮审查、基线冲突、人工修改与运行验证）、[`docs/ai-draft/RoomDao.draft.java`](docs/ai-draft/RoomDao.draft.java) / [`docs/ai-draft/rooms.draft.jsp`](docs/ai-draft/rooms.draft.jsp) / [`docs/ai-draft/BookingReschedule.draft.java`](docs/ai-draft/BookingReschedule.draft.java)（初稿留档），全量记录见 [`AI_LOG.md`](AI_LOG.md)。
- **留痕记录**：共 15 条使用记录、8 项基线/设计冲突处置与人工修改对照表，详见 [`AI_LOG.md`](AI_LOG.md)。
- **未采纳示例**：AI 曾建议改期“名额不用动”、生成 `jakarta.*` 包名与 JSTL 3.0 URI、用字符串拼接 SQL、改房间名时级联改写历史场次——均已拒绝并按记录修改。
- **本人责任**：进入 `src/` 的代码均经人工审查、修改与本地验证，AI 生成内容未直接作为最终交付；未使用 AI 整包代做项目，未伪造运行结果、测试数据或提交记录。

## 技术栈

| 层 | 选型 | 说明 |
| --- | --- | --- |
| 运行时 | JDK 8、Tomcat 9.0.x | Servlet 4.0 / JSP 2.3，`javax.servlet.*` |
| Web 框架 | Struts 2.5.26 | 空扩展名约定（`action.extension=",action"`），拦截器做登录与 CSRF 校验 |
| 视图 | JSP + JSTL + EL | 不使用脚本片段拼业务逻辑 |
| 持久层 | JDBC + `PreparedStatement` + 内置轻量连接池 | 手写 DAO，事务边界在 Service 层；`util/Database` 自研连接池，**代码中不保留任何连接池/连接参数默认值**，池参数 `db.pool.max` / `db.pool.timeoutMs` / `db.pool.validateTimeoutSeconds` 与连接参数唯一来自 `src/main/resources/db.pool.properties`（可用 `db.properties` 或 `DB_POOL_MAX` 等环境变量覆盖，缺项/非法值启动即快速失败），无第三方依赖 |
| 数据库 | MySQL 8.0，`utf8mb4` | `booked_count` 与预约同事务更新 |
| 口令 | BCrypt（cost 10） | 不存明文，不存可逆摘要 |
| 构建 / 测试 | Maven 3.8+、JUnit 5 | `mvn clean package` 产出 `target/script-booking-system.war` |
| 前端 | 原生 CSS + 少量原生 JS、ECharts（本地） | 不依赖 CDN，离线可演示 |

## 功能

**玩家端**：注册与登录 → 剧本列表与详情（类型、人数、时长、难度、标签、评分）→ 场次列表（按时间排序、实时余位）→ 提交预约（人数、联系人、手机号）→ 我的预约（详情、取消、改期）→ 评价（仅已完成场次可评，一单一评）。

**管理端**：数据报表（预约状态分布、趋势、热门剧本、评价与场次状态）、剧本管理（含封面上传）、房间管理（可用 / 检修）、场次排期、预约管理（到店、完成、未到店、代客取消）、评价审核、操作日志、用户管理。

**主要业务规则**（均由 Service 层校验，不依赖前端）：

| 规则 | 约束 |
| --- | --- |
| 容量 | 预约人数 ≤ 剧本最多人数 且 ≤ 场次余位；`booked_count` 在事务内更新 |
| 场次可约 | 仅 `OPEN` 且开演时间在当前时间之后 |
| 重复预约 | 同一用户在同一场次只能有一笔有效预约（库级唯一约束兜底） |
| 取消 | 仅 `CONFIRMED` 且开演前可取消，取消后名额归还 |
| 改期 | 仅本人、仅 `CONFIRMED`、开演前 2 小时截止、每笔一次、同剧本、目标余位足够 |
| 排期 | 房间为检修状态不可排期，时间区间不得重叠，容量不得低于已预约人数 |
| 评价 | 仅已完成场次的预约可评价，一单一评，评分 1–5 |
| 登录 | 失败按「账号 + IP」限流：10 分钟内 5 次失败锁定 5 分钟 |

## 角色

| 账号（演示） | 角色 | 可见范围 |
| --- | --- | --- |
| `admin` | 系统管理员 | 全部后台功能 |
| `manager` | 店长 | 剧本、场次、预约、评价 |
| `staff` | 店员 | 现场到店 / 完成 / 未到店 |
| `player` | 玩家 | 前台浏览、预约、评价 |
| `viewer` | 只读用户 | 只读页面 |
| `disabled` | 已禁用玩家 | 无法登录（用于验证拦截） |

演示口令统一为 `123456`，仅用于本地教学，上线前必须清理（见 DEPLOY.md 第 10 节）。

## 本地开发启动

```bash
# 1. 环境：JDK 8、Maven 3.8+、MySQL 8、Tomcat 9
java -version && mvn -v

# 2. 初始化数据库（schema.sql 会 DROP 重建，勿对已有数据的库执行；预期 9 张表）
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/schema.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/seed.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/check_booking_capacity.sql"   # 预期：空结果


# 3. 配置数据库连接（仓库只有 example，真实口令不入库）
cp src/main/resources/db.properties.example src/main/resources/db.properties
#    或改用环境变量：DB_URL / DB_USERNAME / DB_PASSWORD
#    连接池与连接参数默认值全部在 src/main/resources/db.pool.properties（随 WAR 打包，代码无默认值），
#    需要调整时用环境变量 DB_POOL_MAX / DB_POOL_TIMEOUT_MS / DB_POOL_VALIDATE_TIMEOUT_SECONDS
#    或在 db.properties 中覆盖 db.pool.max / db.pool.timeoutMs / db.pool.validateTimeoutSeconds

# 4. 构建并测试
mvn clean package          # 24 个单元测试随构建执行

# 5. 部署到 Tomcat 9
cp target/script-booking-system.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh

# 6. 访问（预期：登录页 200；/health 返回 {"status":"UP","database":{"status":"UP",...}}）
#    http://localhost:8080/script-booking-system/login
#    http://localhost:8080/script-booking-system/health
#    演示账号 admin / manager / staff / player / viewer（口令 123456，见下表）

# 7. 一键验证（预期：5 项 [PASS]，退出码 0）
bash deploy/verify.sh http://127.0.0.1:8080/script-booking-system

# 8. 重新部署前备份已上传封面（详见 DEPLOY.md 5.2）
./deploy/backup-uploads.sh "$CATALINA_HOME/webapps/script-booking-system" ./backup
```

完整部署（独立实例、端口与上下文路径外置、上传封面自动备份脚本、Linux / 容器备选、12 条故障分支）见 **[DEPLOY.md](DEPLOY.md)**。

## 目录结构

```
javaee-cd-2026-24110741080-zhangxingli/
├── pom.xml                 Maven 配置（war，finalName=script-booking-system，编译级别 1.8）
├── README.md               本文件
├── AI_LOG.md               AI 辅助开发使用日志（工具、流程、冲突处置与人工修改）
├── DEPLOY.md               部署手册：从零复现 + 故障分支
├── Dockerfile              容器镜像（备选路线）
├── docker-compose.yml      MySQL 8 + 应用，口令走 .env
├── deploy/                 端口模板、setenv 模板、上下文描述符模板、验证脚本、上传封面备份脚本（清单见 deploy/README.md）
├── docs/                   需求、架构、数据库、接口、测试、评审台账、答辩材料、AI 审查留痕、交接单、演示截图（screenshots/）
├── sql/                    建库建表、演示数据、增量升级脚本
└── src/
    ├── main/java/com/example/scriptbooking/
    │   ├── action/         Struts Action（前台与后台）
    │   ├── service/        业务规则与事务边界
    │   ├── dao/            JDBC 数据访问
    │   ├── filter/         编码、安全响应头、上传目录登录保护
    │   ├── interceptor/    登录、角色、CSRF 校验
    │   ├── model/ util/    实体与工具（校验、分页、限流、连接）
    │   └── web/            HealthServlet（/health）
    ├── main/resources/     struts.xml、db.properties(.example)、db.pool.properties（连接池默认值）
    ├── main/webapp/        JSP 视图、静态资源、WEB-INF/web.xml
    └── test/java/          JUnit 5 单元测试
```

## 配对部署验证

双向部署，两个方向分别记录，不合并表述：

| 方向 | 执行人 | 状态 | 证据 |
| --- | --- | --- | --- |
| 我部署搭档的项目 | 张兴利 → 吴学孟（24110741085）的 `tax-business-mangement` | 已完成 | 实验六：独立实例 `D:\deploy\tomcat-tax`（JDK 11 / 18082），登录页 200，申报—审核闭环落库，金额合计 1,678,000 → 4,203,000 |
| 搭档部署本项目 | 吴学孟 → 本项目 | 已完成 | 实验七：本机独立部署（Windows 11 + JDK 11 + Tomcat 9），`deploy/verify.sh` 五项全过、退出码 0；交接单见 [docs/pair-deploy-handoff.md](docs/pair-deploy-handoff.md) |

两个方向均已闭环。本项目由吴学孟在其本机（Windows 11 + JDK 11 + Tomcat 9）按 `DEPLOY.md` 独立部署成功，
部署后 `deploy/verify.sh` 五项检查全过。整个过程不用我的机器、不看我的运行结果，
只凭仓库里的文档与脚本就能跑起来——这才是这一栏要证明的事。

## 质量与验证

| 项 | 现状 |
| --- | --- |
| 单元测试 | 24 个 / 5 个测试类（校验规则、注册校验、登录限流、回跳白名单、分页边界 `PageTest`），`mvn test` 全绿 |
| 健康检查 | `/health` 进程 + 数据库双条件，任一项异常返回 503 |
| 部署验证 | `deploy/verify.sh` / `verify.ps1` 五项检查，失败退出码 1 |
| 基线合规 | 源码与配置中无 Tomcat 10+ 依赖、无新命名空间包名 |
| 版本控制 | 仅 `main` 分支：首次提交 34 次（`script-kill` 27 次，2026-11-03 ～ 12-01；按考核大纲补齐 7 次文档提交，标签 `v1.0`）+ 第一次平台评语整改 8 个提交经 `fix/review-round1` 分支、PR #2 合入（标签 `v1.1`）+ 第二次平台评语整改 15 个提交经 `fix/review-round2` 分支、PR #3 合入（标签 `v1.2`）+ 第三次平台评语整改经 `fix/review-round3` 分支、PR #4 合入（标签 `v1.3`）；提交按 `feat/fix/docs/chore/test/refactor` 前缀分类 |

## 仓库过程说明

- **提交粒度与分布**：功能、修复、重构、文档类提交分开。`script-kill` 阶段 2026-11-03 ～ 2026-12-01 共 27 次提交（11-03 项目骨架、11-25/26 房间与改期、11-28 ～ 12-01 部署加固与交付自查），按周推进；补齐课程设计文档 7 次提交（需求、AI 日志、架构/库表/接口、测试报告、整改台账、答辩材料、README）。早期“README 建立后删除重建”的两次操作保留历史不重写。
- **分支使用**：首次提交时无修订分支，`v1.0`（`1dffe3e`）为首次提交基线；收到第一次平台评语后按约定开修订分支 `fix/review-round1`，整改按模块拆为 8 个提交（代码 1 + 文档 7），经 PR #2 合入 `main` 并打标签 `v1.1`，合并后删除分支，逐条闭环记录见 [docs/iteration-log.md](docs/iteration-log.md) 第 8 节。
- **第二轮整改分支与提交拆分**：第二次平台评语基于 `38a93d7`（`v1.1`），在 `fix/review-round2` 分支完成 15 个提交并经 PR #3 合入，打标签 `v1.2`。功能与缺陷修复分开提交——`feat(房间模块): 房间列表支持每页条数切换并保持筛选条件`、`fix(房间模块): 修复分页越界时列表为空且页码错乱`，测试单独 `test(分页): 新增 Page 分页边界单元测试`，连接池配置外置单独 `feat(数据访问): 连接池参数改由 db.pool.properties 配置文件管理`；其余 11 个 `docs(...)` 提交按 AI / 架构 / 部署 / 数据库 / 答辩 / 测试 / 迭代 / 需求 / 演示 / 文档同步分开，不混入代码提交。逐条闭环记录见 [docs/iteration-log.md](docs/iteration-log.md) 第 9 节。
- **第三轮整改分支与提交拆分**：第三次平台评语基于 `fc39ea7`（`v1.2`），在 `fix/review-round3` 分支提交并经 PR #4 合入，打标签 `v1.3`。功能（`feat`）、缺陷修复（`fix`）、文档（`docs`）分开提交：`feat(数据访问): 连接池与连接参数全部外置到 db.pool.properties 并快速失败`、`fix(分页): 修复非法 page/pageSize 参数触发 500 并统一回显归一值`、`feat(部署): 备份脚本收紧备份目录与备份包权限`，其余 `docs(...)` 按 AI / 架构 / 部署 / 数据库 / 答辩 / 测试 / 演示 / 迭代 / 需求 / 接口 / 文档同步分别提交，不混入代码提交。逐条闭环记录见 [docs/iteration-log.md](docs/iteration-log.md) 第 10 节。
- **AI 留痕与实际提交对应**：`AI_LOG.md` 第 2 节每条均标注证据文件；`docs/ai-review.md` 对应提交 `c9c2eb8`（房间 AI 审查）、`2b2e1d2`（改期 AI 审查），最终实现见 `e434719`、`f19e052`。
- **未纳入的文件**：原仓库中的课程实验报告（`javaEE实验报告/`）与课程设计无关，未推送到本仓库；本仓库只保留课程设计所需的文档、数据库脚本与源代码。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [docs/requirements.md](docs/requirements.md) | 需求规格说明书：角色权限、FR-01 ～ FR-33、业务规则、状态机、异常流程 EX-01 ～ EX-17、追踪矩阵、验收标准 |
| [docs/development-spec.md](docs/development-spec.md) | 架构设计说明书：分层与模块、技术选型取舍（12 项）、关键设计、扩展性分析、非功能对应、与代码一致性核对 |
| [docs/database-design.md](docs/database-design.md) | 数据库设计说明书：9 张表逐字段、范式与反范式取舍、索引与查询匹配、容量估算、升级脚本 |
| [docs/routes.md](docs/routes.md) | 接口清单与权限：43 条接口条目、参数、权限栈、响应、异常与 JSON 字段 |
| [docs/test-report.md](docs/test-report.md) | 测试报告 V2.2：24 个单测明细（含 `PageTest`）、构建与基线、部署与配对验证、功能/异常/权限/一致性用例（TC-F-13 房间分页交互含非法参数、TC-F-14 改期边界 RS-11～RS-16、TC-DAT-06 余位对账实测）、缺陷 BUG-01～BUG-12 与未执行项 |
| [docs/iteration-log.md](docs/iteration-log.md) | 文档评审与整改台账：三次评审、中期检查、闭环率与遗留项；5.3 节功能点—截图对照、5.4 节分页前端交互用例 PG-01～PG-08 与第三轮补测、5.5 节改期边界实测 RS-11～RS-16、第 9 节第二轮评语整改 P2-01～P2-13、第 10 节第三轮评语整改 P3-01～P3-14 |
| [docs/defense.md](docs/defense.md) | 答辩材料：3 分钟陈述稿、2 分 20 秒演示脚本、4.1 节改期/状态转换真实截图证据（含选中目标场次 `08b`）、4.2 节状态机与改期用例（ST-01～ST-10、RS-01～RS-16）、4.3 节房间分页用例 PG-01～PG-08、6.4 节调用链专项（分页 GET 与表单 POST）、AI 使用说明、质询准备与检查清单 |
| [AI_LOG.md](AI_LOG.md) | AI 使用日志：工具与流程、15 条使用记录（含实验五 `BookingReschedule` 改期实现与草稿对照）、8 项冲突处置、人工修改与部署建议 |
| [docs/ai-review.md](docs/ai-review.md) | AI 代码审查记录：顶部审查记录总览与文件状态核查说明、初稿索引、基线冲突、人工修改与运行验证，含 `RoomDao`（3.1 节）与 `BookingReschedule`（3.2 节）最终实现对照 |
| [docs/final-audit.md](docs/final-audit.md) | 交付前审查记录与逐项证据；第 7 节为第三轮评语整改补记（连接池零默认值、BUG-12、21 张截图） |
| [docs/pair-deploy-handoff.md](docs/pair-deploy-handoff.md) | 配对部署交接单与回执要素 |
| [DEPLOY.md](DEPLOY.md) | 部署手册：环境、初始化、独立实例、配置外置（第 6 节含 `db.pool.properties` 为唯一默认来源与覆盖顺序）、验证、上传封面自动备份与恢复（5.2）、故障分支、附录 |
| [deploy/README.md](deploy/README.md) | 部署脚本与模板索引：备份/验证脚本参数、cron 与 Windows 任务计划示例、**第 4 节备份文件权限管控（600 / 700 / icacls）**、setenv 与 Tomcat 模板 |
| [docs/screenshots/README.md](docs/screenshots/README.md) | 21 张真实运行页面截图（登录、报表、房间分页、改期连续操作含 `08b` 选中目标场次、状态转换、健康检查）及截图环境与复现步骤 |
| [sql/demo-screenshot-data.sql](sql/demo-screenshot-data.sql) | 截图/演示用数据补充脚本：追加 7 间房（共 12 间）、平移 OPEN 场次到未来、追加改期目标场次 |
| [docs/known-limitations.md](docs/known-limitations.md) | 已知限制（上传目录、单实例、内存限流、容器未实跑、预约余位并发校验边界等 13 条） |
| [docs/register-test-cases.md](docs/register-test-cases.md) | 注册页面交互测试用例清单（R-01 ～ R-19） |

## 已知限制

- 上传封面存放在部署目录，重新部署会丢失（规避方式见 DEPLOY.md 5.1）。
- 登录限流计数在 JVM 内存中，多实例部署时按实例独立。
- 未实现邮件 / 短信通知与在线支付，评价不含图片。
- 预约余位校验依赖数据库行锁 + 条件更新 + `CHECK` 约束，未做双会话并发压测，后续优化方案见 `docs/known-limitations.md` 第 13 条。
- 演示账号口令为弱口令，仅限教学环境。
