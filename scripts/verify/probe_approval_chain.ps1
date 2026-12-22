# 审批链制衡实测：提议/自审/越权审/撤销，全程不留业务数据副作用
$Base = 'http://localhost:8080/bussiness-server'

function Login($user) {
  $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
  Invoke-WebRequest -Uri "$Base/api/auth/login" -Method Post `
    -Body "{`"username`":`"$user`",`"password`":`"123456`"}" `
    -ContentType 'application/json;charset=utf-8' -WebSession $s -UseBasicParsing | Out-Null
  return $s
}
function Call($session, $method, $path, $body) {
  try {
    if ($body) {
      $r = Invoke-WebRequest -Uri "$Base$path" -Method $method -Body $body -ContentType 'application/json;charset=utf-8' -WebSession $session -UseBasicParsing
    } else {
      $r = Invoke-WebRequest -Uri "$Base$path" -Method $method -WebSession $session -UseBasicParsing
    }
    return ($r.Content | ConvertFrom-Json)
  } catch { return [pscustomobject]@{ code = -1; message = $_.Exception.Message } }
}

$lib = Login 'librarian'; $fin = Login 'finance'; $adm = Login 'admin'; $aud = Login 'auditor'

"== 1) 馆员按业务事实提议减免（借阅记录 999999，仅用于验证链路）=="
$p = Call $lib 'Post' '/api/approvals' '{"bizType":"FEE_WAIVER","bizKey":"999999","reason":"核验用"}'
"code=$($p.code) id=$($p.data.id) status=$($p.data.status) approverRole=$($p.data.approverRole) executorRole=$($p.data.executorRole)"
$id = $p.data.id

"== 2) 馆员自己审批自己的提议 =="
$a1 = Call $lib 'Post' "/api/approvals/$id/approve" '{"remark":"自己批"}'
"code=$($a1.code) msg=$($a1.message)"

"== 3) 管理员替财务审批（越权复核）=="
$a2 = Call $adm 'Post' "/api/approvals/$id/approve" '{"remark":"管理员越权"}'
"code=$($a2.code) msg=$($a2.message)"

"== 4) 财务审批，但业务事实不存在（应回滚，不产生减免）=="
$a3 = Call $fin 'Post' "/api/approvals/$id/approve" '{"remark":"财务批"}'
"code=$($a3.code) msg=$($a3.message)"

"== 5) 提议人撤销 =="
$c = Call $lib 'Post' "/api/approvals/$id/cancel" '{}'
"code=$($c.code) status=$($c.data.status)"

"== 6) 管理员给自己提权（应被 guard 拦下）=="
$p2 = Call $adm 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"SELF","payload":{"userId":1,"role":"ADMIN"}}'
"code=$($p2.code) msg=$($p2.message)"

"== 7) 管理员给读者提权为馆员 → 另一管理员复核 =="
$p3 = Call $adm 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"PROMOTE","payload":{"userId":3,"role":"LIBRARIAN"}}'
"propose code=$($p3.code) id=$($p3.data.id)"
$id3 = $p3.data.id
$s1 = Call $adm 'Post' "/api/approvals/$id3/approve" '{}'
"同一管理员自审 code=$($s1.code) msg=$($s1.message)"
$c3 = Call $adm 'Post' "/api/approvals/$id3/cancel" '{}'
"撤销 code=$($c3.code) status=$($c3.data.status)"
"== 8) 馆员/财务能否审批授权类事项 =="
$p4 = Call $adm 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"PROBE","payload":{"userId":14,"role":"READER"}}'
$id4 = $p4.data.id
$l1 = Call $lib 'Post' "/api/approvals/$id4/approve" '{}'
$f1 = Call $fin 'Post' "/api/approvals/$id4/approve" '{}'
"馆员审批 code=$($l1.code) msg=$($l1.message)"
"财务审批 code=$($f1.code) msg=$($f1.message)"
$c4 = Call $adm 'Post' "/api/approvals/$id4/cancel" '{}'
"撤销 code=$($c4.code)"
