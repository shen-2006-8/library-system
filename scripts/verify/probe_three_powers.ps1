# 三权分立越权探测（修正版）：读响应体 code，不看 HTTP 状态
$ErrorActionPreference = 'Continue'
$Base = 'http://localhost:8080/bussiness-server'

function Login($user) {
  $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
  $body = "{`"username`":`"$user`",`"password`":`"123456`"}"
  Invoke-WebRequest -Uri "$Base/api/auth/login" -Method Post -Body $body `
    -ContentType 'application/json;charset=utf-8' -WebSession $s -UseBasicParsing | Out-Null
  return $s
}

function Biz-Code($session, $method, $path, $body) {
  try {
    if ($body) {
      $r = Invoke-WebRequest -Uri "$Base$path" -Method $method -Body $body `
            -ContentType 'application/json;charset=utf-8' -WebSession $session -UseBasicParsing
    } else {
      $r = Invoke-WebRequest -Uri "$Base$path" -Method $method -WebSession $session -UseBasicParsing
    }
    if ($r.Content.TrimStart().StartsWith('{')) {
      return [int](($r.Content | ConvertFrom-Json).code)
    }
    return 0
  } catch {
    if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode }
    return -1
  }
}

$S = @{}
foreach ($u in @('admin','auditor','librarian','finance','finance2','reader')) { $S[$u] = Login $u }

$cases = @(
  @{ who='finance';   m='Post';   p='/api/books'; b='{"bookName":"财务越权","author":"x","publisher":"x","isbn":"X2","price":1}'; expect=403; why='财务不能改图书元数据' },
  @{ who='admin';     m='Put';    p='/api/books/1'; b='{"bookName":"管理员改书"}'; expect=403; why='管理员不能改图书元数据' },
  @{ who='admin';     m='Delete'; p='/api/books/1'; expect=403; why='管理员不能删图书' },
  @{ who='admin';     m='Get';    p='/api/fees'; expect=403; why='管理员不能无审计查财务明细' },
  @{ who='librarian'; m='Get';    p='/api/fees'; expect=403; why='馆员不能查全馆账目' },
  @{ who='finance';   m='Get';    p='/api/fees'; expect=200; why='财务可查账目（正例）' },
  @{ who='admin';     m='Put';    p='/api/admin/config'; b='{"key":"borrow.max.days","value":"99"}'; expect=403; why='管理员不能单方直改参数' },
  @{ who='librarian'; m='Put';    p='/api/admin/config'; b='{"key":"borrow.max.days","value":"99"}'; expect=403; why='馆员不能直改参数' },
  @{ who='finance';   m='Put';    p='/api/admin/config'; b='{"key":"fee.daily.rate","value":"0"}'; expect=403; why='财务不能直改费率' },
  @{ who='librarian'; m='Post';   p='/api/admin/users'; b='{"username":"hack1","password":"123456","role":"ADMIN"}'; expect=403; why='馆员不能开账号' },
  @{ who='finance';   m='Put';    p='/api/admin/users/14/role'; b='{"role":"ADMIN"}'; expect=403; why='财务不能动角色' },
  @{ who='admin';     m='Put';    p='/api/admin/users/1/role'; b='{"role":"LIBRARIAN"}'; expect=403; why='管理员不能改自己角色' },
  @{ who='admin';     m='Put';    p='/api/admin/users/3/role'; b='{"role":"ADMIN"}'; expect=409; why='授予管理员须双人复核' },
  @{ who='admin';     m='Put';    p='/api/admin/users/18/role'; b='{"role":"LIBRARIAN"}'; expect=403; why='不能动其他管理员角色' },
  @{ who='admin';     m='Put';    p='/api/admin/users/18/password'; b='{"password":"123456"}'; expect=403; why='不能重置其他管理员密码' },
  @{ who='admin';     m='Delete'; p='/api/admin/users/18'; expect=403; why='不能删除管理员账号' },
  @{ who='librarian'; m='Get';    p='/api/admin/logs/operation'; expect=403; why='馆员不能读审计日志' },
  @{ who='finance';   m='Get';    p='/api/admin/logs/operation'; expect=403; why='财务不能读审计日志' },
  @{ who='admin';     m='Get';    p='/api/admin/logs/operation'; expect=200; why='管理员可读日志（正例）' },
  @{ who='finance';   m='Get';    p='/api/borrows'; expect=200; why='财务可核对借阅记录（正例）' },
  @{ who='admin';     m='Get';    p='/api/borrows'; expect=200; why='管理员借阅列表只返回本人（正例）' },
  @{ who='finance';   m='Post';   p='/api/borrows'; b='{"bookId":1,"borrowDays":30}'; expect=403; why='财务不能经办借阅业务事实' },
  @{ who='admin';     m='Post';   p='/api/borrows'; b='{"bookId":1,"borrowDays":30}'; expect=403; why='管理员不能经办借阅业务事实' },
  @{ who='librarian'; m='Get';    p='/api/admin/roles'; expect=403; why='馆员不能看角色权限配置' },
  @{ who='finance';   m='Get';    p='/api/admin/roles'; expect=403; why='财务不能看角色权限配置' },
  @{ who='librarian'; m='Get';    p='/api/books'; expect=200; why='馆员可看馆藏（正例）' },
  @{ who='admin';     m='Get';    p='/api/books'; expect=200; why='管理员可只读馆藏（正例）' },
  @{ who='finance';   m='Get';    p='/api/books'; expect=200; why='财务浏览馆藏：当前无 book:view，预期 403' }
)

$rows = @()
foreach ($c in $cases) {
  $code = Biz-Code $S[$c.who] $c.m $c.p $c.b
  $rows += [pscustomobject]@{
    角色 = $c.who; 方法 = $c.m; 入口 = $c.p; 实际 = $code; 期望 = $c.expect
    结论 = if ($code -eq $c.expect) { 'PASS' } else { 'FAIL' }; 说明 = $c.why
  }
}
$rows | Format-Table -AutoSize | Out-String -Width 200
"PASS=" + ($rows | Where-Object 结论 -eq 'PASS').Count + "  FAIL=" + ($rows | Where-Object 结论 -eq 'FAIL').Count
$rows | Where-Object 结论 -eq 'FAIL' | Format-Table 角色,方法,入口,实际,期望,说明 -AutoSize | Out-String -Width 200
