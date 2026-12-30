# deploy/ · 部署脚本与模板索引

本目录集中存放**部署与运维用到的可执行脚本和模板文件**，配合仓库根目录 [DEPLOY.md](../DEPLOY.md) 使用。
脚本本身不含任何口令与主机信息，参数通过命令行或环境变量传入。

## 1. 文件清单

| 文件 | 用途 | 谁在用 / 何时用 |
| --- | --- | --- |
| [`backup-uploads.sh`](backup-uploads.sh) | 备份部署目录下 `uploads/covers/` 的封面图片，打包为 `uploads-YYYYmmdd-HHMMSS.tar.gz`，默认保留最近 10 份 | 重新部署 WAR 前、每日定时任务（Linux / Git Bash） |
| [`backup-uploads.ps1`](backup-uploads.ps1) | 同上，Windows PowerShell 5.1+ 版本，打包为 `uploads-YYYYmmdd-HHMMSS.zip` | 重新部署 WAR 前、Windows 任务计划 |
| [`verify.sh`](verify.sh) | 部署后一键验证：首页 / 登录页、`/health`、静态资源、受保护页面跳转等 5 项检查，全部通过退出码 0 | 部署或重新部署后（Linux / macOS / Git Bash） |
| [`verify.ps1`](verify.ps1) | 同上，Windows PowerShell 版本 | 部署或重新部署后（Windows） |
| [`setenv.sh.template`](setenv.sh.template) | 独立 Tomcat 实例的 `bin/setenv.sh` 模板：`JAVA_HOME`、`CATALINA_BASE`、端口、`DB_*` 环境变量 | 新建独立实例时复制为 `bin/setenv.sh` |
| [`setenv.bat.template`](setenv.bat.template) | 同上，Windows `bin/setenv.bat` 模板 | 新建独立实例时复制为 `bin/setenv.bat` |
| [`tomcat/conf/server.xml.template`](tomcat/conf/server.xml.template) | `conf/server.xml` 模板，端口用 `${HTTP_PORT}` 等占位符，由 `setenv` 注入 | 新建独立实例时复制为 `conf/server.xml` |
| [`tomcat/conf/Catalina/localhost/app.xml.template`](tomcat/conf/Catalina/localhost/app.xml.template) | 上下文描述符模板，`docBase` 指向 WAR 解压目录，文件名决定上下文路径（`ROOT.xml` → `/`，`sk.xml` → `/sk`） | 需要把上下文路径外置时 |

> 上传封面自动备份的方案说明、恢复步骤与定时调度见 [DEPLOY.md 第 5.2 节](../DEPLOY.md#52-上传封面自动备份与恢复部署脚本--定时任务)；
> 封面目录本身的提示见 [`src/main/webapp/uploads/covers/README.txt`](../src/main/webapp/uploads/covers/README.txt)。

## 2. backup-uploads.sh（Linux / Git Bash / macOS）

```bash
# 不带参数：读 $CATALINA_BASE，备份 <CATALINA_BASE>/webapps/script-booking-system/uploads/covers
export CATALINA_BASE=/opt/tomcat-sk
./deploy/backup-uploads.sh

# 显式指定应用部署目录与备份目录
./deploy/backup-uploads.sh /opt/tomcat-sk/webapps/script-booking-system /var/backups/script-booking
```

| 参数 / 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| 第 1 个参数（应用部署目录） | `$CATALINA_BASE/webapps/script-booking-system` | 已解压的 Web 应用目录，脚本读取其下的 `uploads/covers/` |
| 第 2 个参数或 `BACKUP_DIR` | `./backup` | 备份包输出根目录，实际文件在 `<BACKUP_DIR>/uploads-YYYYmmdd-HHMMSS.tar.gz` |
| `KEEP` | `10` | 保留最近多少份备份，超出自动删除最旧的 |
| 退出码 | — | `0` 备份成功或无需备份（目录不存在或仅有占位 `README.txt`）；`1` 备份失败；`2` 用法错误 |

- 只打包真实上传的封面文件，占位说明 `README.txt` 不纳入压缩包；先写 `.uploads-<时间戳>.tar.gz.tmp` 再改名，避免定时任务读到半成品；
- 上传目录不存在时输出 `跳过: 未找到上传目录 ...` 并退出 0，不会让定时任务报红。

Linux cron（每天 23:30）：

```cron
30 23 * * * /opt/script-booking/deploy/backup-uploads.sh /opt/tomcat-sk/webapps/script-booking-system /var/backups/script-booking
```

重新部署前先备份再覆盖 WAR：

```bash
./deploy/backup-uploads.sh "$CATALINA_BASE/webapps/script-booking-system" /var/backups/script-booking \
  && cp target/script-booking-system.war "$CATALINA_BASE/webapps/"
```

## 3. backup-uploads.ps1（Windows PowerShell 5.1+）

```powershell
# 读 $env:CATALINA_BASE，备份 <CATALINA_BASE>\webapps\script-booking-system\uploads\covers
powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1

# 显式指定目录与保留份数
powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1 `
    -WebApp D:\deploy\tomcat9\webapps\script-booking-system `
    -BackupDir D:\deploy\backup -Keep 10
```

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `-WebApp` | `$env:CATALINA_BASE\webapps\script-booking-system` | 已解压的 Web 应用目录 |
| `-BackupDir` | `.\backup` | 备份包输出目录，文件为 `uploads-YYYYmmdd-HHMMSS.zip` |
| `-Keep` | `10` | 保留最近份数 |
| 退出码 | — | `0` 成功或无需备份（目录不存在 / 仅有 `README.txt`）；`1` 备份失败；`2` 用法错误 |

Windows 任务计划（每天 23:30；先把脚本复制到固定位置，避免路径随仓库移动失效）：

```bat
schtasks /Create /SC DAILY /ST 23:30 /TN "script-booking-backup-uploads" /F ^
  /TR "powershell -ExecutionPolicy Bypass -File D:\deploy\scripts\backup-uploads.ps1 -WebApp D:\deploy\tomcat9\webapps\script-booking-system -BackupDir D:\deploy\backup"
```

恢复（把最近一份备份解回部署目录）：

```bash
# Linux
tar -xzf /var/backups/script-booking/uploads-<时间戳>.tar.gz -C "$CATALINA_BASE/webapps/script-booking-system/uploads/covers"
```

```powershell
# Windows
Expand-Archive -Path D:\deploy\backup\uploads-<时间戳>.zip `
    -DestinationPath D:\deploy\tomcat9\webapps\script-booking-system\uploads\covers -Force
```

## 4. verify.sh / verify.ps1（部署后验证）

```bash
bash deploy/verify.sh http://127.0.0.1:8080/script-booking-system   # 预期 5 项 [PASS]，退出码 0
```

```powershell
powershell -ExecutionPolicy Bypass -File deploy\verify.ps1 -BaseUrl http://127.0.0.1:8080/script-booking-system
```

参数为应用根地址（默认 `http://127.0.0.1:8080/script-booking-system`）；任一项失败退出码为 1，输出 `[FAIL] 检查项 实际值`，便于脚本或 CI 判断。

## 5. 模板文件

| 模板 | 复制到 | 占位符 / 说明 |
| --- | --- | --- |
| `setenv.sh.template` / `setenv.bat.template` | 独立实例 `bin/setenv.sh` / `bin/setenv.bat` | `JAVA_HOME`、`CATALINA_BASE`、`HTTP_PORT`、`DB_URL` / `DB_USERNAME` / `DB_PASSWORD`、`DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` |
| `tomcat/conf/server.xml.template` | 独立实例 `conf/server.xml` | `${HTTP_PORT}`、`${SHUTDOWN_PORT}` 等占位符由 `setenv` 提供 |
| `tomcat/conf/Catalina/localhost/app.xml.template` | 独立实例 `conf/Catalina/localhost/ROOT.xml` 等 | `docBase` 指向 WAR 解压目录；文件名即上下文路径 |

完整步骤（独立 Tomcat 实例、端口与上下文路径外置、健康检查、故障分支）见 [DEPLOY.md](../DEPLOY.md)：
第 3 节“准备独立的 Tomcat 实例”、第 6 节“数据库连接与外部配置”、第 7.1 节“健康检查与一键验证”、附录 C“部署检查清单”。
