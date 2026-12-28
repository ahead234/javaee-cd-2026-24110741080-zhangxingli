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
