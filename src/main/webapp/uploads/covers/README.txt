店长/管理员在后台"剧本管理 → 编辑剧本"上传的封面图片保存在部署后的
uploads/covers/ 目录（本目录仅作占位，保证 WAR 包内目录结构存在）。

注意：
1. 重新部署 WAR 会覆盖部署目录，上传的封面会丢失，请提前备份部署目录下的
   uploads/covers/，重新部署后再拷回。
2. 随包自带的封面与轮播图位于 assets/img/，重新部署不会丢失。
3. 上传仅支持 jpg / jpeg / png / webp / gif / svg，且不超过 2MB。

自动备份（部署脚本 / 定时任务直接调用；脚本位于仓库根目录的 deploy/ 目录：
deploy/backup-uploads.sh 与 deploy/backup-uploads.ps1，清单与参数见 deploy/README.md）：
4. Linux / Git Bash：
   ./deploy/backup-uploads.sh <应用部署目录> [备份目录]
   应用部署目录默认 $CATALINA_BASE/webapps/script-booking-system，备份目录默认 ./backup；
   打包为 backup/uploads-YYYYmmdd-HHMMSS.tar.gz，默认保留最近 10 份（环境变量 KEEP 可调）。
5. Windows PowerShell：
   powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1 ^
       -WebApp D:\deploy\tomcat9\webapps\script-booking-system -BackupDir D:\deploy\backup
   打包为 uploads-YYYYmmdd-HHMMSS.zip，默认保留最近 10 份。
6. 重新部署前自动备份（建议写进发布步骤）：
   ./deploy/backup-uploads.sh "$CATALINA_BASE/webapps/script-booking-system" /var/backups/script-booking \
     && cp target/script-booking-system.war "$CATALINA_BASE/webapps/"
7. 每日定时备份：
   Linux cron：30 23 * * * /opt/script-booking/deploy/backup-uploads.sh /opt/tomcat/webapps/script-booking-system /var/backups/script-booking
   Windows 任务计划：schtasks /Create /SC DAILY /ST 23:30 /TN "script-booking-backup-uploads" /F /TR "powershell -ExecutionPolicy Bypass -File D:\deploy\scripts\backup-uploads.ps1 -WebApp D:\deploy\tomcat9\webapps\script-booking-system -BackupDir D:\deploy\backup"
8. 恢复（重新部署并展开 WAR 之后执行，把最近一份备份覆盖回去）：
   Linux：  tar -xzf /var/backups/script-booking/uploads-<时间戳>.tar.gz -C "$CATALINA_BASE/webapps/script-booking-system/uploads/covers"
   Windows：Expand-Archive -Path D:\deploy\backup\uploads-<时间戳>.zip -DestinationPath D:\deploy\tomcat9\webapps\script-booking-system\uploads\covers -Force
详细说明见仓库根目录 DEPLOY.md 第 5.2 节，以及 deploy/README.md（脚本清单、参数、cron / 任务计划示例）。
