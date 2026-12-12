$ErrorActionPreference = "Stop"

# One-command Windows setup for the local-only scanner API smoke test.
# No model, model download, photo upload, firewall rule, or public listener.
$serviceRoot = Split-Path -Parent $PSScriptRoot
$testsDir = Join-Path $serviceRoot "tests"
$testPackageMarker = Join-Path $testsDir "__init__.py"
Set-Location -LiteralPath $serviceRoot

Write-Host "PokéCollector Windows scanner setup - script revision 3" -ForegroundColor Cyan
if (-not (Test-Path -LiteralPath $testPackageMarker)) {
    throw "Deze ZIP is verouderd: scanner-service\tests\__init__.py ontbreekt. Download de nieuwste ZIP via https://github.com/hamjordy/PokeCollector/archive/refs/heads/main.zip en pak die uit in een NIEUWE map."
}

function Find-Python {
    $candidates = @(
        @{ Command = "py"; Prefix = @("-3.12"); VersionArgs = @("-3.12", "--version") },
        @{ Command = "py"; Prefix = @("-3.11"); VersionArgs = @("-3.11", "--version") },
        @{ Command = "py"; Prefix = @("-3.10"); VersionArgs = @("-3.10", "--version") },
        @{ Command = "python"; Prefix = @(); VersionArgs = @("--version") }
    )
    foreach ($candidate in $candidates) {
        if (-not (Get-Command $candidate.Command -ErrorAction SilentlyContinue)) { continue }
        try {
            $output = & $candidate.Command @($candidate.VersionArgs) 2>&1
            $exitCode = $LASTEXITCODE
        } catch {
            # PowerShell 5.1 can turn py.exe's "no suitable runtime" stderr
            # into a terminating NativeCommandError when ErrorActionPreference=Stop.
            continue
        }
        if ($exitCode -eq 0 -and "$output" -match "Python 3\.(1[0-9]|[2-9][0-9])") {
            return @{ Command = $candidate.Command; Prefix = $candidate.Prefix }
        }
    }
    throw "Python 3.10+ niet gevonden. Installeer Python 3.12 (64-bit) en vink 'Add Python to PATH' aan."
}

$python = Find-Python
$venvPython = Join-Path $serviceRoot ".venv\Scripts\python.exe"
if (-not (Test-Path $venvPython)) {
    Write-Host "Virtuele Python-omgeving aanmaken..." -ForegroundColor Cyan
    & $python.Command @($python.Prefix) -m venv (Join-Path $serviceRoot ".venv")
    if ($LASTEXITCODE -ne 0) { throw "Aanmaken van de Python-omgeving is mislukt." }
}

Write-Host "Scanner-tests uitvoeren..." -ForegroundColor Cyan
& $venvPython -m unittest discover -s $testsDir -t $serviceRoot -v
if ($LASTEXITCODE -ne 0) { throw "De scanner-tests zijn niet geslaagd. De server wordt niet gestart." }

$listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 8081)
try {
    $listener.Start()
    $listener.Stop()
} catch {
    throw "Poort 8081 is al in gebruik. Sluit de andere toepassing of kies later een vrije poort."
}

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$env:SCANNER_API_TOKEN = [Convert]::ToBase64String($bytes)
$env:SCANNER_HOST = "127.0.0.1"
$env:SCANNER_PORT = "8081"
$env:SCANNER_INFERENCE_ENABLED = "false"

Write-Host ""
Write-Host "PokéCollector scanner lokale testserver" -ForegroundColor Green
Write-Host "Health-check: http://127.0.0.1:8081/health"
Write-Host "AI-herkenning: UIT (er wordt geen model geladen)"
Write-Host "Netwerktoegang: alleen deze pc"
Write-Host "Stoppen: Ctrl+C"
Write-Host ""

& $venvPython -m src.server
