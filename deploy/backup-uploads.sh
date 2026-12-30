#!/usr/bin/env bash
# ============================================================
# 上传封面自动备份脚本（重新部署前 / 每日定时均可调用）
#
# 背景：封面图片保存在部署目录的 uploads/covers/ 下，不随 WAR 打包，
#       重新部署（覆盖 WAR / 重新展开）会丢失，部署脚本需先备份再发布。
#
# 用法：
#   ./deploy/backup-uploads.sh                                   # 读 $CATALINA_BASE
#   ./deploy/backup-uploads.sh /opt/tomcat/webapps/script-booking-system
#   ./deploy/backup-uploads.sh <应用部署目录> /var/backups/script-booking
#
# 选项（环境变量）：BACKUP_DIR 备份目录（默认 ./backup）、KEEP 保留份数（默认 10）
# 权限：脚本内 umask 077，新建备份目录为 700、备份包为 600（仅运行用户可读写）；已有目录请按
#       deploy/README.md 第 3 节手动收紧为 700。
# 退出码：0 备份成功或无需备份（目录不存在）；1 参数错误或备份失败
# ============================================================
set -u
# 备份包含封面图片与结构信息，按最小权限原则收紧默认权限（新建目录 700 / 文件 600）
umask 077

usage() {
    echo "用法: $0 [应用部署目录] [备份目录]" >&2
    echo "  应用部署目录默认 \$CATALINA_BASE/webapps/script-booking-system" >&2
    exit 2
}

# 第一个参数是部署目录，第二个参数或 BACKUP_DIR 是备份根目录
if [ "${1:-}" = "-h" ] || [ "${1:-}" = "--help" ]; then
    usage
fi
WEBAPP="${1:-${CATALINA_BASE:+$CATALINA_BASE/webapps/script-booking-system}}"
if [ -z "$WEBAPP" ]; then
    echo "错误: 未指定应用部署目录，且未设置 CATALINA_BASE" >&2
    usage
fi

BACKUP_ROOT="${2:-${BACKUP_DIR:-./backup}}"
KEEP="${KEEP:-10}"
# 归一化末尾斜杠，避免路径拼接出现 //
WEBAPP="${WEBAPP%/}"
BACKUP_ROOT="${BACKUP_ROOT%/}"
SRC="$WEBAPP/uploads/covers"

if [ ! -d "$SRC" ]; then
    echo "跳过: 未找到上传目录 $SRC（首次部署或从未上传过封面时可忽略）"
    exit 0
fi

STAMP="$(date +%Y%m%d-%H%M%S)"
if [ ! -d "$BACKUP_ROOT" ]; then
    mkdir -p "$BACKUP_ROOT" || { echo "错误: 无法创建备份目录 $BACKUP_ROOT" >&2; exit 1; }
    chmod 700 "$BACKUP_ROOT" 2>/dev/null || true
fi
DEST="$BACKUP_ROOT/uploads-$STAMP.tar.gz"
TMP="$BACKUP_ROOT/.uploads-$STAMP.tar.gz.tmp"

file_count="$(find "$SRC" -type f ! -name 'README.txt' | wc -l | tr -d ' ')"
if [ "$file_count" -eq 0 ]; then
    echo "跳过: $SRC 下没有上传文件（仅有占位 README.txt），无需备份"
    exit 0
fi

# 先写临时文件再改名，避免定时任务在写入中途被中断留下半个压缩包
if ! tar -czf "$TMP" -C "$SRC" --exclude='README.txt' . ; then
    rm -f "$TMP"
    echo "错误: 打包 $SRC 失败" >&2
    exit 1
fi
mv -f "$TMP" "$DEST"
# 显式收紧备份包权限：仅属主可读写（600）；umask 已设为 077，这里再做一次幂等兜底
chmod 600 "$DEST" 2>/dev/null || true

# 只保留最近 KEEP 份
if [ "$KEEP" -gt 0 ] 2>/dev/null; then
    ls -1t "$BACKUP_ROOT"/uploads-*.tar.gz 2>/dev/null | awk -v keep="$KEEP" 'NR > keep' | while read -r old; do
        rm -f "$old"
    done
fi

echo "已备份 $file_count 个封面文件 -> $DEST"
echo "恢复: mkdir -p \"$SRC\" && tar -xzf \"$DEST\" -C \"$SRC\""
