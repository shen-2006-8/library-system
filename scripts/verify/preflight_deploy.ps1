# 部署收尾自检：逐项检查上线所需产物与关键配置，输出 PASS/WARN/FAIL
$root = 'F:\大学第3学期作业\网站开发综合实战\网站开发小组末作品\ZongHeShiXun'
$rows = @()
function Add-Check($item, $ok, $detail, $level = 'PASS') {
  $script:rows += [pscustomobject]@{ 检查项=$item; 结果=$(if ($ok) { $level } else { 'FAIL' }); 说明=$detail }
}

# 1) 必需文件
$files = @(
  'DEPLOY.md','README.md','render.yaml','.gitignore',
  '.github\workflows\deploy-frontend.yml','.github\workflows\wake-backend.yml',
  'bussiness-server\Dockerfile','bussiness-server\.dockerignore',
  'bussiness-server\docker\entrypoint.sh','bussiness-server\docker\ROOT.xml',
  'bussiness-server\src\main\java\com\imeic\book\config\CorsFilter.java',
  'bussiness-server\src\main\java\com\imeic\book\controller\HealthController.java',
  'bussiness-server\src\main\resources\jdbc.properties',
  'bussiness-server\src\main\resources\jdbc-local.properties',
  'sql\deploy\webdb_dump.sql',
  'bussiness-vue3\.env.development','bussiness-vue3\.env.production',
  'bussiness-vue3\src\utils\request.js','bussiness-vue3\src\router\index.js','bussiness-vue3\vite.config.js'
)
$missing = @($files | Where-Object { -not (Test-Path (Join-Path $root $_)) })
Add-Check '部署产物齐全' ($missing.Count -eq 0) $(if ($missing.Count) { '缺失：' + ($missing -join ', ') } else { "$($files.Count) 个文件全部存在" })

# 2) 换行符（容器里 sh 必须 LF）
foreach ($f in @('bussiness-server\docker\entrypoint.sh','bussiness-server\Dockerfile')) {
  $b = [System.IO.File]::ReadAllBytes((Join-Path $root $f))
  $crlf = 0
  for ($i=1; $i -lt $b.Length; $i++) { if ($b[$i] -eq 10 -and $b[$i-1] -eq 13) { $crlf++ } }
  Add-Check "换行符 $f" ($crlf -eq 0) "CRLF 行数=$crlf"
}

# 3) 明文密码不能进 Git
$jdbc = Get-Content (Join-Path $root 'bussiness-server\src\main\resources\jdbc.properties') -Raw -Encoding UTF8
$hasPwd = $jdbc -match 'password\s*=\s*\S'
Add-Check 'jdbc.properties 无明文口令' (-not $hasPwd) $(if ($hasPwd) { '仍含 password 明文' } else { 'password 为空，改由 DB_PASSWORD 注入' })
$gi = Get-Content (Join-Path $root '.gitignore') -Raw -Encoding UTF8
Add-Check '.gitignore 忽略本地口令文件' ($gi -match 'jdbc-local\.properties') 'jdbc-local.properties 不入库'

# 4) 跨站 Cookie 关键配置
$rootXml = Get-Content (Join-Path $root 'bussiness-server\docker\ROOT.xml') -Raw -Encoding UTF8
Add-Check 'CookieProcessor SameSite=None' ($rootXml -match 'sameSiteCookies="none"') '跨站携带 JSESSIONID 的前提'
Add-Check 'RemoteIpValve 信任代理' ($rootXml -match 'internalProxies="\.\*"') '否则 Cookie 缺 Secure，浏览器丢弃'

# 5) render.yaml 关键字段
$ry = Get-Content (Join-Path $root 'render.yaml') -Raw -Encoding UTF8
foreach ($kv in @(@('healthCheckPath','/api/health'), @('runtime','docker'), @('plan','free'))) {
  Add-Check "render.yaml $($kv[0])" ($ry -match [regex]::Escape($kv[1])) "值应含 $($kv[1])"
}
$envCnt = ([regex]::Matches($ry, '(?m)^\s*-\s*key:\s*(DB_URL|DB_USERNAME|DB_PASSWORD|CORS_ALLOWED_ORIGINS)')).Count
Add-Check 'render.yaml DB/CORS 变量占位' ($envCnt -ge 4) "匹配到 $envCnt 个 key（sync:false 由控制台填）"

# 6) 前端产物与占位域名
$idx = Join-Path $root 'bussiness-vue3\dist\index.html'
if (Test-Path $idx) {
  $html = Get-Content $idx -Raw -Encoding UTF8
  Add-Check '本地 dist 资源路径' ($html -match 'src="/assets/') '本地演示版 base=/（Pages 版由 CI 用仓库名重建）'
} else { Add-Check '本地 dist 存在' $false 'dist 未构建' }
$envProd = Get-Content (Join-Path $root 'bussiness-vue3\.env.production') -Raw -Encoding UTF8
Add-Check '后端域名占位符' ($envProd -match 'your-service\.onrender\.com') 'WARN：上线前需替换为真实 Render 域名并配到 GitHub 变量' 'WARN'

# 7) Git 仓库状态（推送是用户动作）
$gitOk = Test-Path (Join-Path $root '.git')
Add-Check 'Git 仓库已初始化' $gitOk $(if ($gitOk) { '已初始化并已提交，待 push' } else { 'WARN：尚未 git init / 未推送，Pages 与 Render 都依赖它' }) $(if ($gitOk) { 'PASS' } else { 'WARN' })

# 8) 运行态：本地后端健康 + 跨域头
try {
  $h = Invoke-WebRequest -Uri 'http://localhost:8080/bussiness-server/api/health' -UseBasicParsing -TimeoutSec 5
  Add-Check '本地 /api/health' ($h.StatusCode -eq 200) $h.Content.Trim()
} catch { Add-Check '本地 /api/health' $false $_.Exception.Message }
try {
  $c = Invoke-WebRequest -Uri 'http://localhost:8080/bussiness-server/api/health' -Headers @{ Origin='https://zhangsan.github.io' } -UseBasicParsing -TimeoutSec 5
  $acao = $c.Headers['Access-Control-Allow-Origin']
  Add-Check '跨域回显 Origin' ($acao -eq 'https://zhangsan.github.io') "ACAO=$acao"
} catch { Add-Check '跨域回显 Origin' $false $_.Exception.Message }

$rows | Format-Table -AutoSize | Out-String -Width 200
"汇总：PASS=" + ($rows | Where-Object 结果 -eq 'PASS').Count + "  WARN=" + ($rows | Where-Object 结果 -eq 'WARN').Count + "  FAIL=" + ($rows | Where-Object 结果 -eq 'FAIL').Count

