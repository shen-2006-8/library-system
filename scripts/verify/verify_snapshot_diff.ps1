# 快照核对：把 sql/deploy/webdb_dump.sql 导入临时库 webdb_snapshot，逐表比对规范行串 MD5 与行数
# 只读操作（临时库用完即删），不影响 webdb 业务库
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path))
$dump = Join-Path $root 'sql\deploy\webdb_dump.sql'
$tables = @('users', 'bookinfo', 'borrow_record', 'fee_record', 'sys_approval', 'operation_log', 'login_log', 'system_config')

function Clean($lines) {
  return ,@($lines | Where-Object { $_ -notmatch 'Warning' -and $_ -notmatch 'Using a password' })
}

function Run($sql, $db) {
  if ($db) { $raw = @(@($sql) | & $mysql -uroot -p'Shen2006@' --default-character-set=utf8mb4 -D $db -N -B 2>&1) }
  else { $raw = @(@($sql) | & $mysql -uroot -p'Shen2006@' --default-character-set=utf8mb4 -N -B 2>&1) }
  return ,(Clean $raw)
}

Run 'DROP DATABASE IF EXISTS webdb_snapshot; CREATE DATABASE webdb_snapshot DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;' $null | Out-Null
$importCmd = '"' + $mysql + '" -uroot -pShen2006@ --default-character-set=utf8mb4 webdb_snapshot < "' + $dump + '"'
cmd /c $importCmd 2>&1 | Where-Object { $_ -notmatch 'Warning' } | Out-Null

"表名            行数(现网/快照)  规范行串MD5(现网)                   规范行串MD5(快照)                   判定"
"------          ---------------  ----------------------------------  ----------------------------------  ----"
$allOk = $true
foreach ($t in $tables) {
  $cols = (Run "SELECT GROUP_CONCAT(COLUMN_NAME ORDER BY ORDINAL_POSITION) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='webdb_snapshot' AND TABLE_NAME='$t';" $null)[0]
  $expr = "CONCAT_WS('#', " + (($cols -split ',') -join ', ') + ')'
  $q = "SET SESSION group_concat_max_len=100000000; SELECT COUNT(*), IFNULL(MD5(GROUP_CONCAT($expr ORDER BY id SEPARATOR ';')),'-') FROM $t;"
  $live = (Run $q 'webdb')[0]
  $snap = (Run $q 'webdb_snapshot')[0]
  $lc, $lm = $live -split "`t"
  $sc, $sm = $snap -split "`t"
  $ok = ($lc -eq $sc) -and ($lm -eq $sm)
  if (-not $ok) { $allOk = $false }
  "{0,-15} {1,6} / {2,-8} {3}  {4}  {5}" -f $t, $lc, $sc, $lm, $sm, ($(if ($ok) { '一致' } else { '不一致' }))
}
""
if ($allOk) { "快照核对：8 张表行数与规范行串 MD5 全部一致（等价于逐条 diff = 0）" } else { "快照核对：存在不一致，见上表" }
Run 'DROP DATABASE IF EXISTS webdb_snapshot;' $null | Out-Null
