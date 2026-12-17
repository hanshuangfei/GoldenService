$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

if ([string]::IsNullOrWhiteSpace($env:DB_USERNAME)) {
    $env:DB_USERNAME = Read-Host 'Database username (e.g. root)'
}
if ([string]::IsNullOrWhiteSpace($env:DB_USERNAME)) {
    throw 'Database username is required.'
}
if (-not (Test-Path Env:DB_PASSWORD)) {
    $securePassword = Read-Host 'Database password' -AsSecureString
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
    Remove-Variable securePassword
}

New-Item -ItemType Directory -Path 'logs' -Force | Out-Null
Write-Host 'Starting server. Output is saved to logs/startup.log. Keep this window open.'
$ErrorActionPreference = 'Continue'
& .\mvnw.cmd spring-boot:run 2>&1 | Tee-Object -FilePath 'logs/startup.log'
$runExitCode = $LASTEXITCODE
if ($runExitCode -ne 0) {
    Write-Host "Startup failed (exit $runExitCode). See logs/startup.log."
}
exit $runExitCode
