$ErrorActionPreference = "Stop"
$RootDir = Split-Path -Parent $PSScriptRoot
Set-Location $RootDir

if (-not (Test-Path ".env")) {
  Write-Host "No .env found - copying .env.example to .env"
  Copy-Item ".env.example" ".env"
}

docker compose up --build -d @args
if ($LASTEXITCODE -ne 0) {
  Write-Error "docker compose up failed with exit code $LASTEXITCODE"
  exit $LASTEXITCODE
}

$GatewayPort = "8080"
$FrontendPort = "3000"
Get-Content ".env" | ForEach-Object {
  if ($_ -match "^GATEWAY_PORT=(.+)$") { $GatewayPort = $Matches[1].Trim() }
  if ($_ -match "^FRONTEND_PORT=(.+)$") { $FrontendPort = $Matches[1].Trim() }
}

for ($i = 0; $i -lt 60; $i++) {
  try {
    $resp = Invoke-RestMethod -Uri "http://127.0.0.1:$GatewayPort/actuator/health" -TimeoutSec 2
    if ($resp.status -eq "UP") {
      Write-Host "AutoInspect is UP: frontend=http://localhost:$FrontendPort gateway=http://localhost:$GatewayPort"
      exit 0
    }
  } catch {}
  Start-Sleep -Seconds 2
}

Write-Error "Gateway did not become healthy within 120s"
exit 1

