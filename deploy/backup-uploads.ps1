# ============================================================
# 上传封面自动备份脚本（Windows / PowerShell 5.1+）
#
# 用法：
#   powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1
#   powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1 `
#       -WebApp D:\deploy\tomcat9\webapps\script-booking-system `
#       -BackupDir D:\deploy\backup -Keep 10
#
# 退出码：0 备份成功或无需备份；1 参数错误或备份失败
# 定时示例（每天 23:30，将脚本复制到 D:\deploy\scripts\ 后注册）：
#   schtasks /Create /SC DAILY /ST 23:30 /TN "script-booking-backup-uploads" /F `
#     /TR "powershell -ExecutionPolicy Bypass -File D:\deploy\scripts\backup-uploads.ps1 -WebApp D:\deploy\tomcat9\webapps\script-booking-system -BackupDir D:\deploy\backup"
# ============================================================
param(
    [string]$WebApp = "",
    [string]$BackupDir = ".\backup",
    [int]$Keep = 10
)

$ErrorActionPreference = "Stop"

if (-not $WebApp) {
    if ($env:CATALINA_BASE) {
        $WebApp = Join-Path $env:CATALINA_BASE "webapps\script-booking-system"
    } else {
        Write-Host "错误: 未指定 -WebApp，且未设置 CATALINA_BASE" -ForegroundColor Red
        Write-Host "用法: powershell -ExecutionPolicy Bypass -File deploy\backup-uploads.ps1 -WebApp <应用部署目录> [-BackupDir <备份目录>] [-Keep 10]"
        exit 2
    }
}

$src = Join-Path ($WebApp.TrimEnd('\')) "uploads\covers"
if (-not (Test-Path $src)) {
    Write-Host "跳过: 未找到上传目录 $src（首次部署或从未上传过封面时可忽略）"
    exit 0
}

# 只统计真实上传的封面文件，占位说明 README.txt 不纳入备份
$files = @(Get-ChildItem -Path $src -File | Where-Object { $_.Name -ne "README.txt" })
if ($files.Count -eq 0) {
    Write-Host "跳过: $src 下没有上传文件（仅有占位 README.txt），无需备份"
    exit 0
}

if (-not (Test-Path $BackupDir)) {
    try {
        New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
    } catch {
        Write-Host "错误: 无法创建备份目录 ${BackupDir}: $($_.Exception.Message)" -ForegroundColor Red
        exit 1
    }
}

$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$dest = Join-Path $BackupDir ("uploads-{0}.zip" -f $stamp)
$tmp = [System.IO.Path]::ChangeExtension($dest, ".tmp.zip")

try {
    # 先写临时包再改名，避免中途中断留下半个压缩包
    # 只打包真实上传的文件，占位 README.txt 不进压缩包
    Compress-Archive -Path ($files | ForEach-Object { $_.FullName }) -DestinationPath $tmp -Force
    Move-Item -Path $tmp -Destination $dest -Force
} catch {
    Remove-Item -Path $tmp -ErrorAction SilentlyContinue
    Write-Host "错误: 打包 $src 失败: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

# 权限收紧：备份包关闭继承，仅当前运行用户可读写（对应 Linux 的 chmod 600）。
# 备份目录若在共享位置，建议按 deploy/README.md 第 3 节用 icacls 收紧为仅当前用户与管理员可访问。
$currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
& icacls $dest /inheritance:r /grant:r "${currentUser}:F" 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "警告: 无法收紧备份包权限，请手动执行 icacls `"$dest`" /inheritance:r /grant:r `"${currentUser}:F`"" -ForegroundColor Yellow
}

# 只保留最近 Keep 份
if ($Keep -gt 0) {
    Get-ChildItem -Path $BackupDir -Filter "uploads-*.zip" -File |
        Sort-Object LastWriteTime -Descending |
        Select-Object -Skip $Keep |
        ForEach-Object { Remove-Item -Path $_.FullName -Force -ErrorAction SilentlyContinue }
}

Write-Host ("已备份 {0} 个封面文件 -> {1}" -f $files.Count, $dest)
Write-Host ("恢复: Expand-Archive -Path `"{0}`" -DestinationPath `"{1}`" -Force" -f $dest, $src)
exit 0
