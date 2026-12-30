# 已知限制

1. V1.0 为单门店系统，不支持多门店数据隔离。
2. 不接入支付、短信、邮件、微信登录、第三方票务或消息推送。
3. 拼场允许单人起约；是否达到开本最少人数由门店人工确认，没有定时自动成团或解散任务。
4. 场次状态由管理人员手动维护，没有后台调度器按时间自动从 `OPEN` 切换为 `IN_PROGRESS` 或 `COMPLETED`。
5. 玩家只能修改 `PENDING` 评价；已发布或隐藏的评价不能再次编辑。
6. 用户管理只提供查询与启停，不提供后台新增用户、角色分配与密码重置；注册仅面向玩家角色，注册密码要求为 8–50 位且同时包含字母和数字。
7. 剧本封面上传保存在部署目录 `/uploads/covers/`，重新部署 WAR 会丢失（规避方式见 `DEPLOY.md` 5.1）；未实现图床、图片裁剪或对象存储。
8. 数据库连接由 `util/Database.java` 内置轻量连接池管理；池参数不写死在代码里，默认值在 `src/main/resources/db.pool.properties`（随 WAR 打包到 `WEB-INF/classes/`，`db.pool.max=10`、`db.pool.timeoutMs=5000`），可按「环境变量 `DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` > `db.properties` 或 `-Dscriptbooking.config` 外部文件 > `db.pool.properties` > 代码兜底」覆盖；归还时回滚未提交事务、`isValid` 校验，无第三方依赖；未实现空闲连接超时收缩、JMX 监控与多数据源，生产可保持 `Database.getConnection()` 门面替换为 Tomcat JNDI DataSource / HikariCP。
9. 登录失败限流（账号 + IP，10 分钟 5 次失败锁 5 分钟）的计数保存在 JVM 内存中，单实例有效，多实例部署时按实例独立；未实现验证码与“记住我”。生产环境还应由反向代理启用 HTTPS 与 Secure Cookie。
10. 操作日志保存在数据库中，未实现归档、导出与防篡改存储。
11. 访问日志过滤器输出到容器日志，未接入集中式日志系统。
12. 容器化文件（`Dockerfile`、`docker-compose.yml`）配置完整但当前开发机因安全策略禁用 WSL，未实跑验证；正式部署以独立 Tomcat 9 实例路线为准。
