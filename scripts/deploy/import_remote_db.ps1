<#
.SYNOPSIS
  把 sql/deploy 下的快照导入到云端 MySQL（Aiven / TiDB / 其他 MySQL 8 兼容服务）。

.DESCRIPTION
  只做三件事：建库 → 导 webdb_dump.sql → 建 approval_request 视图，然后自检行数。
  不改任何业务表结构，不写任何凭据到文件。

.EXAMPLE
  .\import_remote_db.ps1 -DbHost mysql-xxxx.aivencloud.com -Port 12345 -User avnadmin -Password '***' -SslMode REQUIRED
#>
param(
  [Parameter(Mandatory = $true)][string]$DbHost,
  [Parameter(Mandatory = $true)][int]$Port,
  [Parameter(Mandatory = $true)][string]$User,
  [Parameter(Mandatory = $true)][string]$Password,
  [string]$Database = 'webdb',
  # Aiven 必须 REQUIRED/DISABLED 之类；本机 MySQL 用 DISABLED
  [string]$SslMode = 'REQUIRED',
  [string]$MysqlExe = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$dump = Join-Path $root 'sql\deploy\webdb_dump.sql'
$view = Join-Path $root 'sql\deploy\approval_request_view.sql'
foreach ($f in @($dump, $view)) { if (-not (Test-Path -LiteralPath $f)) { throw "缺少文件：$f" } }

function Invoke-Sql([string]$sql, [string]$db) {
  $args = @("-h$DbHost", "-P$Port", "-u$User", "-p$Password", '--default-character-set=utf8mb4',
            "--ssl-mode=$SslMode", '--connect-timeout=30', '-N', '-B')
  if ($db) { $args += $db }
  $args += @('-e', $sql)
  $out = & $MysqlExe @args 2>&1
  if ($LASTEXITCODE -ne 0) { throw ($out -join "`n") }
  return ,@($out)
}

Write-Host "== 1/4 建库 $Database ==" -ForegroundColor Cyan
Invoke-Sql "CREATE DATABASE IF NOT EXISTS ``$Database`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" $null | Out-Null

Write-Host "== 2/4 导入 webdb_dump.sql（11 张表 + 数据）==" -ForegroundColor Cyan
# 用 source 走文件，避免 PowerShell 管道改动编码
$srcCmd = "source " + ($dump -replace '\\', '/')
Invoke-Sql $srcCmd $Database | Out-Null

Write-Host "== 3/4 建 approval_request 视图 ==" -ForegroundColor Cyan
Invoke-Sql ("source " + ($view -replace '\\', '/')) $Database | Out-Null

Write-Host "== 4/4 自检 ==" -ForegroundColor Cyan
$checks = @(
  @{ label = 'bookinfo';        sql = "SELECT COUNT(*) FROM bookinfo;" },
  @{ label = 'users';           sql = "SELECT COUNT(*) FROM users;" },
  @{ label = 'borrow_record';   sql = "SELECT COUNT(*) FROM borrow_record;" },
  @{ label = 'fee_record';      sql = "SELECT COUNT(*) FROM fee_record;" },
  @{ label = 'sys_approval';    sql = "SELECT COUNT(*) FROM sys_approval;" },
  @{ label = 'operation_log';   sql = "SELECT COUNT(*) FROM operation_log;" },
  @{ label = 'login_log';       sql = "SELECT COUNT(*) FROM login_log;" },
  @{ label = 'system_config';   sql = "SELECT COUNT(*) FROM system_config;" },
  @{ label = 'approval_request(视图)'; sql = "SELECT COUNT(*) FROM approval_request;" },
  @{ label = 'ADMIN 权限数';     sql = "SELECT COUNT(*) FROM sys_role_permission WHERE role_code='ADMIN';" }
)
$expect = @{ 'bookinfo' = 188; 'users' = 8; 'borrow_record' = 39; 'fee_record' = 10; 'sys_approval' = 8;
             'operation_log' = 101; 'login_log' = 129; 'system_config' = 11; 'approval_request(视图)' = 8; 'ADMIN 权限数' = 8 }
$allOk = $true
foreach ($c in $checks) {
  $v = (Invoke-Sql $c.sql $Database)[0]
  $ok = ($v -eq $expect[$c.label])
  if (-not $ok) { $allOk = $false }
  "{0,-22} {1,6}  期望 {2,4}  {3}" -f $c.label, $v, $expect[$c.label], $(if ($ok) { 'OK' } else { '**不一致**' })
}

if ($allOk) { Write-Host "`n结果：云端库与快照完全一致（8 表 + 视图 + 权限矩阵）" -ForegroundColor Green }
else { Write-Host "`n结果：存在不一致，见上表" -ForegroundColor Yellow }
