# 审批链 8 步回归（真实 HTTP + 库内落地核验），结束自动还原
$Base = 'http://localhost:8080/bussiness-server'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
function Q($sql) {
  $o = @(@($sql) | & $mysql -uroot -p'Shen2006@' --default-character-set=utf8mb4 -D webdb -N -B 2>&1 | Where-Object { $_ -notmatch 'Warning' })
  return ,$o
}
function Login($u) {
  $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
  Invoke-WebRequest -Uri "$Base/api/auth/login" -Method Post -Body "{`"username`":`"$u`",`"password`":`"123456`"}" -ContentType 'application/json;charset=utf-8' -WebSession $s -UseBasicParsing | Out-Null
  return $s
}
function Call($s, $m, $p, $b) {
  if ($b) { $r = Invoke-WebRequest -Uri "$Base$p" -Method $m -Body $b -ContentType 'application/json;charset=utf-8' -WebSession $s -UseBasicParsing }
  else { $r = Invoke-WebRequest -Uri "$Base$p" -Method $m -WebSession $s -UseBasicParsing }
  return ($r.Content | ConvertFrom-Json)
}

$cfg0 = (Q "SELECT config_value FROM system_config WHERE config_key='overdue.fee.per.day';")[0]
$role0 = (Q "SELECT role FROM users WHERE id=14;")[0]
$ts1 = (Q "SELECT update_time FROM system_config WHERE config_key='overdue.fee.per.day';")[0]
"基线：overdue.fee.per.day=$cfg0 ；users#14.role=$role0 ；sys_approval=" + ((Q "SELECT COUNT(*) FROM sys_approval;")[0])

$L = Login 'librarian'; $A = Login 'admin'; $F = Login 'finance2'; $AU = Login 'auditor'

"---- 步骤 1 馆员提议 CONFIG_FEE（费率 0.1 -> 0.2）----"
$p1 = Call $L 'Post' '/api/approvals' '{"bizType":"CONFIG_FEE","bizKey":"overdue.fee.per.day","title":"费率变更（审批链8步回归）","reason":"回归","payload":{"key":"overdue.fee.per.day","value":"0.2"}}'
"code=$($p1.code) id=$($p1.data.id) status=$($p1.data.status) approverRole=$($p1.data.approverRole) executorRole=$($p1.data.executorRole)"
$cId = $p1.data.id

"---- 步骤 2 馆员自审（应 403）----"
$p2 = Call $L 'Post' "/api/approvals/$cId/approve" '{}'
"code=$($p2.code) msg=$($p2.message)"

"---- 步骤 3 管理员代审（应 403 应由财务复核）----"
$p3 = Call $A 'Post' "/api/approvals/$cId/approve" '{}'
"code=$($p3.code) msg=$($p3.message)"

"---- 步骤 4 财务复核（应 200 APPROVED，未落地）----"
$p4 = Call $F 'Post' "/api/approvals/$cId/approve" '{"remark":"费率审核通过"}'
"code=$($p4.code) status=$($p4.data.status) ；config 此刻=" + ((Q "SELECT config_value FROM system_config WHERE config_key='overdue.fee.per.day';")[0])

"---- 步骤 5 馆员越权执行（应 403 应由系统管理员执行）----"
$p5 = Call $L 'Post' "/api/approvals/$cId/execute" '{}'
"code=$($p5.code) msg=$($p5.message)"

"---- 步骤 6 管理员执行 + 配置落地核验 ----"
$p6 = Call $A 'Post' "/api/approvals/$cId/execute" '{}'
$cfg1 = (Q "SELECT config_value FROM system_config WHERE config_key='overdue.fee.per.day';")[0]
"code=$($p6.code) status=$($p6.data.status) ；overdue.fee.per.day: $cfg0 -> $cfg1"
Q "SELECT id,biz_type,status,proposer_id,approver_id,executor_id,executor_role FROM sys_approval WHERE id=$cId;" | ForEach-Object { $_ -replace "`t", ' | ' }

"---- 步骤 7 管理员提议 PRIVILEGE（wang -> LIBRARIAN）----"
$p7 = Call $A 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"ROLE-14","title":"角色调整（wang → 图书管理员）","reason":"审批链8步回归","payload":{"userId":14,"role":"LIBRARIAN"}}'
"code=$($p7.code) id=$($p7.data.id) status=$($p7.data.status) approverRole=$($p7.data.approverRole) executorRole=$($p7.data.executorRole)"
$rId = $p7.data.id

"---- 步骤 8a auditor 复核（应 200 EXECUTED）+ 角色落地核验 ----"
$p8 = Call $AU 'Post' "/api/approvals/$rId/approve" '{"remark":"另一管理员复核"}'
$role1 = (Q "SELECT role FROM users WHERE id=14;")[0]
"code=$($p8.code) status=$($p8.data.status) ；users#14.role: $role0 -> $role1"
Q "SELECT id,biz_type,status,proposer_id,approver_id,executor_id,executor_role,approve_time,execute_time FROM sys_approval WHERE id=$rId;" | ForEach-Object { $_ -replace "`t", ' | ' }

"---- 步骤 8b 还原 ----"
Q "UPDATE users SET role='READER', department='读者' WHERE id=14; UPDATE sys_user_role SET role_code='READER' WHERE user_id=14;" | Out-Null
Q "UPDATE system_config SET config_value='$cfg0', update_time='$ts1' WHERE config_key='overdue.fee.per.day';" | Out-Null
Q "DELETE FROM sys_approval WHERE id>8; ALTER TABLE sys_approval AUTO_INCREMENT=9;" | Out-Null
Q "DELETE FROM operation_log WHERE id>101; ALTER TABLE operation_log AUTO_INCREMENT=102;" | Out-Null
Q "DELETE FROM login_log WHERE id>411; ALTER TABLE login_log AUTO_INCREMENT=412;" | Out-Null
"还原后：config=" + ((Q "SELECT config_value FROM system_config WHERE config_key='overdue.fee.per.day';")[0]) +
 " ；users#14=" + ((Q "SELECT role FROM users WHERE id=14;")[0]) +
 " ；sys_approval=" + ((Q "SELECT COUNT(*) FROM sys_approval;")[0]) +
 " ；operation_log=" + ((Q "SELECT COUNT(*) FROM operation_log;")[0]) +
 " ；login_log=" + ((Q "SELECT COUNT(*) FROM login_log;")[0])
