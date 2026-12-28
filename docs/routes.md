# 接口清单与权限（路由清单）

| 项 | 内容 |
| --- | --- |
| 项目 | 雾灯剧场 · 剧本杀场次管理与预约系统 |
| 技术实现 | Struts 2.5 映射（`src/main/resources/struts.xml`）+ 2 个 Servlet/静态入口 |
| 文档版本 | V1.1（2026-12-28） |
| 关联文档 | [需求规格说明书](requirements.md)、[架构设计说明书](development-spec.md)、[数据库设计说明书](database-design.md) |

### 文档修订记录

| 版本 | 日期 | 修订内容 | 依据 |
| --- | --- | --- | --- |
| V0.1 | 2026-11-03 ～ 2026-11-24 | 初版路由表（Servlet 阶段） | 实验一～三 |
| V0.2 | 2026-11-25 ～ 2026-11-26 | 补房间管理、预约改期路由与权限 | 实验四、实验五 |
| V1.0 | 2026-11-30 ～ 2026-12-01 | 补注册、健康检查、报表 JSON、登录回跳说明 | 提交 `64fba8c`、`a87ff2c` |
| V1.1 | 2026-12-28 | 按 `struts.xml` 全量核对：改为 Struts Action 描述，补接口编号、请求方法限制、响应形式、异常约定与统计接口 JSON 字段 | 考核大纲环节一/五；整改见 [docs/iteration-log.md](iteration-log.md) |

## 0. 通用约定

1. **上下文路径**：示例以 `/script-booking-system` 为上下文，部署为根路径或自定义路径时前缀相应变化；下文省略上下文前缀。
2. **数量**：Struts Action 映射共 **38** 个；另有首页 `/`、`/health`、`/uploads/**`、`/lab3/sessions-legacy.jsp` 4 个非 Struts 入口（对应 API-01、API-41 ～ API-43）。下表按“接口条目”编号共 43 条，其中 `bookings/create` 的 GET/POST 拆为两条但同属一个 Struts 映射。
3. **方法限制**：所有写操作只接受 POST，并必须携带 Session 中的 `csrfToken`（`AuthInterceptor` 恒定时间比较）；Action 内再检查 `isPost()`。GET 调用写接口返回 405 或重定向提示。
4. **权限**：由 `struts.xml` 的拦截器栈在服务端判定（`publicStack` / `playerStack` / `managementStack` / `staffStack` / `managerStack` / `managerUploadStack` / `adminStack`）。未登录 → 302 到 `/login` 并记录回跳地址；角色不足 → 403 页面；标注“本人”的接口在 Service 层再校验数据归属。
5. **响应类型**：
   - HTML 页面：Action 返回 JSP 路径（`/WEB-INF/views/**`）；
   - 重定向：Action 设置 `redirectUrl` 后返回 `redirect` 结果（302）；
   - JSON：`/admin/api/stats`（`application/json;charset=UTF-8`）、`/health`（`application/json`）。
6. **参数与错误**：
   - 列表页分页参数 `page`（从 1 开始），非法值归一为首页；
   - 路径/表单中的 `id`、`targetSessionId` 等由 `BaseAction.requiredLong/requiredInt` 解析，非数字或缺失 → 400 或表单错误回显；
   - 业务规则不满足 → `BusinessException`，回到表单并显示中文原因，不落库；
   - 记录不存在 → 404；未捕获异常 → 全局错误页（不输出堆栈、SQL、路径）。
7. **回跳白名单**：登录后 `next`/会话中的目标地址只允许站内相对路径，拒绝 `//host`、绝对 URL、反斜杠与换行（`WebUtil.safeNext`）。
8. **字符编码**：全链路 UTF-8（`SecurityFilter`、`struts.i18n.encoding`、JDBC URL）。
9. **上传**：`multipart/form-data`；单文件 ≤ 2MB（`managerUploadStack` 的 `fileUpload.maximumSize=2097152`），请求总大小 ≤ 5MB（`struts.multipart.maxSize`）；仅 jpg/png/webp/gif/svg；服务端随机重命名，保存至 `/uploads/covers/`。

## 1. 公共与玩家端

| 编号 | 方法 | 路由 | 参数 | 权限 | 响应 / 结果 | 主要异常与校验 |
| --- | --- | --- | --- | --- | --- | --- |
| API-01 | GET | `/` | 无 | 公共 | 首页入口 | — |
| API-02 | GET / POST | `/login` | POST：`username,password,csrfToken` | 公共 | GET 登录页；POST 成功轮换 Session ID 并 302 到原目标或角色首页 | 用户名或密码错误、账号 `DISABLED`、限流锁定（`LOGIN_LOCKED`）；连续失败按「账号 + IP」10 分钟 5 次锁 5 分钟 |
| API-03 | POST | `/logout` | `csrfToken` | 已登录 | 销毁 Session，302 到 `/login` | 非 POST / CSRF 失败被拦截 |
| API-04 | GET / POST | `/register` | POST：`username,phone,password,confirmPassword,agreed,formToken` | 公共 | GET 注册页；POST 成功 302 到登录页（提示注册成功） | 未勾选协议、用户名/手机号已存在、密码不满足 8–50 位含字母数字、两次密码不一致、`formToken` 失效；成功后令牌轮换 |
| API-05 | GET | `/terms` | 无 | 公共 | 用户协议页 | — |
| API-06 | GET | `/privacy` | 无 | 公共 | 隐私政策页 | — |
| API-07 | GET | `/scripts` | `keyword,genre,page` | 公共 | 启用（`ACTIVE`）剧本分页列表 | 参数非法归一；无匹配返回空列表 |
| API-08 | GET | `/scripts/detail` | `id` | 公共 | 剧本详情、可约场次、公开评价（仅 `PUBLISHED`）与平均分 | `id` 非数字/缺失 400；剧本不存在 404 |
| API-09 | GET | `/sessions` | 无 | 公共 | 近期开放场次（`OPEN` 且未开演，按开始时间升序，最多 24 条） | — |
| API-10 | GET | `/sessions/detail` | `id` | 公共 | 场次详情、已预约人数与余位、预约入口 | 场次不存在 404 |
| API-11 | GET | `/bookings/create` | `sessionId` | PLAYER | 预约表单 | `sessionId` 缺失/非数字 400；场次不可约时表单提示 |
| API-12 | POST | `/bookings/create` | `sessionId,partySize,contactName,contactPhone,playerNote,csrfToken` | PLAYER | 创建成功 302 到预约详情 | 人数 ≤ 0 / 超过剧本上限 / 超过余位；场次非 `OPEN` 或已开演；本人已有该场次有效预约；并发下后到者被行锁与唯一索引拒绝 |
| API-13 | GET | `/my/bookings` | `page` | PLAYER | 本人预约分页列表 | — |
| API-14 | GET | `/bookings/detail` | `id` | PLAYER 且本人 | 预约详情（编号、联系人、人数、单价与金额、状态、原场次、改期次数） | 非本人 → 拒绝；不存在 → 404 |
| API-15 | POST | `/bookings/cancel` | `id,csrfToken` | PLAYER 且本人 | 取消成功 302 回我的预约 | 仅 `CONFIRMED` 且场次未开始；否则提示状态不允许/已开演；同事务释放名额 |
| API-16 | GET / POST | `/bookings/reschedule` | GET：`id`；POST：`id,targetSessionId,csrfToken` | PLAYER 且本人 | GET 改期表单（可选目标场次）；POST 成功 302 到预约详情 | 非本人、状态非 `CONFIRMED`、距开演 < 2 小时、已改期过（`reschedule_count >= 1`）、跨剧本、目标不可约或余位不足、目标场次已有本人有效预约；任一步失败整体回滚 |
| API-17 | GET | `/my/reviews` | `page` | PLAYER | 本人评价列表（含审核状态与原因） | — |
| API-18 | GET / POST | `/reviews/create` | GET：`bookingId`；POST：`id?,bookingId,rating,storyRating?,dmRating?,atmosphereRating?,content,csrfToken` | PLAYER 且本人 | GET 评价表单；POST 成功 302 到我的评价 | 非本人、预约非 `COMPLETED`、已有评价（一单一评）、总评分缺失或越界、分项评分越界、内容为空/超长、非 `PENDING` 状态下尝试修改 |

## 2. 管理端

| 编号 | 方法 | 路由 | 参数 | 权限 | 响应 / 结果 | 主要异常与校验 |
| --- | --- | --- | --- | --- | --- | --- |
| API-19 | GET | `/admin/dashboard` | 无 | ADMIN / MANAGER / STAFF / VIEWER | 数据报表页（指标卡 + 本地 ECharts 图表） | 角色不足 403 |
| API-20 | GET | `/admin/api/stats` | `from,to`（可选，日期范围） | ADMIN / MANAGER / STAFF / VIEWER | JSON：`summary`、`trend`、`bookingStatus`、`scriptDemand`、`reviewStatus`、`sessionStatus`（只渲染图表用） | 未登录 302；非管理角色 403；日期格式非法时按默认范围或 400 |
| API-21 | GET | `/admin/rooms` | `keyword,status,page` | ADMIN / MANAGER / STAFF / VIEWER | 房间只读列表 | — |
| API-22 | GET | `/admin/rooms/form` | `id?` | ADMIN / MANAGER | 房间新增/编辑表单（编辑时编号与名称只读灰底） | 不存在的 `id` → 404 |
| API-23 | POST | `/admin/rooms/save` | `id?,roomCode,roomName,capacity,location,status,note,csrfToken` | ADMIN / MANAGER | 保存成功 302 回房间列表 | 编号/名称重复、容量不在 2–30、必填缺失；编辑时忽略前端提交的编号与名称，保留原值 |
| API-24 | POST | `/admin/rooms/status` | `id,status,csrfToken` | ADMIN / MANAGER | 状态变更成功 302 | 存在未结束排期的房间不得转 `MAINTENANCE`/`DISABLED`；非法状态枚举拒绝 |
| API-25 | GET | `/admin/scripts` | `keyword,genre,status,page` | ADMIN / MANAGER | 剧本列表 | — |
| API-26 | GET | `/admin/scripts/form` | `id?` | ADMIN / MANAGER | 剧本新增/编辑表单 | 不存在的 `id` → 404 |
| API-27 | POST | `/admin/scripts/save` | `id?,scriptCode,title,genre,minPlayers,maxPlayers,durationMinutes,difficulty,tags,description,coverPath?,status,csrfToken` + 可选文件 `coverFile`（`multipart/form-data`） | ADMIN / MANAGER | 保存成功 302 回剧本列表 | 编号重复、人数/时长非法、封面非图片类型或 > 2MB 或空文件；文件保存为随机名 |
| API-28 | POST | `/admin/scripts/status` | `id,status,csrfToken` | ADMIN / MANAGER | 启用/停用成功 302 | 仅 `ACTIVE`/`INACTIVE`；停用剧本不可再开放可预约场次 |
| API-29 | GET | `/admin/sessions` | `keyword,date,status,page` | ADMIN / MANAGER | 场次列表 | — |
| API-30 | GET | `/admin/sessions/form` | `id?` | ADMIN / MANAGER | 排期表单 | 不存在的 `id` → 404 |
| API-31 | POST | `/admin/sessions/save` | `id?,scriptId,sessionCode,startTime,endTime,capacity,roomName,dmName,unitPrice,status,remark,csrfToken` | ADMIN / MANAGER | 保存成功 302 回场次列表 | 结束不晚于开始、容量超出剧本人数范围或低于已预约人数、已取消/已结束场次不可改、停用剧本不可开放、房间非 `ACTIVE` 或所选时段与同房间场次重叠 |
| API-32 | POST | `/admin/sessions/cancel` | `id,csrfToken` | ADMIN / MANAGER | 取消成功 302 回场次列表 | 仅未取消、未结束场次；同事务将关联 `CONFIRMED`/`CHECKED_IN` 预约置为 `CANCELLED_BY_STORE`、清零有效容量并写日志 |
| API-33 | GET | `/admin/bookings` | `keyword,status,page` | ADMIN / MANAGER / STAFF | 预约列表 | — |
| API-34 | GET | `/admin/bookings/detail` | `id` | ADMIN / MANAGER / STAFF | 预约详情 | 不存在 → 404 |
| API-35 | POST | `/admin/bookings/status` | `id,status,csrfToken` | ADMIN / MANAGER / STAFF | 状态核销成功 302 回详情/列表 | 到店仅 `CONFIRMED`；未到店仅 `CONFIRMED` 且场次已开始；完成仅 `CHECKED_IN` 且场次已结束；状态变更同事务更新 `booked_count` 并写日志 |
| API-36 | GET | `/admin/reviews` | `status,page` | ADMIN / MANAGER | 评价审核列表（待审核/已发布/已隐藏） | — |
| API-37 | POST | `/admin/reviews/moderate` | `id,status,reason,csrfToken` | ADMIN / MANAGER | 审核成功 302 回评价列表 | 仅 `PUBLISHED`/`HIDDEN`；`reason` 必填；记录审核人与审核时间 |
| API-38 | GET | `/admin/users` | `keyword,status,page` | ADMIN | 用户列表 | 角色不足 403 |
| API-39 | POST | `/admin/users/status` | `id,status,csrfToken` | ADMIN | 启用/禁用成功 302 | 禁止管理员禁用自己；`DISABLED` 用户无法登录 |
| API-40 | GET | `/admin/logs` | `keyword,page` | ADMIN / MANAGER | 操作日志列表（操作人、动作、对象、详情、IP、时间） | — |

> 编号说明：API-01 ～ API-43 按“接口条目”编号；其中 API-01 与 API-41 ～ API-43 为非 Struts 入口，API-11 / API-12 同属 `bookings/create` 一个 Struts 映射，其余每条对应 `struts.xml` 中一个 `<action>`。

## 3. 其他端点（非 Struts）

| 编号 | 方法 | 路由 | 权限 | 响应 / 结果 |
| --- | --- | --- | --- | --- |
| API-41 | GET | `/health` | 公共（不经过 Struts，`struts.action.excludePattern=/health.*`） | JSON：`{"status":"UP","database":"UP","contextPath":"..."}`，进程与数据库均正常返回 200；任一异常返回 503 且对应字段为 `DOWN` |
| API-42 | GET | `/uploads/**` | 已登录（`SecurityFilter` 校验） | 剧本封面等上传文件；未登录 302 到 `/login` |
| API-43 | GET | `/lab3/sessions-legacy.jsp` | 已登录 | 历史实验三分层对照页，不参与正式导航 |

## 4. 报表接口 JSON 字段说明（`/admin/api/stats`）

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `summary` | 对象 | 指标卡汇总：开放场次、已确认预约、已到店、待审核评价、预约总数、剧本总数等 |
| `trend` | 数组 | 按日预约趋势（`{date, count}` 形式，来自 `booking.created_at` 区间聚合） |
| `bookingStatus` | 对象/数组 | 预约各状态数量分布 |
| `scriptDemand` | 数组 | 热门剧本需求排行（按预约单量倒序） |
| `reviewStatus` | 对象/数组 | 评价状态分布（待审核/已发布/已隐藏） |
| `sessionStatus` | 对象/数组 | 场次状态分布 |

前端 `assets/js/admin-charts.js` 读取该 JSON 渲染图表；报错时不显示内部细节。

## 5. 通用异常与状态码约定

| 场景 | HTTP / 表现 | 落点 |
| --- | --- | --- |
| 未登录访问受保护路由 | 302 → `/login`（记录回跳） | `AuthInterceptor` |
| 已登录但角色不足 | 403 页面 | `AuthInterceptor` → `error/403.jsp` |
| CSRF 缺失/伪造、GET 调写接口 | 拒绝请求（错误提示或 403/405） | `AuthInterceptor`、写操作 Action |
| 参数类型非法/缺失 | 400 或表单错误回显 | `BaseAction`、`Validators` |
| 业务规则冲突 | 200 + 表单提示（flash / 字段错误），不落库 | `BusinessException` |
| 记录不存在 | 404 页面 | `notFound()`、`error/404.jsp` |
| 未捕获异常 | 500 错误页，无堆栈/SQL/路径 | `struts.xml` 全局异常映射 → `error.jsp` |
| 数据库不可用 | 业务页错误提示；`/health` 返回 503 | `DbErrors`、`HealthServlet` |
