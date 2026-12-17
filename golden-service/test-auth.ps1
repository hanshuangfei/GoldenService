# 本地人工验收：会创建一个真实测试账号和玩家；不删除数据库记录。
# 服务启动且sql/create-auth.sql执行完成后，在另一个PowerShell运行本脚本。
param([string]$Username = ("test_" + [DateTime]::Now.ToString('yyyyMMddHHmmss')))
$ErrorActionPreference = 'Stop'
$baseUrl = 'http://localhost:8080'
$securePassword = Read-Host 'Choose a test account password (8+ characters, max 72 UTF-8 bytes)' -AsSecureString
$plainPassword = [System.Net.NetworkCredential]::new('', $securePassword).Password

function Send-JsonPost([string]$Path, $Payload) {
    $jsonBytes = [Text.Encoding]::UTF8.GetBytes(($Payload | ConvertTo-Json -Compress))
    Invoke-RestMethod -Uri ($baseUrl + $Path) -Method Post -ContentType 'application/json; charset=utf-8' -Body $jsonBytes
}

try {
    $registered = Send-JsonPost '/api/auth/register' @{ username=$Username; password=$plainPassword; nickname='TestPlayer' }
    Write-Host "Registered username=$Username playerId=$($registered.playerId)"
    $login = Send-JsonPost '/api/auth/login' @{ username=$Username; password=$plainPassword }
    $headers = @{ Authorization = 'Bearer ' + $login.accessToken }
    # 不输出登录响应，避免把原始Token显示在终端或录屏中。
    $me = Invoke-RestMethod -Uri ($baseUrl + '/api/players/me') -Headers $headers
    if ($me.id -ne $registered.playerId) { throw 'Player identity mismatch' }
    $me | Select-Object id,nickname,createdAt
    Invoke-RestMethod -Uri ($baseUrl + '/api/auth/logout') -Method Post -Headers $headers | Out-Null
    $revoked = $false
    try {
        Invoke-RestMethod -Uri ($baseUrl + '/api/players/me') -Headers $headers | Out-Null
    } catch {
        if ($null -ne $_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) {
            $revoked = $true
        } else { throw }
    }
    if (-not $revoked) { throw 'Logged-out token was still accepted' }
    Write-Host 'PASS: registration -> login -> me -> logout -> old token rejected'
} finally {
    # 尽早释放变量引用；不要把明文密码、Token保存到文件或日志。
    $plainPassword = $null
    $securePassword = $null
    $login = $null
    $headers = $null
}
