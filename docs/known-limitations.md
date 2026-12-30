# 已知限制

1. V1.0 为单门店系统，不支持多门店数据隔离。
2. 不接入支付、短信、邮件、微信登录、第三方票务或消息推送。
3. 拼场允许单人起约；是否达到开本最少人数由门店人工确认，没有定时自动成团或解散任务。
4. 场次状态由管理人员手动维护，没有后台调度器按时间自动从 `OPEN` 切换为 `IN_PROGRESS` 或 `COMPLETED`。
5. 玩家只能修改 `PENDING` 评价；已发布或隐藏的评价不能再次编辑。
6. 用户管理只提供查询与启停，不提供后台新增用户、角色分配与密码重置；注册仅面向玩家角色，注册密码要求为 8–50 位且同时包含字母和数字。
7. 剧本封面上传保存在部署目录 `/uploads/covers/`，重新部署 WAR 会丢失（规避方式见 `DEPLOY.md` 5.1）；未实现图床、图片裁剪或对象存储。
8. 数据库连接由 `util/Database.java` 内置轻量连接池管理；**代码中不保留任何连接池 / 连接参数默认值**，默认值唯一来源为 `src/main/resources/db.pool.properties`（随 WAR 打包到 `WEB-INF/classes/`，`db.pool.max=10`、`db.pool.timeoutMs=5000`、`db.pool.validateTimeoutSeconds=2`，另含本地连接默认值 `db.url` / `db.username` / `db.password` / `db.driver`），可按「环境变量 `DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` / `DB_POOL_VALIDATE_TIMEOUT_SECONDS` > `db.properties` 或 `-Dscriptbooking.config` 外部文件 > `db.pool.properties`」覆盖；缺项或非法值在类加载阶段快速失败（`IllegalStateException`，提示缺失的配置键）；归还时回滚未提交事务、`isValid` 校验，无第三方依赖；未实现空闲连接超时收缩、JMX 监控与多数据源，生产可保持 `Database.getConnection()` 门面替换为 Tomcat JNDI DataSource / HikariCP。
9. 登录失败限流（账号 + IP，10 分钟 5 次失败锁 5 分钟）的计数保存在 JVM 内存中，单实例有效，多实例部署时按实例独立；未实现验证码与“记住我”。生产环境还应由反向代理启用 HTTPS 与 Secure Cookie。
10. 操作日志保存在数据库中，未实现归档、导出与防篡改存储。
11. 访问日志过滤器输出到容器日志，未接入集中式日志系统。
12. 容器化文件（`Dockerfile`、`docker-compose.yml`）配置完整但当前开发机因安全策略禁用 WSL，未实跑验证；正式部署以独立 Tomcat 9 实例路线为准。
13. **预约余位并发校验的边界与后续优化**：下单、改期、取消、完成/未到店等写路径均在同一事务内 `SELECT ... FOR UPDATE` 锁场次行（改期按场次 id 升序锁两侧），配合条件更新 `booked_count + ? BETWEEN 0 AND capacity`、库侧 CHECK 与生成列唯一索引 `uk_booking_active` 兜底；**尚未完成自动化双会话并发压测**（`docs/test-report.md` 第 12 节如实列为未执行项）。残余风险与后续方案：① 热点场次高峰时请求在行锁上串行排队，借用连接等待超过 `db.pool.timeoutMs` 会返回“数据库连接繁忙”，可在网关或应用层对下单接口做令牌桶限流/排队削峰；② 连接池为单 JVM 进程内（每实例上限 `db.pool.max`），多实例部署时一致性依赖数据库行锁，需按实例分别配置池参数并监控 `Database.createdCount()` / `idleCount()`；③ 后续可引入 Redis 分布式锁或消息队列串行化热点场次，但当前规模（单门店、9 张表）以数据库行锁为最简单可靠的方案；④ 若未来把 `booked_count` 改为异步缓存或分库分表，需重新设计一致性方案并做压测验证。
