# 交付前审查记录

- 审查对象：雾灯剧场 · 剧本杀场次管理与预约系统（`script_kill`）
- 审查时间：2026-11-30
- 技术基线：JDK 8 + Tomcat 9.0.122 + MySQL 8 + Maven 3.8，`javax.*` 命名空间
- 审查方式：在干净克隆里执行命令，以命令输出为准，不凭记忆判断

## 1. 检查清单

| # | 检查项 | 判定 | 证据（命令 → 结果） |
| --- | --- | --- | --- |
| 1 | `README.md` 含简介、技术栈、功能、本地启动、`DEPLOY.md` 入口 | 通过 | 提交 `642dd32` 重写；`head -1 README.md` → `# 雾灯剧场 · 剧本杀场次管理与预约系统` |
| 2 | `DEPLOY.md` 可从零复现 | 通过 | 干净克隆 + 独立实例 18080 根路径七步走通（实验七表 7）；`bash deploy/verify.sh` 五项全过 |
| 3 | 分层结构完整，无“只在报告里存在”的文件 | 通过 | `git ls-files` 151 个；`*.java` 57、`*.jsp` 32；action/service/dao/model/filter/interceptor/util/web 八层齐备 |
| 4 | 数据库初始化脚本 | 通过 | `sql/schema.sql`（9 张表，`CREATE TABLE` 计数 9）、`sql/seed.sql`、6 个增量升级脚本 |
| 5 | 配对部署证据（README 设“配对部署验证”小节） | 部分 | 小节已建；我 → 搭档方向有实验六证据；搭档 → 我方向**待回执**，未写成“已成功” |
| 6 | 累计有意义提交 ≥ 15 | 通过 | `git rev-list --count HEAD` → 23；其中功能/修复/重构/perf 13 次、文档 7 次、合并 1 次、其余 2 次 |
| 7 | 无 Tomcat 10+ 依赖、无新命名空间包名 | 通过 | `grep -rn "jakarta" src pom.xml deploy Dockerfile docker-compose.yml sql` → 0 行；`grep -rn "tomcat-10\|10\.0\."` → 0 行 |
| 8 | 单元测试全绿 | 通过 | `mvn -B clean package` → `Tests run: 20, Failures: 0, Errors: 0` |
| 9 | 部署后健康检查 | 通过 | `curl .../health` → `status=UP`、`database=UP`、`contextPath=/script-booking-system` |
| 10 | 仓库无构建产物、崩溃转储、IDE 状态 | 通过 | 提交 `499a68e`：`.idea/`、`hs_err_pid*.log`、`replay_pid*.log` 解除跟踪 |

## 2. 本轮发现并修掉的问题

| # | 现象 | 影响 | 处理 | 提交 |
| --- | --- | --- | --- | --- |
| 1 | `README.md` 的内容是部署手册（首行 `# 部署文档`，末尾还指向 `../README.md`） | 克隆后第一眼看不到项目是什么、怎么跑；检查项 1 直接不通过 | 重写为项目首页；原文件独有的演示账号、图片持久化、安全检查清单并入 `DEPLOY.md`（新增 4.1 / 5.1 / 10 节） | `642dd32` |
| 2 | 登录接口无失败限制，可无限次试口令 | 弱口令 + BCrypt 慢哈希，既可能被撞库，也能被用来打满 CPU | 新增 `LoginThrottle`：按「账号 + IP」10 分钟 5 次失败锁 5 分钟，锁定期间不查库不校验；只在被锁那一刻写一条审计 | `595346b` |
| 3 | 会话超时后从深链接进登录，成功后只能落到角色首页 | 用户要自己再找一遍原来的页面 | 拦截器把目标地址记进 session，登录成功优先回跳；回跳参数做站内白名单校验，拒绝 `//host`、绝对 URL、反斜杠与换行 | `a87ff2c` |

另外两处小改：静态资源加缓存头（`56286e4`，`Cache-Control: public, max-age=86400`），
崩溃日志与 IDE 配置退出跟踪（`499a68e`）。

## 3. 未闭环项

- **搭档回执**：`docs/pair-deploy-handoff.md` 已交付，等待吴学孟回四件事（结果、环境版本、`verify.sh` 输出、遇到的问题）。
  回执到位前，README 的「配对部署验证」第三行保持“待回执”，不写成成功。
- **上传目录外置**：封面仍写在部署目录，重部署会丢（`DEPLOY.md` 5.1 已记录规避方式）。根治需要独立读取
  Servlet，本轮未做，列入 `docs/known-limitations.md`。
- **容器路线**：`docker-compose.yml` 配置完整但未实跑——本机 Docker 依赖 WSL2，`wsl.exe` 被安全策略禁用。

## 4. 提交分布

| 类型 | 次数 | 说明 |
| --- | --- | --- |
| feat | 7 | 房间、排期校验、改期、健康检查、配置外置、登录限流、登录回跳 |
| docs | 7 | 部署手册、AI 审查留痕、交接单、README 归位、本文件 |
| chore | 2 | 端口与口令外置、仓库降噪 |
| refactor / style / perf | 3 | 分层重构、只读字段样式、静态资源缓存 |
| 初始提交 | 1 | 项目骨架 |
| 合并 | 1 | 合并远端 `main` |
| 其他 | 2 | README 建立后删除重建（早期操作遗留，已保留历史不重写） |

## 5. 后续更新（2026-12-01）

- **检查项 5 已闭环**：吴学孟在其本机（Windows 11 + JDK 11 + Tomcat 9）按 `DEPLOY.md` 独立部署本项目成功，
  部署后 `deploy/verify.sh` 五项检查全过、退出码 0。README「配对部署验证」第三行由“待回执”改为“已完成”，
  第 3 节“搭档回执”一条随之关闭。
- 本节为事后补记，前四节保持 2026-11-30 审查时的原样，不改写当时的判定。

## 6. 后续更新（2026-12-30）

本节为第二次平台评语整改后的补记，前五节保持 2026-11-30 / 2026-12-01 审查时的原样，不改写当时的判定。

- **单元测试**：新增 `util.PageTest` 4 个分页边界用例，`JAVA_HOME=<JDK 8> mvn -B clean package` → `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`（第 1 节检查项 8 的 20 为当时快照）。
- **分页缺陷修复**：`util.Page.clampPage` 收敛越界页码，7 个列表 DAO 以有效页码计算 `OFFSET` 并返回真实页码；房间列表支持每页 10/20/50 切换，页面实测 PG-01～PG-08 通过（`docs/iteration-log.md` 5.4 节）。
- **配置外置**：连接池默认值从代码常量迁到 `src/main/resources/db.pool.properties`（随 WAR 打包到 `WEB-INF/classes/`），`util/Database` 按「环境变量 > `db.properties` / `-Dscriptbooking.config` > `db.pool.properties`」读取（第三轮已删除代码内残留的兜底默认值，见第 7 节）。
- **真实截图**：新增 `docs/screenshots/` 20 张实际运行页面截图与 `README.md` 复现说明；`docs/defense.md` 4.1 节内嵌改期与状态转换证据（第三轮增补至 21 张，见第 7 节）。
- **构建与运行**：`mvn -B clean package` 通过，WAR 约 17 MB 且包含 `WEB-INF/classes/db.pool.properties`；独立 Tomcat 9.0.122 实例（端口 18080）+ 演示库 `script_booking_ui` 下 `/health` 返回 `status=UP`、`database.status=UP`；`sql/check_booking_capacity.sql` 返回空集。
- **提交**：第二轮整改 15 个提交经 `fix/review-round2` 分支、PR #3 合入 `main`，标签 `v1.2`。

## 7. 后续更新（2026-12-30，第三轮评语整改）

本节为第三次平台评语整改后的补记，前六节保留当时快照不改写，差异以本节为准。

- **连接池硬编码彻底移除**：`util/Database.java` 不再保留任何默认值——池参数（`db.pool.max` / `db.pool.timeoutMs` / `db.pool.validateTimeoutSeconds`）与连接参数（`db.driver` / `db.url` / `db.username` / `db.password`）均由 `src/main/resources/db.pool.properties` 提供，环境变量与 `db.properties` 可覆盖；缺项或非正整数抛 `IllegalStateException`，在类加载阶段快速失败。`RoomDao` / `rooms.jsp` / `AdminRoomAction` 前后端统一使用 `pageSize` 口径。
- **非法分页参数缺陷（BUG-12）**：`?page=abc`、`?pageSize=abc` 原返回 500；改为 `String` 绑定 + 防御解析，12 个 URL 复测全部 200，下拉框按归一值回显（`docs/iteration-log.md` 5.4 节）。
- **改期边界实测**：RS-11～RS-16 六个场景在独立实例实测通过（原场次已满改出成功、目标仅剩 1 位/过去时间/原场次 <2h/二次改期/目标已有本人预约均被拒且数据不变，`docs/iteration-log.md` 5.5 节）；新增截图 `docs/screenshots/08b-reschedule-selected.png`（共 21 张）。
- **备份权限**：`deploy/backup-uploads.sh` 增加 `umask 077`、备份目录 `chmod 700`、备份包 `chmod 600`；PowerShell 版用 `icacls` 去除继承并仅授权当前用户（`deploy/README.md` 第 4 节）。
- **文档补强**：`docs/routes.md` 新增 3.1 节 `/health` 响应示例与状态码；`docs/database-design.md` 补充 `room.ck_room_capacity` 业务规则；`docs/known-limitations.md` 新增第 13 条余位并发边界与后续优化；`docs/defense.md` 新增 4.3 分页用例、6.4 调用链专项与答辩问答；`AI_LOG.md` / `docs/ai-review.md` 补充 `BookingReschedule` 索引与文件状态说明（两份文件第三轮核实实际存在）。
- **构建与验证**：`mvn -B clean package` 24 个单测全绿；WAR 含 `WEB-INF/classes/db.pool.properties`；`/health` HTTP 200 `status=UP`。
- **提交**：第三轮整改经 `fix/review-round3` 分支、PR #4 合入 `main`，标签 `v1.3`。
