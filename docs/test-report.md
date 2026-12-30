# 测试报告

| 项 | 内容 |
| --- | --- |
| 被测系统 | 雾灯剧场 · 剧本杀场次管理与预约系统（`script-booking-system`） |
| 版本 / 提交 | v1.3（标签 `v1.1` 起含三次平台评语整改；本报告 V2.2 对应 `v1.3`，提交见仓库 `git log`） |
| 作者 / 学号 | 张兴利 / 24110741080 |
| 文档版本 | V2.2（2026-12-30，补第三轮：非法分页参数 BUG-12 修复前后对比、改期边界 RS-11～RS-16 实测、连接池配置零默认值） |
| 关联文档 | [需求规格说明书](requirements.md)、[接口清单](routes.md)、[部署手册](../DEPLOY.md)、[交付前审查记录](final-audit.md)、[AI 审查记录](ai-review.md) |

### 文档修订记录

| 版本 | 日期 | 修订内容 | 依据 |
| --- | --- | --- | --- |
| V1.0 | 2026-10-29 | 首轮：JDK 8 / JDK 24 构建、初始单测、IDE 诊断、MySQL 客户端检测；如实记录 MySQL 凭据缺失导致未连库、seed 密码哈希缺陷及修复 | 实验三阶段构建记录 |
| V1.1 | 2026-11-30 | 交付前审查：`mvn -B clean package` 20 个用例全绿；干净克隆 + 独立 Tomcat 9 实例七步走通；`/health` 与 `verify.sh` 五项通过；基线合规检索为 0 | [final-audit.md](final-audit.md) |
| V1.2 | 2026-12-01 | 补配对部署：搭档在 Windows 11 + JDK 11 + Tomcat 9 独立部署成功，`deploy/verify.sh` 五项全过、退出码 0 | [pair-deploy-handoff.md](pair-deploy-handoff.md)、提交 `1598c53` |
| V2.0 | 2026-12-28 | 按考核大纲重整：补测试环境与策略、用例编号、必备功能覆盖矩阵、异常/权限/数据一致性用例、缺陷记录与未执行项，保留历史结论不改写 | 考核大纲环节四；整改见 [iteration-log.md](iteration-log.md) |
| V2.1 | 2026-12-30 | 补 `PageTest` 4 个分页边界单测（单测总数 24）、房间分页页面实测 PG-01～PG-08 与越界页码缺陷 BUG-11、余位对账在演示库实际返回空集；其余历史结论不改写 | 平台第二次评语（可演示性第 1 条、提交过程第 2 条）；见 `docs/iteration-log.md` 第 9 节、`docs/screenshots/README.md` |

| V2.2 | 2026-12-30 | 第三轮评语整改：`BaseAction.page` / `AdminRoomAction.pageSize` 改字符串绑定并防御解析，修复 `?page=abc`、`?pageSize=abc` 返回 500 的真实缺陷（BUG-12，复测 12 个 URL 全部 200）；新增改期边界实测 TC-F-14（RS-11～RS-16：原场次已满改出、目标仅剩 1 位、过去时间、原场次 <2h、二次改期、目标已有本人预约）；`/health` 响应示例与 503 说明补入 `routes.md`；连接池参数代码零默认值；截图增至 21 张（新增 `08b`）。历史结论不改写 | 平台第三次评语；见 `docs/iteration-log.md` 5.4、5.5、第 10 节 |

> 原则：本报告中“通过”的结论必须对应可复现的命令、脚本输出或页面/数据库实测；“未执行”的项目如实列出，不用设计推断代替测试结果。

## 1. 测试环境

| 项 | 值 |
| --- | --- |
| 操作系统 | Windows（开发机）；搭档部署机 Windows 11 |
| JDK | Temurin 1.8.0_504（主构建，`D:\appdata\jdk`）；另验证 JDK 24.0.2 交叉构建仍为 target 1.8 |
| 构建工具 | Maven 3.9.14（README/DEPLOY 要求 3.8+） |
| 数据库 | MySQL 8.0（字符集 `utf8mb4`）；本机演示使用 MySQL 9.0.1（与 8.0 协议/schema 兼容），独立演示库 `script_booking_ui` |
| 容器 | Tomcat 9.0.122（开发机独立实例）；搭档环境 Tomcat 9 |
| 单元测试 | JUnit Jupiter 5.10.3 + Maven Surefire 3.2.5 |
| 部署验证脚本 | `deploy/verify.sh`（Git Bash） / `deploy/verify.ps1`（PowerShell） |

## 2. 测试范围与策略

| 层次 | 方法 | 覆盖内容 | 结果载体 |
| --- | --- | --- | --- |
| 静态与基线检查 | 命令检索、IDE 诊断 | 无 `jakarta.*`、无 Tomcat 10+ 依赖、无编译错误；JSP 不含 SQL 与 scriptlet | 命令输出、诊断结果 |
| 单元测试 | `mvn test`（JUnit 5） | 校验规则、注册输入校验、登录限流、回跳白名单、分页边界 | Surefire 报告（24 用例） |
| 构建与产物 | `mvn clean package`、`javap` | WAR 打包成功、字节码 major 52 | 构建日志、WAR 文件 |
| 部署验证 | 干净克隆 + 独立 Tomcat 9 实例 + `deploy/verify.sh` | 健康检查、应用与数据库状态、登录页、静态资源 | 脚本输出、退出码 0 |
| 配对部署 | 搭档按 `DEPLOY.md` 独立部署 | 文档可复现性 | 交接单回执 |
| 页面实测 | 浏览器操作 + 数据库核对 | 房间管理 5 个场景、房间分页 PG-01～PG-08（含非法 `pageSize`/`page`）、改期 16 条规则用例（RS-01～RS-16）、登录/权限等 | ai-review 运行验证表、`docs/screenshots/` 21 张真实截图、数据库查询 |
| 代码级核验 | 逐条对照实现 | 事务、行锁、CSRF、越权、状态机、预编译语句 | 源码位置与说明 |
| 页面回归清单 | 用例设计（待/可复跑） | 注册页 19 条交互（`docs/register-test-cases.md`） | 用例清单 |

## 3. 自动化单元测试（24 / 24 通过）

执行命令：`mvn -B clean package` → `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`，同时产出 `target/script-booking-system.war`（2026-12-30 本机 JDK 8 实测）。

| 测试类 | 用例数 | 覆盖内容 | 结果 |
| --- | :-: | --- | :-: |
| `ValidatorsTest` | 3 | 合法人数/电话/时间通过；非正人数、非法电话、非法评分、结束早于开始等抛 `BusinessException`；种子 BCrypt 哈希与文档口令匹配 | 通过 |
| `RegistrationValidationTest` | 7 | 合法注册输入通过；常见手机号号段通过；非法用户名拒绝；手机号非 11 位/格式错误拒绝；弱密码或不含字母数字拒绝；两次密码不一致拒绝 | 通过 |
| `LoginThrottleTest` | 5 | 阈值前放行；达到阈值锁定并返回剩余分钟；登录成功清零；按「账号 + IP」隔离；账号大小写/空白归一 | 通过 |
| `WebUtilTest` | 5 | 站内相对路径保留；上下文路径不重复拼接；`//host` 与绝对 URL 拒绝；反斜杠与换行（头注入）拒绝；空白或超长拒绝 | 通过 |
| `PageTest` | 4 | 越界页码收敛到最后一页；0/负数页码归一；空结果固定第 1 页；非法 pageSize 回落为 1 | 通过 |

**单元测试用例明细**：

| 编号 | 测试类#方法 | 类型 | 结果 |
| --- | --- | --- | :-: |
| UT-01 | `ValidatorsTest#acceptsValidPlayerAndTimeRules` | 正常 | 通过 |
| UT-02 | `ValidatorsTest#rejectsInvalidPlayerAndRatingRules` | 异常/边界 | 通过 |
| UT-03 | `ValidatorsTest#demoPasswordHashMatchesDocumentedPassword` | 数据一致性 | 通过 |
| UT-04 | `RegistrationValidationTest#acceptsValidRegistrationInput` | 正常 | 通过 |
| UT-05 | `RegistrationValidationTest#acceptsAllCommonMobilePrefixes` | 边界 | 通过 |
| UT-06 | `RegistrationValidationTest#rejectsInvalidUsername` | 异常 | 通过 |
| UT-07 | `RegistrationValidationTest#rejectsPhoneThatIsNotElevenDigits` | 边界 | 通过 |
| UT-08 | `RegistrationValidationTest#rejectsPhoneWithWrongFormat` | 异常 | 通过 |
| UT-09 | `RegistrationValidationTest#rejectsWeakOrInvalidPassword` | 异常/安全 | 通过 |
| UT-10 | `RegistrationValidationTest#rejectsPasswordMismatch` | 异常 | 通过 |
| UT-11 | `LoginThrottleTest#allowsAttemptsBeforeThreshold` | 边界 | 通过 |
| UT-12 | `LoginThrottleTest#locksAfterThresholdAndReportsMinutes` | 安全 | 通过 |
| UT-13 | `LoginThrottleTest#successClearsFailures` | 正常 | 通过 |
| UT-14 | `LoginThrottleTest#thresholdIsPerAccountAndIp` | 隔离 | 通过 |
| UT-15 | `LoginThrottleTest#accountIsNormalized` | 边界 | 通过 |
| UT-16 | `WebUtilTest#keepsLocalPath` | 正常 | 通过 |
| UT-17 | `WebUtilTest#stripsContextPathSoItIsNotDoubled` | 边界 | 通过 |
| UT-18 | `WebUtilTest#rejectsOpenRedirectTargets` | 安全 | 通过 |
| UT-19 | `WebUtilTest#rejectsHeaderInjectionAndBackslash` | 安全 | 通过 |
| UT-20 | `WebUtilTest#rejectsBlankAndOverlong` | 边界 | 通过 |
| UT-21 | `PageTest#clampsOutOfRangePageToLastPage` | 边界 | 通过 |
| UT-22 | `PageTest#normalizesZeroAndNegativePage` | 边界 | 通过 |
| UT-23 | `PageTest#emptyResultStaysOnFirstPage` | 边界 | 通过 |
| UT-24 | `PageTest#invalidPageSizeFallsBackToOne` | 边界 | 通过 |

## 4. 构建、打包与基线合规

| 编号 | 检查项 | 方法 | 结果 | 证据 |
| --- | --- | --- | :-: | --- |
| TC-B-01 | JDK 8 编译与 WAR 打包 | `mvn clean test package`（`JAVA_HOME` 指向 JDK 1.8.0_504） | 通过 | 日志 `javac [debug target 1.8]`，产出 WAR |
| TC-B-02 | 字节码级别 | `javap -verbose` 查看 class | 通过 | `major version: 52`（Java 8） |
| TC-B-03 | JDK 24 交叉构建 | `mvn clean package -DskipTests`（JDK 24.0.2） | 通过 | 仍按 target 1.8 编译，仅提示建议 `--release 8` |
| TC-B-04 | 单测全绿 | `mvn -B clean package` | 通过 | `Tests run: 24, Failures: 0, Errors: 0`（2026-12-30） |
| TC-B-05 | 无越界命名空间/依赖 | `grep -rn "jakarta" src pom.xml deploy Dockerfile docker-compose.yml sql` | 通过 | 命中 0 行 |
| TC-B-06 | 无 Tomcat 10+ 依赖 | `grep -rn "tomcat-10\|10\.0\." …` | 通过 | 命中 0 行 |
| TC-B-07 | 分层与文件落点 | `git ls-files` 核对包结构 | 通过 | action/service/dao/model/filter/interceptor/util/web/exception 齐备（51 个类、35 个 JSP/JSPF） |
| TC-B-08 | 仓库无构建产物/崩溃日志 | 检查跟踪文件 | 通过 | 提交 `499a68e` 将 `.idea/`、`hs_err_pid*.log` 等退出跟踪 |

## 5. 部署与健康检查

| 编号 | 用例 | 步骤 | 预期 | 结果 / 证据 |
| --- | --- | --- | --- | :-: |
| TC-D-01 | 从零部署 | 干净克隆 → `schema.sql` → `seed.sql` → 构建 WAR → 独立 Tomcat 9 实例（端口 18080、根路径）启动 | 七步走通，可访问登录页 | 通过（[final-audit.md](final-audit.md) 检查项 2） |
| TC-D-02 | 健康检查 | `curl <base>/health` | 200，`status=UP`、`database=UP`、`contextPath` 正确 | 通过（检查项 9）；路径曾因 Struts 拦截 404，已修（见 D-02） |
| TC-D-03 | 部署验证脚本 | `bash deploy/verify.sh` | 5 项全过，退出码 0 | 通过（检查项 2、配对部署回执） |
| TC-D-04 | 外置配置 | 通过 `setenv` / 环境变量改端口、上下文路径、数据库口令 | 无需改 WAR 内配置 | 通过（`deploy/` 模板与验证脚本） |
| TC-D-05 | 配对部署（他机复现） | 搭档吴学孟按 `DEPLOY.md` 在 Windows 11 + JDK 11 + Tomcat 9 独立部署 | 成功，`verify.sh` 五项全过、退出码 0 | 通过（提交 `1598c53`、配对交接单） |
| TC-D-06 | 容器路线 | `docker compose up -d --build` | 启动 Tomcat 9 + MySQL 8 | **未执行**：开发机 WSL 被安全策略禁用，Docker 引擎不可用；仅保留配置并在 [已知限制](known-limitations.md) 声明 |

`deploy/verify.sh` 五项检查内容：① `/health` 返回 HTTP 200；② 响应 JSON `status=UP`；③ `database=UP`；④ `/login` 返回 200；⑤ 静态资源 CSS 返回 200。

## 6. 必备功能覆盖矩阵

| 必备功能 | 需求 | 主要验证用例 | 验证方式 | 状态 |
| --- | --- | --- | --- | :-: |
| 注册 / 登录 / 注销 | FR-01 ～ FR-05 | UT-04 ～ UT-20、TC-S-01 ～ TC-S-04 | 单测 + 代码核验 + 页面（注册交互清单 R-01 ～ R-19） | 已覆盖 |
| 剧本浏览与详情 | FR-06、FR-07 | TC-F-01 | 代码核验 + 答辩演示走查 | 已覆盖 |
| 场次浏览与详情 | FR-08、FR-09 | TC-F-02 | 代码核验 + 答辩演示走查 | 已覆盖 |
| 预约创建 / 我的预约 / 详情 / 取消 | FR-10 ～ FR-13 | TC-F-03、TC-E-07、TC-DAT-01 | 页面实测 + 数据库核对 + 代码核验 | 已覆盖 |
| 预约改期 | FR-14 | TC-F-04（7 条规则逐条实测） | 页面实测 + 数据库核对 | 已覆盖 |
| 评价提交 / 修改 / 公开展示 | FR-15 ～ FR-17 | TC-F-05、TC-E-04 | 代码核验 + 页面走查 | 已覆盖 |
| 后台数据报表 | FR-18 | TC-F-06 | 页面 + `/admin/api/stats` | 已覆盖 |
| 剧本 / 房间 / 场次管理 | FR-19 ～ FR-27 | TC-F-07 ～ TC-F-09、TC-E-01 ～ TC-E-03 | 页面实测（房间 5 场景、排期拒绝）+ 代码核验 | 已覆盖 |
| 预约接待与评价审核 | FR-28 ～ FR-30 | TC-F-10、TC-F-11 | 代码核验 + 页面走查 | 已覆盖 |
| 用户启停与操作日志 | FR-31、FR-32 | TC-F-12、TC-S-05 | 页面实测 + 代码核验 | 已覆盖 |
| 健康检查 | FR-33 | TC-D-02 | 部署脚本实测 | 已覆盖 |

## 7. 功能测试用例

> “页面实测”指已在运行环境操作并核对数据库/页面；“代码核验”指逐行对照实现与约束；“走查”指页面可访问且主流程可用，答辩现场按 [演练脚本](defense.md) 复现。

| 编号 | 模块 | 场景与步骤 | 预期 | 结果 | 证据 |
| --- | --- | --- | --- | :-: | --- |
| TC-F-01 | 前台目录 | 访问 `/scripts`，按类型筛选；打开剧本详情 | 仅 `ACTIVE` 剧本；详情显示公开评价与平均分（只统计 `PUBLISHED`） | 通过 | 代码核验（`ScriptBookDao` 状态与评价过滤） |
| TC-F-02 | 前台目录 | 访问 `/sessions` 与 `/sessions/detail?id=…` | 仅 `OPEN` 且未开演场次，按时间升序，余位正确 | 通过 | 代码核验（`SessionDao.findUpcoming/findAvailableByScript`） |
| TC-F-03 | 预约闭环 | 玩家选场次提交预约 → 我的预约 → 详情 → 取消 | 预约成功、`booked_count` 增加；取消后状态 `CANCELLED_BY_PLAYER`、名额释放 | 通过 | 页面实测 + 代码核验（`BookingService.create/cancelByPlayer`） |
| TC-F-04 | 改期 | 对有效预约发起改期，逐一触发 7 条规则 | 仅本人、`CONFIRMED`、开演前 ≥ 2h、每笔 1 次、同剧本、目标余位足够；成功后原场次 2→0、目标场次 0→2 | 通过 | 页面实测（[ai-review.md](ai-review.md) 第三节：18:20 场次 1h42m 被拦、二次改期被拒、跨剧本被拒、剩 1 位被拒、两侧名额核对一致） |
| TC-F-05 | 评价 | 对 `COMPLETED` 预约提交评价并修改；审核端发布/隐藏 | 仅已完成可评、一单一评；仅 `PENDING` 可改；公开只显示 `PUBLISHED`；审核原因必填 | 通过 | 代码核验（`ReviewService`、`ReviewDao`） |
| TC-F-06 | 报表 | 访问 `/admin/dashboard` 与 `/admin/api/stats` | 指标卡与图表渲染；返回含 `summary/trend/bookingStatus/scriptDemand/reviewStatus/sessionStatus` 的 JSON；不依赖 CDN | 通过 | 代码核验 + 页面走查（`StatsAction`、`admin-charts.js`） |
| TC-F-07 | 房间管理 | 新增 `R06/迷雾六号房/5 人`；容量填 40；重名新增 | 新增成功入库；容量提示“房间容量必须在2到30之间”；重名提示“房间名称已存在” | 通过 | 页面实测（[ai-review.md](ai-review.md) 第四节） |
| TC-F-08 | 房间与排期 | 有 3 场未结束排期的 `R03` 转停用；`R06` 转检修后新建场次选该房间 | 提示“还有 3 场未结束的排期，处理完才能转为停用”；提示“房间「迷雾六号房」当前为检修状态，不能安排场次” | 通过 | 页面实测（[ai-review.md](ai-review.md) 第四节） |
| TC-F-09 | 场次排期 | 新增/编辑场次：结束早于开始、容量越界、容量低于已预约人数、时段重叠 | 均被服务端拒绝并回显原因 | 通过 | 代码核验（`SessionService#save`、`SessionDao.roomConflict/countUnfinishedByRoom`） |
| TC-F-10 | 接待核销 | 店员对 `CONFIRMED` 预约执行到店；对已 `CHECKED_IN` 且场次结束的预约执行完成；开演后对 `CONFIRMED` 执行未到店 | 状态按状态机流转，`booked_count` 同事务更新 | 通过 | 代码核验（`BookingService#changeStatus`） |
| TC-F-11 | 评价审核 | 管理员将待审核评价发布/隐藏，不填原因提交 | 缺原因被拒；成功记录审核人与时间；公开页只显示已发布 | 通过 | 代码核验（`AdminReviewAction`、`ReviewService#moderate`） |
| TC-F-12 | 用户与日志 | 管理员禁用 `disabled` 演示账号，该账号登录；管理员尝试禁用自己 | 被禁用账号无法登录；自禁用被拒；关键操作在 `/admin/logs` 可查 | 通过 | 页面实测（演示账号用于验证拦截）+ 代码核验 |
| TC-F-13 | 房间分页交互 | 12 间房下访问 `/admin/rooms`、`?page=2`、`?pageSize=20`、`?page=99`、`?keyword=推理`、`?keyword=房&pageSize=10` 翻页等；以及非法输入 `?pageSize=99/0/-1/abc/空`、`?page=99/0/-5/abc/空` | 默认 10 条/页分 2 页；第 2 页 2 行；每页 20 条一页且无分页条；越界页码收敛第 2 页；非法 `pageSize` 回落 10 且下拉回显 10；非法 `page` 归一为第 1 页；**任何非法输入均不报 500**；筛选/空态正确；翻页保留 keyword/pageSize | 通过 | 页面实测（2026-12-30，`docs/iteration-log.md` 5.4 节 PG-01～PG-08 与第三轮补测：12 个 URL 全部 HTTP 200；修复前 `page=abc`/`pageSize=abc` 为 500，见 BUG-12；截图 `03/04/04b/04c/04d/05/05b`）+ `PageTest` |
| TC-F-14 | 改期边界场景 | 见 `docs/iteration-log.md` 5.5 节 RS-11～RS-16：原场次已满改出、目标仅剩 1 位、目标为过去时间、原场次距开演 <2h、同一预约二次改期、目标场次已有本人有效预约 | RS-11 成功（原场次 `2→0`、目标 `0→2`、`reschedule_count 0→1`、日志 `BOOKING_RESCHEDULE` 1 条）；其余 5 项均 HTTP 200 回显对应中文原因，预约、两侧余位与日志均不变 | 通过 | 2026-12-30 独立 Tomcat 9.0.122 + 演示库真实 HTTP 实测（夹具 SQL 与前后对照见 5.5 节）；截图序列 `08→08b→09→10` |

## 8. 异常与边界用例

| 编号 | 场景 | 预期 | 验证方式 | 结果 |
| --- | --- | --- | --- | :-: |
| TC-E-01 | 房间容量超界（40） | 提示容量 2–30，不落库 | 页面实测（TC-F-07） | 通过 |
| TC-E-02 | 房间重名 / 重编号 | 提示已存在 | 页面实测 + 唯一索引兜底 | 通过 |
| TC-E-03 | 有未结束排期的房间停用；检修房间排期 | 拒绝并说明原因 | 页面实测（TC-F-08） | 通过 |
| TC-E-04 | 非本人评价、未完成预约评价、重复评价、非法评分 | 服务端拒绝并提示 | 代码核验（`ReviewService#save`、CHECK 约束、`uk_review_booking`） | 通过 |
| TC-E-05 | 非法 `id`（`id=abc`）、非法人数/评分 | 400 或表单提示，不执行写操作 | 代码核验（`BaseAction.requiredLong/requiredInt`、`Validators`） | 通过 |
| TC-E-06 | 重复提交注册（刷新/后退、连点） | 一次性令牌失效提示，不产生重复账号；唯一索引兜底 | 代码核验（`RegisterAction` 令牌轮换、唯一约束）+ 单测（UT-04 ～ UT-10） | 通过 |
| TC-E-07 | 重复预约同一场次 | 提示已有有效预约；生成列唯一索引兜底 | 代码核验（`BookingDao.activeExists`、`uk_booking_active`） | 通过 |
| TC-E-08 | 改期超时（开演前 2h 内）、二次改期、跨剧本、目标余位不足 | 分别提示并整体回滚 | 页面实测（TC-F-04） | 通过 |
| TC-E-09 | 越权改期/查看他人预约 | 服务端校验归属后拒绝 | 页面实测（[ai-review.md](ai-review.md) 规则 1：他人 `id` 提交被拒） | 通过 |
| TC-E-10 | 取消场次联动 | 有效预约置 `CANCELLED_BY_STORE`、清零有效容量、写日志，同一事务 | 代码核验（`SessionService#cancel`、`BookingDao.cancelActiveBySession`） | 通过 |
| TC-E-11 | 不存在的剧本/场次/预约 ID | 404 或“不存在”提示，不泄露表结构 | 代码核验（`findById` + `notFound()`） | 通过 |
| TC-E-12 | 注册弱密码/密码不一致/手机号非法/用户名已存在 | 对应中文提示；单测覆盖格式，唯一性由服务层 + 唯一索引 | 单测 UT-04 ～ UT-10 + 页面交互清单 R-01 ～ R-19 | 通过（单测）/ 清单独列 |
| TC-E-13 | 登录连续失败、禁用账号登录 | 10 分钟 5 次锁 5 分钟并写 `LOGIN_LOCKED` 审计；禁用账号提示 | 单测 UT-11 ～ UT-15 + 代码核验 | 通过 |
| TC-E-14 | 回跳参数 `//evil.com`、绝对 URL、反斜杠、换行 | 拒绝并回落到角色首页 | 单测 UT-16 ～ UT-20 | 通过 |
| TC-E-15 | 上传非图片、超过 2MB、空文件 | 拒绝并提示；随机文件名，不使用原始文件名 | 代码核验（`AdminScriptAction#saveCover`、`managerUploadStack`） | 通过 |
| TC-E-16 | 数据库不可用 | 业务页错误提示；`/health` 返回 503、`checks.database.status=DOWN` 并带 `costMs`/`error` | 代码核验（`HealthServlet`、`DbErrors`）；响应结构见 `docs/routes.md` 3.1 节（200/503 示例与状态码表） | 通过 |
| TC-E-17 | 会话 30 分钟超时后访问受保护页面 | 跳转登录，登录后按白名单回跳原地址 | 代码核验 + 单测 UT-16 ～ UT-20 | 通过 |

## 9. 权限与安全用例

| 编号 | 检查项 | 预期 | 验证方式 | 结果 |
| --- | --- | --- | --- | :-: |
| TC-S-01 | 未登录访问 `/admin/**`、`/bookings/**` | 302 到 `/login` 并记录回跳地址 | 代码核验（`AuthInterceptor`） | 通过 |
| TC-S-02 | `PLAYER` 访问 `/admin/dashboard`；`STAFF` 访问 `/admin/scripts`；`MANAGER` 访问 `/admin/users` | 渲染 403 | 代码核验（`struts.xml` 拦截栈与 `forbidden` 结果） | 通过 |
| TC-S-03 | 缺少/伪造 `csrfToken` 的 POST；GET 调用写接口 | 被拦截或拒绝 | 代码核验（`AuthInterceptor`、`isPost()`） | 通过 |
| TC-S-04 | 登录后会话 ID 轮换、注销销毁、Cookie HttpOnly | 防会话固定/复用 | 代码核验（`changeSessionId()`、`invalidate()`、`web.xml`） | 通过 |
| TC-S-05 | 管理员自禁用 | 被拒绝 | 代码核验（`AdminAction#changeUserStatus`） | 通过 |
| TC-S-06 | SQL 注入（如改期参数 `1 OR 1=1`、搜索关键字带引号） | 全部按字面值处理，无注入 | 代码核验（全部 `PreparedStatement`）；AI 初稿注入风险已拒绝并记录（[ai-review.md](ai-review.md)） | 通过 |
| TC-S-07 | XSS：评价/剧本标题含 `<script>` | 转义输出，不执行脚本 | 代码核验（`<c:out>`、无原始 HTML 输出） | 通过 |
| TC-S-08 | 安全响应头 | CSP、`X-Content-Type-Options`、`X-Frame-Options`、`Referrer-Policy` 存在 | 代码核验（`SecurityFilter`） | 通过 |
| TC-S-09 | 上传目录访问控制 | 未登录访问 `/uploads/**` 跳转登录 | 代码核验（`SecurityFilter`） | 通过 |
| TC-S-10 | 敏感信息 | 口令 BCrypt 存储；`db.properties`、`.env` 不入库；错误页无堆栈/SQL/路径 | 代码核验 + `.gitignore` 检查 | 通过 |

## 10. 数据一致性与并发用例

| 编号 | 场景 | 预期 | 验证方式 | 结果 |
| --- | --- | --- | --- | :-: |
| TC-DAT-01 | 创建/取消预约后余位 | `booked_count` 与有效预约人数一致 | 页面实测 + 代码核验（同事务 `changeBookedCount`） | 通过 |
| TC-DAT-02 | 改期两侧名额 | 原场次 −N、目标场次 +N，预约改挂新场次并记录改期次数 | 页面实测：原场次 2→0、目标场次 0→2，数据库核对一致（[ai-review.md](ai-review.md) 第三节） | 通过 |
| TC-DAT-03 | 场次取消联动 | 关联有效预约全部 `CANCELLED_BY_STORE`，容量清零，日志写入，同事务 | 代码核验（`SessionService#cancel`） | 通过 |
| TC-DAT-04 | 核销状态变更与容量 | 未到店/完成按规则释放有效占位，日志同事务 | 代码核验（`BookingService#changeStatus`） | 通过 |
| TC-DAT-05 | 并发抢最后余位 | 行锁串行化，仅一人成功，`booked_count` 不为负、不超容量 | **部分验证**：行锁代码 + `CHECK (0 <= booked_count <= capacity)` + 生成列唯一索引；双会话并发压测未自动化执行，列入答辩前验收步骤 | 代码级通过 / 并发实测未执行 |
| TC-DAT-06 | 余位对账脚本 | 在演示库执行 `sql/check_booking_capacity.sql` 返回空结果集（`booked_count` 与实际有效预约人数一致） | 2026-12-30 实测返回空集；数据为 `schema.sql` + `seed.sql` + `demo-screenshot-data.sql`，并完成改期/到店操作后；`booked_count` 核对：原场次 4→2、目标 0→2 | 通过 |

## 11. 缺陷与修复记录

| 编号 | 现象 | 根因 | 处理 | 验证 / 提交 |
| --- | --- | --- | --- | --- |
| BUG-01 | 演示密码单测失败：种子 BCrypt 哈希与文档口令不匹配 | `seed.sql` 哈希与文档口令不一致 | 重新生成哈希并同步 `seed.sql` | `ValidatorsTest` 复测通过 |
| BUG-02 | 登录接口可无限试口令 | 未实现失败计数 | 新增 `LoginThrottle`（账号 + IP，10 分钟 5 次锁 5 分钟，锁定期不查库）+ 审计 | 单测 UT-11 ～ UT-15；提交 `595346b` |
| BUG-03 | 会话超时从深链接进登录后只回角色首页 | 拦截器未保存原目标 | 保存目标地址并在登录后按白名单回跳 | 单测 UT-16 ～ UT-20；提交 `a87ff2c` |
| BUG-04 | `/health` 返回 404，`/login` 正常 | `struts.action.extension` 含空扩展名，`/health` 被当 action | 在 `struts.xml` 配 `struts.action.excludePattern=/health.*` | `/health` 200、`status=UP`；提交 `64fba8c` |
| BUG-05 | 覆盖 WAR 后访问 404 | Windows 文件锁导致旧目录未删净 | 停实例 → 删旧目录 → 重启（写入 `DEPLOY.md` 故障分支） | 重新部署后正常 |
| BUG-06 | `setenv.bat` 启动日志刷“不是内部或外部命令” | UTF-8 中文注释 + LF 换行 | 模板改为纯 ASCII + CRLF | 搭档部署环境验证通过 |
| BUG-07 | 本机 `curl` 访问返回 502 | 本机全局代理拦截 | 加 `--noproxy "*"`（写入 `DEPLOY.md` 与 `verify.sh` 注释） | 返回 200 |
| BUG-08 | 克隆后 README 首屏是部署手册 | README 内容错位 | 重写为项目首页，部署细节并入 `DEPLOY.md` | 检查项 1 通过；提交 `642dd32` |
| BUG-09 | 构建产物/崩溃日志/IDE 配置被跟踪 | `.gitignore` 规则不足 | 退出跟踪并补规则 | 提交 `499a68e` |
| BUG-10 | 房间改名会影响历史场次指向 | AI 建议级联改场次表，风险高 | 改为编号与名称创建后只读，服务层强制保留原值 | 编辑页只读灰底 + `RoomService#save` 代码核验 |
| BUG-11 | 列表页码越界（如 `page=99`）返回空列表但显示“第 99 / 2 页”且仍可点上一页 | DAO 直接用请求页码算 OFFSET，未按总数收敛 | `Page.clampPage` 收敛到 [1, 总页数]；7 个列表 DAO 在 count 后以有效页码计算 OFFSET 与返回页码；`PageTest` 4 个用例覆盖 | `mvn -B test` 24 用例通过；页面 `?page=99` 返回第 2/2 页 2 行（截图 `04c`）；提交 `fix(房间模块)`、`test(分页)` |
| BUG-12 | 非法分页参数触发 500：`/admin/rooms?pageSize=abc`、`/admin/rooms?page=abc` 返回 Struts 类型转换错误页；`pageSize=99` 虽回落 10 条但下拉框无选中项 | `BaseAction.page`、`AdminRoomAction.pageSize` 为 `Integer`，Struts 参数绑定阶段转换失败直接抛异常；JSP 下拉用 `param.pageSize` 回显，未按归一结果回显 | 两处参数改为 `String` 绑定后在 action 内防御解析：`pageNo()` 非数字/空归一 1 并夹到 `[1,100000]`；`resolvePageSize()` 仅接受 10/20/50，其余回落 10；新增 `getSelectedPageSize()` 供 JSP 回显，`pagination.jspf` 翻页携带归一后的 `selectedPageSize` | 修改后 `mvn -B clean package` 24 用例通过、WAR 部署复测 12 个 URL 全部 HTTP 200（`pageSize=99/0/-1/abc` → 10 行、第 1/2 页、下拉 10；`page=99` → 2 行、第 2/2 页；`page=0/-5/abc` → 第 1 页）；见 `docs/iteration-log.md` 5.4 节第三轮补测 |

> AI 初稿中的其他问题（`jakarta.*`、JSTL 3.0 URI、JSP scriptlet 取数、SQL 拼串、改期名额不动、归属校验缺失等）已记录在 [docs/ai-review.md](ai-review.md) 与 [AI_LOG](../AI_LOG.md)，未进入最终代码。

## 12. 未执行项与限制

1. **容器路线**（`Dockerfile` / `docker-compose.yml`）未实跑：开发机 WSL 被安全策略禁用导致 Docker 引擎不可用；正式部署路线为独立 Tomcat 9 实例。
2. **双会话并发抢最后一位**未做自动化压测：已有行锁、CHECK 与唯一索引的代码级保证，答辩前按 `DEPLOY.md` 验收步骤手工执行并补记结果。
3. **`sql/check_booking_capacity.sql`** 已于 2026-12-30 在演示库执行并返回空集（见 TC-DAT-06），不再列为未执行；答辩前如重置演示库需重新执行一次。
4. **注册页交互用例 R-01 ～ R-19**（[docs/register-test-cases.md](register-test-cases.md)）为页面回归清单，服务端输入规则已由单测覆盖，浏览器交互未逐条留痕，答辩前按清单抽测。
5. **跨浏览器/移动端适配**未做多浏览器矩阵测试，仅按响应式布局实现走查。
6. 上述未执行项不影响已通过的单测、构建、部署与已实测业务规则结论；本报告不将其计为通过。

## 13. 测试结论

- **构建与基线**：JDK 8 编译、WAR 打包、24 个单元测试全部通过（含 `PageTest` 4 个分页边界），字节码为 Java 8，无越界依赖；连接池与数据库连接参数全部来自 `db.pool.properties`（代码零默认值，缺失/非法启动即失败，WAR 内已核对包含该文件）。
- **部署与复现**：独立 Tomcat 9 实例从零部署走通，`/health` 与 `deploy/verify.sh` 五项检查通过；搭档在另一台 Windows 11 + JDK 11 + Tomcat 9 环境按文档独立部署成功。
- **功能与规则**：必备功能均已实现；容量/余位、改期 7 条规则及 6 个边界场景（RS-11～RS-16 实测）、房间与排期冲突、评价一单一评与审核、权限与 CSRF 等关键规则有页面实测或代码 + 单测证据；分页 12 个 URL（含非法 `page`/`pageSize`）实测全部 200。
- **已知缺口**：容器路线未实跑；并发压测与注册页交互用例待答辩前补测（对账脚本已在演示库实测返回空集，见 TC-DAT-06）；改期余位校验的并发边界与后续优化见 `docs/known-limitations.md` 第 13 条。
- **结论**：系统满足需求规格中的验收标准第 1～9 项中可自动化与已实测部分；未执行项按计划在答辩前补记，不以推断代替结果。累计发现并修复缺陷 12 条（BUG-01～BUG-12）。
