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

## 4. 备份文件权限管控（必须遵守）

备份包内含用户上传的剧本封面与目录结构，且会长期保留最近 10 份；按最小权限原则，备份文件只允许运行备份的账号与管理员读取，避免同一主机上的其他账号浏览或篡改备份。

### 4.1 Linux / Git Bash

- 脚本已内置权限收紧：`umask 077` 使新建备份目录为 `700`、备份包为 `600`，并在打包完成后显式执行 `chmod 600 "$DEST"`（幂等兜底）。
- 已存在的备份目录不会被 `umask` 追溯，请手动收紧一次：

```bash
# 备份目录仅属主可进入（700），已有备份包仅属主可读写（600）
chown -R script-booking:script-booking /var/backups/script-booking
chmod 700 /var/backups/script-booking
chmod 600 /var/backups/script-booking/uploads-*.tar.gz

# 核对（预期目录 700、备份包 600）
stat -c '%a %U:%G %n' /var/backups/script-booking /var/backups/script-booking/uploads-*.tar.gz
```

- 定时任务与重新部署脚本使用运行 Tomcat 的同一账号（如 `script-booking`），不要用 `root` 执行备份，避免生成 `root:root` 的 600 文件导致恢复时无权读取。
- 恢复时同样以该账号解压，解压后确认 `uploads/covers` 对 Tomcat 进程可读（目录 755 / 文件 644 由部署目录的属主决定，不影响备份包本身的 600 权限）。

### 4.2 Windows / PowerShell

- `backup-uploads.ps1` 在生成备份包后调用 `icacls` 关闭继承并只授权当前运行用户（`/inheritance:r /grant:r "<当前用户>:F"`），等效于 Linux 的 `chmod 600`；若 `icacls` 执行失败会输出黄色警告，需按提示手动执行。
- 建议备份目录也仅授权当前用户与管理员（首次创建后执行一次）：

```powershell
$me = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
icacls D:\deploy\backup /inheritance:r /grant:r "${me}:(OI)(CI)F"
icacls D:\deploy\backup /T /C          # 核对：仅当前用户、SYSTEM、Administrators 具有访问权限
```

- Windows 任务计划同理，配置为在运行 Tomcat 的账号（或专用备份账号）下执行，不以 SYSTEM 生成备份包后无法被当前用户读取。

> 说明：备份包不包含数据库口令等密钥（口令只存在于环境变量 / `db.properties`，不进压缩包），收紧权限的目的是防止同一台主机上的其他低权限账号读取业务上传文件或替换备份。该权限设置已在 `deploy/backup-uploads.sh` / `deploy/backup-uploads.ps1` 中实现，并在 2026-12-30 的 Git Bash 实测中验证脚本生成备份成功（Windows 文件系统不保留 POSIX 位，Linux 上由 `umask 077 + chmod 600` 保证 600）。

## 5. verify.sh / verify.ps1（部署后验证）

```bash
bash deploy/verify.sh http://127.0.0.1:8080/script-booking-system   # 预期 5 项 [PASS]，退出码 0
```

```powershell
powershell -ExecutionPolicy Bypass -File deploy\verify.ps1 -BaseUrl http://127.0.0.1:8080/script-booking-system
```

参数为应用根地址（默认 `http://127.0.0.1:8080/script-booking-system`）；任一项失败退出码为 1，输出 `[FAIL] 检查项 实际值`，便于脚本或 CI 判断。

## 6. 模板文件

| 模板 | 复制到 | 占位符 / 说明 |
| --- | --- | --- |
| `setenv.sh.template` / `setenv.bat.template` | 独立实例 `bin/setenv.sh` / `bin/setenv.bat` | `JAVA_HOME`、`CATALINA_BASE`、`HTTP_PORT`、`DB_URL` / `DB_USERNAME` / `DB_PASSWORD`、`DB_POOL_MAX` / `DB_POOL_TIMEOUT_MS` / `DB_POOL_VALIDATE_TIMEOUT_SECONDS`（均可选，缺省取 `db.pool.properties`） |
| `tomcat/conf/server.xml.template` | 独立实例 `conf/server.xml` | `${HTTP_PORT}`、`${SHUTDOWN_PORT}` 等占位符由 `setenv` 提供 |
| `tomcat/conf/Catalina/localhost/app.xml.template` | 独立实例 `conf/Catalina/localhost/ROOT.xml` 等 | `docBase` 指向 WAR 解压目录；文件名即上下文路径 |

完整步骤（独立 Tomcat 实例、端口与上下文路径外置、健康检查、故障分支）见 [DEPLOY.md](../DEPLOY.md)：
第 3 节“准备独立的 Tomcat 实例”、第 6 节“数据库连接与外部配置”、第 7.1 节“健康检查与一键验证”、附录 C“部署检查清单”。
