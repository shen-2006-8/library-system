# CONFIG_CHANGE（CONFIG_RULE）审批链 8 步回归：提议 → 自审 403 → 错角色审 403 → 正确角色复核 APPROVED
#   → 错角色执行 403 → 复核人自己执行 403 → 正确角色执行 EXECUTED → 再执行 409，结束自动还原
$Base = 'http://localhost:8080/bussiness-server'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$KEY = 'renew.times'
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
function Cfg { return (Q "SELECT config_value FROM system_config WHERE config_key='$KEY';")[0] }

$cfg0 = Cfg
$ts0 = (Q "SELECT update_time FROM system_config WHERE config_key='$KEY';")[0]
"基线：$KEY=$cfg0 ；sys_approval=" + ((Q "SELECT COUNT(*) FROM sys_approval;")[0]) + " ；operation_log=" + ((Q "SELECT COUNT(*) FROM operation_log;")[0])

$L = Login 'librarian'; $A = Login 'admin'; $F = Login 'finance2'; $AU = Login 'auditor'

"---- 步骤 1 馆员提议 CONFIG_RULE（$KEY $cfg0 -> 2），应为 PENDING / 复核 ADMIN / 执行 ADMIN ----"
$p1 = Call $L 'Post' '/api/approvals' ('{"bizType":"CONFIG_RULE","bizKey":"' + $KEY + '","title":"业务参数变更（审批链8步回归）","reason":"回归","payload":{"key":"' + $KEY + '","value":"2"}}')
"code=$($p1.code) id=$($p1.data.id) status=$($p1.data.status) proposer=$($p1.data.proposerId) approverRole=$($p1.data.approverRole) executorRole=$($p1.data.executorRole)"
$cId = $p1.data.id

"---- 步骤 2 提议人自审（应 403）----"
$p2 = Call $L 'Post' "/api/approvals/$cId/approve" '{}'
"code=$($p2.code) msg=$($p2.message)"

"---- 步骤 3 错角色复核：财务代审（应 403 应由系统管理员复核）----"
$p3 = Call $F 'Post' "/api/approvals/$cId/approve" '{}'
"code=$($p3.code) msg=$($p3.message)"

"---- 步骤 4 正确角色复核：auditor 复核（应 200 APPROVED，参数未变）----"
$p4 = Call $AU 'Post' "/api/approvals/$cId/approve" '{"remark":"参数复核通过，待另一名管理员落地"}'
"code=$($p4.code) status=$($p4.data.status) approver=$($p4.data.approverId) ；$KEY 此刻=" + (Cfg)

"---- 步骤 5 错角色执行：馆员执行（应 403 应由系统管理员执行）----"
$p5 = Call $L 'Post' "/api/approvals/$cId/execute" '{}'
"code=$($p5.code) msg=$($p5.message)"

"---- 步骤 6 复核人自己执行（应 403 提议人、复核人之外的第三名管理员）----"
$p6 = Call $AU 'Post' "/api/approvals/$cId/execute" '{}'
"code=$($p6.code) msg=$($p6.message)"

"---- 步骤 7 正确角色执行：admin 落地（应 200 EXECUTED + 参数实际变更）----"
$p7 = Call $A 'Post' "/api/approvals/$cId/execute" '{}'
$cfg1 = Cfg
"code=$($p7.code) status=$($p7.data.status) executor=$($p7.data.executorId) ；$KEY : $cfg0 -> $cfg1"
Q "SELECT id,biz_type,status,proposer_id,approver_id,executor_id,executor_role,approve_time,execute_time FROM sys_approval WHERE id=$cId;" | ForEach-Object { $_ -replace "`t", ' | ' }

"---- 步骤 8a 再次执行（应 409 未处于待执行状态）----"
$p8 = Call $A 'Post' "/api/approvals/$cId/execute" '{}'
"code=$($p8.code) msg=$($p8.message)"

"---- 步骤 8b 还原 ----"
Q "UPDATE system_config SET config_value='$cfg0', update_time='$ts0' WHERE config_key='$KEY';" | Out-Null
Q "DELETE FROM sys_approval WHERE id>8; ALTER TABLE sys_approval AUTO_INCREMENT=9;" | Out-Null
Q "DELETE FROM operation_log WHERE id>101; ALTER TABLE operation_log AUTO_INCREMENT=102;" | Out-Null
Q "DELETE FROM login_log WHERE id>411; ALTER TABLE login_log AUTO_INCREMENT=412;" | Out-Null
"还原后：$KEY=" + (Cfg) +
 " ；sys_approval=" + ((Q "SELECT COUNT(*) FROM sys_approval;")[0]) +
 " ；operation_log=" + ((Q "SELECT COUNT(*) FROM operation_log;")[0]) +
 " ；login_log=" + ((Q "SELECT COUNT(*) FROM login_log;")[0])
