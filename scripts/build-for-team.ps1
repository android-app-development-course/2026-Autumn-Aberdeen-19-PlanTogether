# 打一个「组员装完就能用」的 APK：把后端地址烧进去。
#
# 两种用法：
#
#   1) 已经部署到服务器（推荐）—— 直接指定地址，不再探测：
#        powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1 -Server http://47.xx.xx.xx:8080
#
#   2) 后端还在自己电脑上 —— 让脚本自己找本机地址：
#        powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1
#
# 走 (1) 的话，组员装完打开就一直能用，跟你电脑开不开机无关。
# 走 (2) 的话，你换网络 / 路由器重新分配 IP 就得重打一次包。
#
# 它会：
#   1. 拿到地址（-Server 直接给，或者探测本机所有 IPv4）
#   2. 逐个探活 <地址>/api/health，只留下真的通的
#   3. 把这些地址用逗号串起来传给 gradle，编出一个自带地址的 APK
#   4. 复制到 dist\app-debug.apk，并打印组员该怎么用
param(
    [string]$Server = ""
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$port = 8080

if ($Server) {
    Write-Host "== 1/4 使用指定服务器地址 ==" -ForegroundColor Cyan
    Write-Host "   $Server"
    $ips = @()   # 跳过探测，直接用 -Server
} else {
    Write-Host "== 1/4 探测本机地址 ==" -ForegroundColor Cyan
    # 优先把「普通局域网」排在前面，VPN 地址排后面 —— 组员多半和你在同一个 WiFi，
    # 第一个候选就该是那个，别让他先等 1.8 秒的探测超时。
    $all = Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object {
            $_.IPAddress -notlike "127.*" -and
            $_.IPAddress -notlike "169.254.*" -and
            $_.IPAddress -notlike "192.168.174.*" -and   # VMware VMnet8
            $_.IPAddress -notlike "192.168.161.*"        # VMware VMnet1
        }

    $vpnAliases = @("Radmin VPN", "TAP-Windows", "OpenVPN", "WireGuard", "Tailscale")
    $direct = $all | Where-Object { $a = $_.InterfaceAlias; -not ($vpnAliases | Where-Object { $a -like "*$_*" }) }
    $vpn    = $all | Where-Object { $a = $_.InterfaceAlias;   ($vpnAliases | Where-Object { $a -like "*$_*" }) }

    $ips = @(@($direct) + @($vpn)) | Select-Object -ExpandProperty IPAddress -Unique
    if (-not $ips) { throw "没找到任何局域网 IPv4 地址，检查一下网络连接。" }
    foreach ($ip in $ips) { Write-Host "   候选 $ip" }
}

Write-Host "`n== 2/4 探活（只留通的） ==" -ForegroundColor Cyan
$live = @()

if ($Server) {
    # 指定地址：探一次，不通就明确报错，别让组员装上一个连不上的包
    $url = "$($Server.TrimEnd('/'))/api/health"
    try {
        $r = Invoke-RestMethod -Uri $url -TimeoutSec 5 -ErrorAction Stop
        if ($r.status -eq "ok") {
            $live += $Server.TrimEnd('/')
            Write-Host "   OK  $url  (amap=$($r.amap))" -ForegroundColor Green
        }
    } catch {
        throw "连不上 $url。先确认服务器上的服务起来了、安全组放行了 8080。"
    }
}

foreach ($ip in $ips) {
    $url = "http://$ip`:$port/api/health"
    try {
        $r = Invoke-RestMethod -Uri $url -TimeoutSec 2 -ErrorAction Stop
        if ($r.status -eq "ok") {
            $live += "http://$ip`:$port"
            Write-Host "   OK  $url  (amap=$($r.amap))" -ForegroundColor Green
        }
    } catch {
        Write-Host "   --  $url  不通" -ForegroundColor DarkGray
    }
}

if (-not $live) {
    throw @"
没有地址是通的。先确认后端起来了：
    `$env:PLANTOGETHER_AMAP_KEY="你的Key"
    gradle -p backend bootRun
然后重新跑这个脚本。
"@
}

$baked = $live -join ","

Write-Host "`n== 3/4 编译（烧入 $baked） ==" -ForegroundColor Cyan
Push-Location $root
try {
    $env:JAVA_HOME = "D:\Android\jbr"
    & ".\.tools\gradle-9.6.0\bin\gradle.bat" -p (Join-Path $root "android") assembleDebug --console=plain `
        "-Pplantogether.defaultBaseUrl=$baked"
    if ($LASTEXITCODE -ne 0) { throw "gradle 编译失败，exit=$LASTEXITCODE" }
} finally {
    Pop-Location
}

Write-Host "`n== 4/4 复制到 dist ==" -ForegroundColor Cyan
$src = Join-Path $root "android\app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $src)) { throw "没找到编译出来的 APK：$src" }
$distDir = Join-Path $root "dist"
New-Item -ItemType Directory -Path $distDir -Force | Out-Null
$dst = Join-Path $distDir "app-debug.apk"
Copy-Item $src $dst -Force

$size = (Get-Item $dst).Length / 1MB
$hash = (Get-FileHash $dst -Algorithm MD5).Hash.ToLower()
Write-Host ("   已生成 {0}  ({1:N1} MB, md5 {2})" -f $dst, $size, $hash) -ForegroundColor Green

Write-Host @"

== 给组员 ==
把这个 APK 发给他们，装完打开就能用（地址已经烧进去了）：
    $baked
"@ -ForegroundColor Yellow

if ($Server) {
    Write-Host @"
（这个包连的是服务器，跟你电脑开不开机无关，什么都不用交代。）
"@ -ForegroundColor Green
} else {
    Write-Host @"
（注意：这个包连的是你本机，组员要满足其中一条 ——
  1. 和你在同一个 WiFi（比如同一个校园网 / 宿舍路由）
  2. 不在同一网络 -> 装 Radmin VPN 并加入同一个网络
  3. 都不行 -> 打开 App，登录页底部「服务器」里手动填你当前的地址
  你换了网络 / IP 变了，这个包就连不上，要重跑本脚本重发。
  想彻底摆脱这个问题，把后端部署到服务器：见 docs\Deployment.md）
"@ -ForegroundColor DarkYellow
}
