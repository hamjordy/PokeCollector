$ErrorActionPreference = "Stop"

# Local-only smoke-test runner. It does not enable inference or expose the API
# to your home network. HTTPS/LAN access is a separate, explicit setup step.
$serviceRoot = Split-Path -Parent $PSScriptRoot
Set-Location $serviceRoot

$python = Get-Command python -ErrorAction SilentlyContinue
if (-not $python) {
    throw "Python is not installed or not on PATH. Install Python 3.10+ and reopen PowerShell."
}

$versionText = & python --version 2>&1
if ($LASTEXITCODE -ne 0 -or $versionText -notmatch "Python 3\.(1[0-9]|[2-9][0-9])") {
    throw "Python 3.10 or newer is required. Found: $versionText"
}

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$env:SCANNER_API_TOKEN = [Convert]::ToBase64String($bytes)
$env:SCANNER_HOST = "127.0.0.1"
$env:SCANNER_PORT = "8081"
$env:SCANNER_INFERENCE_ENABLED = "false"

Write-Host ""
Write-Host "PokéCollector scanner service (local smoke test)" -ForegroundColor Cyan
Write-Host "Address: http://127.0.0.1:8081/health"
Write-Host "Inference: disabled (no model is loaded)"
Write-Host "Network exposure: loopback only; other devices cannot connect."
Write-Host "Press Ctrl+C to stop."
Write-Host ""

& python -m src.server
