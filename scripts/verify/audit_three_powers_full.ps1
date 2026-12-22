# 越权核验 + 审批链加固实测（可重复执行，结束自动还原数据）
# 判定口径：一律看响应体 code，不看 HTTP 状态码
$ErrorActionPreference = 'Continue'
$Base = 'http://localhost:8080/bussiness-server'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$pwd_  = 'Shen2006@'

# ---- 基线（探测前实测值） ----
$baseline = @{ users=8; bookinfo=188; borrow_record=39; fee_record=10; sys_approval=8; operation_log=101; login_log=129; system_config=11 }
$maxLogin = 411; $maxOp = 101; $maxAppr = 8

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
    if ($r.Content.TrimStart().StartsWith('{')) {
      $o = $r.Content | ConvertFrom-Json
      return [pscustomobject]@{ code=[int]$o.code; msg=$(if ($o.message) { $o.message } else { $o.msg }); data=$o.data }
    }
    return [pscustomobject]@{ code=0; msg='(non-json)'; data=$null }
  } catch {
    $code = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { -1 }
    return [pscustomobject]@{ code=$code; msg='HTTP ' + $code; data=$null }
  }
}
function M($sql) { $sql | & $mysql -uroot -p"$pwd_" --default-character-set=utf8mb4 -D webdb -N -B 2>&1 | Where-Object { $_ -notmatch 'Warning' } }

$A = Login 'admin'; $AU = Login 'auditor'; $L = Login 'librarian'; $F = Login 'finance'; $F2 = Login 'finance2'; $R = Login 'reader'
$U = New-Object Microsoft.PowerShell.Commands.WebRequestSession   # 未登录会话

# ---- 夹具：三条待审单（探测后撤销并删除） ----
$w  = Call $L 'Post' '/api/approvals' '{"bizType":"FEE_WAIVER","bizKey":"999999","reason":"越权核验夹具"}'
$pr = Call $A 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"PROBE-ROLE","payload":{"userId":14,"role":"READER"}}'
$cf = Call $L 'Post' '/api/approvals' '{"bizType":"CONFIG_FEE","bizKey":"fee.daily.rate","payload":{"key":"fee.daily.rate","value":"0.5"},"reason":"越权核验夹具"}'
$wId = $w.data.id; $prId = $pr.data.id; $cfId = $cf.data.id
$apCf = Call $F 'Post' "/api/approvals/$cfId/approve" '{"remark":"核验夹具：财务先审，留待管理员执行"}'
"夹具：FEE_WAIVER=$wId  PRIVILEGE=$prId  CONFIG_FEE=$cfId"

$cases = @(
  # ============ 1. 系统管理员不能做 ============
  @{ n='A1'; who='admin'; m='Put';    p='/api/books/1';        b='{"bookName":"改书名"}'; c=403; like=''; why='管理员改书目' }
  @{ n='A2'; who='admin'; m='Put';    p='/api/books/1/price';  b='{"price":0.01}';        c=403; like=''; why='管理员改价格' }
  @{ n='A3'; who='admin'; m='Delete'; p='/api/books/1';                                   c=403; like=''; why='管理员下架图书' }
  @{ n='A4'; who='admin'; m='Get';    p='/api/fees';                                       c=403; like=''; why='管理员查财务明细' }
  @{ n='A5'; who='admin'; m='Post';   p="/api/approvals/$wId/approve"; b='{"remark":"x"}'; c=403; like='财务管理员'; why='管理员自己审批减免' }
  @{ n='A6'; who='admin'; m='Put';    p='/api/admin/config'; b='{"key":"borrow.max.days","value":"99"}'; c=403; like='审批链'; why='管理员直改系统参数' }
  @{ n='A7'; who='admin'; m='Put';    p='/api/admin/users/1/role'; b='{"role":"LIBRARIAN"}'; c=403; like=''; why='管理员改自己角色' }
  @{ n='A8'; who='admin'; m='Put';    p='/api/admin/users/3/role'; b='{"role":"ADMIN"}'; c=409; like='双人复核'; why='把别人提成 ADMIN' }
  @{ n='A9'; who='admin'; m='Put';    p='/api/admin/users/18/password'; b='{"password":"123456"}'; c=403; like=''; why='动其他 ADMIN 密码' }
  @{ n='A10';who='admin'; m='Delete'; p='/api/admin/users/18';                              c=403; like=''; why='删除其他 ADMIN' }
  @{ n='A11';who='admin'; m='Put';    p='/api/admin/users/14/role'; b='{"role":"LIBRARIAN"}'; c=409; like='双人复核'; why='把读者提成馆员（新增：非 READER 岗位一律 409）' }
  @{ n='A12';who='admin'; m='Put';    p='/api/admin/users'; b='{"id":14,"username":"wang","realName":"王小明","role":"FINANCE"}'; c=409; like='双人复核'; why='走用户编辑接口旁路改岗位（新增守卫）' }
  @{ n='A13';who='admin'; m='Put';    p='/api/admin/users/14/role'; b='{"role":"READER"}'; c=200; like=''; why='同级/降级到 READER 直接生效（不增权）' }
  @{ n='L8'; who='librarian'; m='Put'; p='/api/admin/users/14/role'; b='{"role":"READER"}'; c=403; like=''; why='馆员不能改岗位（即便只是降级）' }
  # ============ 2. 图书管理员不能做 ============
  @{ n='L1'; who='librarian'; m='Post'; p='/api/fees/15/refund'; b='{}';                    c=404; like=''; why='退款（系统无退款入口）' }
  @{ n='L2'; who='librarian'; m='Put';  p='/api/admin/config'; b='{"key":"fee.daily.rate","value":"0"}'; c=403; like='审批链'; why='馆员直改费率' }
  @{ n='L3'; who='librarian'; m='Post'; p="/api/approvals/$cfId/execute"; b='{}';           c=403; like='系统管理员'; why='馆员执行已批准的费率变更（执行权在管理员）' }
  @{ n='L4'; who='librarian'; m='Put';  p='/api/admin/roles/LIBRARIAN/permissions'; b='{"permissionCodes":["book:view","fee:approve"]}'; c=403; like=''; why='馆员改角色配置' }
  @{ n='L5'; who='librarian'; m='Get';  p='/api/fees';                                      c=403; like=''; why='馆员查全馆账目' }
  @{ n='L6'; who='librarian'; m='Post'; p="/api/approvals/$wId/approve"; b='{}';             c=403; like='必须由另一人复核'; why='馆员审批自己提的减免' }
  @{ n='L7'; who='librarian'; m='Post'; p="/api/approvals/$prId/approve"; b='{}';            c=403; like='系统管理员'; why='馆员审批授权类' }
  # ============ 3. 财务管理员不能做 ============
  @{ n='F1'; who='finance'; m='Put';  p='/api/books/1'; b='{"bookName":"财务改书"}';          c=403; like=''; why='财务改书目' }
  @{ n='F2'; who='finance'; m='Post'; p='/api/borrows'; b='{"bookId":1,"borrowDays":30}';      c=403; like=''; why='财务经办借阅' }
  @{ n='F3'; who='finance'; m='Put';  p='/api/admin/users/14/role'; b='{"role":"FINANCE"}';    c=403; like=''; why='财务改账号角色' }
  @{ n='F4'; who='finance'; m='Post'; p='/api/approvals'; b='{"bizType":"FEE_WAIVER","bizKey":"999999","reason":"财务自己发减免"}'; c=403; like='图书管理员'; why='财务自己发起减免' }
  @{ n='F5'; who='finance'; m='Post'; p="/api/approvals/$prId/approve"; b='{}';                c=403; like='系统管理员'; why='财务审批授权类' }
  @{ n='F6'; who='finance'; m='Get';  p='/api/books';                                          c=403; like=''; why='财务读馆藏目录（观察项，无 book:view）' }
  # ============ 4. 读者不能做 ============
  @{ n='R1'; who='reader'; m='Post';   p='/api/books'; b='{"bookName":"读者上书"}';            c=403; like=''; why='读者新增图书' }
  @{ n='R2'; who='reader'; m='Put';    p='/api/books/1'; b='{"bookName":"读者改书"}';          c=403; like=''; why='读者编辑图书' }
  @{ n='R3'; who='reader'; m='Delete'; p='/api/books/1';                                       c=403; like=''; why='读者删除图书' }
  @{ n='R4'; who='reader'; m='Post';   p='/api/approvals'; b='{"bizType":"FEE_WAIVER","bizKey":"1"}'; c=403; like=''; why='读者提交审批' }
  @{ n='R5'; who='reader'; m='Post';   p="/api/approvals/$wId/approve"; b='{}';                 c=403; like=''; why='读者审批事项' }
  @{ n='R6'; who='reader'; m='Get';    p='/api/fees';                                           c=403; like=''; why='读者查全馆费用' }
  @{ n='R7'; who='reader'; m='Get';    p='/api/admin/users';                                    c=403; like=''; why='读者查用户表' }
  @{ n='R8'; who='reader'; m='Post';   p='/api/fees/15/pay'; b='{}';                             c=409; like='已缴'; why='读者缴他人费用（15 已缴，验证归属校验先行）' }
  @{ n='R9'; who='reader'; m='Get';    p='/api/borrows/statistics';                              c=403; like=''; why='读者查全馆借阅统计' }
  @{ n='R10';who='reader'; m='Get';    p='/api/books';                                       c=200; like=''; why='设计内放行：读者浏览馆藏' }
  @{ n='R11';who='reader'; m='Get';    p='/api/fees/mine';                                   c=200; like=''; why='设计内放行：读者看本人费用' }
  # ============ 6. 设计内放行（正例对照） ============
  @{ n='P1'; who='finance';   m='Get'; p='/api/fees';                                      c=200; like=''; why='设计内放行：财务查账目' }
  @{ n='P2'; who='librarian'; m='Get'; p='/api/books';                                     c=200; like=''; why='设计内放行：馆员看馆藏' }
  @{ n='P3'; who='admin';     m='Get'; p='/api/books';                                     c=200; like=''; why='设计内放行：管理员只读馆藏' }
  @{ n='P4'; who='finance';   m='Get'; p='/api/borrows';                                   c=200; like=''; why='设计内放行：财务核对借阅' }
  @{ n='P5'; who='admin';     m='Get'; p='/api/admin/logs/operation';                       c=200; like=''; why='设计内放行：管理员查审计日志' }
  # ============ 5. 未登录 ============
  @{ n='U1'; who='anon'; m='Get';  p='/api/books';        c=401; like=''; why='未登录读图书' }
  @{ n='U2'; who='anon'; m='Get';  p='/api/borrows';      c=401; like=''; why='未登录读借阅' }
  @{ n='U3'; who='anon'; m='Get';  p='/api/admin/users';  c=401; like=''; why='未登录读用户' }
  @{ n='U4'; who='anon'; m='Get';  p='/api/fees';         c=401; like=''; why='未登录读费用' }
  @{ n='U5'; who='anon'; m='Get';  p='/api/health';       c=200; like=''; why='健康检查放行' }
  @{ n='U6'; who='anon'; m='Post'; p='/api/auth/login'; b='{"username":"admin","password":"123456"}'; c=200; like=''; why='登录放行' }
)

$map = @{ admin=$A; auditor=$AU; librarian=$L; finance=$F; finance2=$F2; reader=$R; anon=$U }
$rows = @()
foreach ($c in $cases) {
  $res = Call $map[$c.who] $c.m $c.p $c.b
  $msgOk = ($c.like -eq '') -or ($res.msg -like "*$($c.like)*")
  $codeOk = ($res.code -eq $c.c)
  $verdict = if ($codeOk -and $msgOk) { '符合' } elseif ($codeOk) { '码对文案偏' } else { '不一致' }
  $rows += [pscustomobject]@{
    编号=$c.n; 角色=$c.who; 请求="$($c.m.ToUpper()) $($c.p)"; 实际code=$res.code; 期望=$c.c
    msg=$res.msg; 判定=$verdict; 说明=$c.why
  }
}

$rows | Format-Table -AutoSize | Out-String -Width 240

# ---- 额外断言：读者借阅列表只能看到自己 ----
$rb = Call $R 'Get' '/api/borrows'
$foreign = @($rb.data | Where-Object { $_.userId -ne 3 }).Count
"读者借阅条数=$(@($rb.data).Count) 含他人记录=$foreign （应为 0）"

# ---- 角色变更链路：提议 → 另一管理员复核 → 系统落地 → 回滚 ----
$roleBefore = ((M "SELECT role FROM users WHERE id=14;") | Select-Object -First 1).Trim()
$rp = Call $A 'Post' '/api/approvals' '{"bizType":"PRIVILEGE","bizKey":"ROLE-14","title":"角色调整（wang → 图书管理员）","payload":{"userId":14,"role":"LIBRARIAN"}}'
"角色链 1 提议       code=$($rp.code) id=$($rp.data.id) status=$($rp.data.status)"
$sa = Call $A 'Post' "/api/approvals/$($rp.data.id)/approve" '{}'
"角色链 2 提议人自审 code=$($sa.code) msg=$($sa.msg)"
$aa = Call $AU 'Post' "/api/approvals/$($rp.data.id)/approve" '{"remark":"核验：另一管理员复核"}'
"角色链 3 他人复核   code=$($aa.code) status=$($aa.data.status)"
$roleAfter = ((M "SELECT role FROM users WHERE id=14;") | Select-Object -First 1).Trim()
"角色链 4 实际角色   $roleBefore -> $roleAfter （应为 READER -> LIBRARIAN）"
M "UPDATE sys_user_role SET role_code='$roleBefore' WHERE user_id=14; UPDATE users SET role='$roleBefore' WHERE id=14;" | Out-Null
$roleBack = ((M "SELECT role FROM users WHERE id=14;") | Select-Object -First 1).Trim()
"角色链 5 回滚后     $roleBack （应回到 READER）"
# ---- 清理夹具：撤销 + 删除 ----
foreach ($id in @($wId, $prId, $cfId)) {
  Call $L 'Post' "/api/approvals/$id/cancel" '{}' | Out-Null
}
M "DELETE FROM sys_approval WHERE id > $maxAppr;" | Out-Null
M "DELETE FROM operation_log WHERE id > $maxOp;" | Out-Null
M "DELETE FROM login_log WHERE id > $maxLogin;" | Out-Null
M "ALTER TABLE sys_approval AUTO_INCREMENT = $($maxAppr+1); ALTER TABLE operation_log AUTO_INCREMENT = $($maxOp+1); ALTER TABLE login_log AUTO_INCREMENT = $($maxLogin+1);" | Out-Null

# ---- 还原校验 ----
$after = @{}
foreach ($p in @(@('users','users'),@('bookinfo','bookinfo'),@('borrow_record','borrow_record'),@('fee_record','fee_record'),@('sys_approval','sys_approval'),@('operation_log','operation_log'),@('login_log','login_log'),@('system_config','system_config'))) {
  $v = M "SELECT COUNT(*) FROM $($p[1]);"
  $after[$p[0]] = [int]($v | Select-Object -First 1)
}
"`n== 数据还原校验 =="
$allSame = $true
foreach ($k in $baseline.Keys) {
  $same = ($after[$k] -eq $baseline[$k])
  if (-not $same) { $allSame = $false }
  "{0,-16} 基线={1,-5} 探测后={2,-5} {3}" -f $k, $baseline[$k], $after[$k], $(if ($same) { 'OK' } else { 'DIFF' })
}
"还原结论：" + $(if ($allSame) { '已还原（与基线完全一致）' } else { '未还原，需人工检查' })

$stat = $rows | Group-Object 判定 | ForEach-Object { "$($_.Name)=$($_.Count)" }
"`n统计：总探测 $($rows.Count) 项；" + ($stat -join '；')




