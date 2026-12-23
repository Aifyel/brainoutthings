# One-click launcher that starts the game with the ESP agent pre-loaded via
# -javaagent and a full JDK javaw. No runtime rebuild, no server repo changes.
#
# Must be placed in the game directory (next to Play.bat).
#
# Usage:
#   Play.esp.ps1                 Launch with the saved address (server-address.txt)
#   Play.esp.ps1 -ServerHost 1.2.3.4   Launch with a server address (no file needed)
#   Play.esp.ps1 -EspDir "C:\Games\brainout-esp"
#                               Use an ESP project (jar + config) placed elsewhere,
#                               e.g. in Desktop\brainoutthings\main
#
# The game MUST be launched via this script (not via the friend's Play.bat) -
# that is the only way to get the ESP in the game JVM.
param(
    [string]$ServerHost = "",
    [string]$EspDir = ""
)

$ErrorActionPreference = 'Stop'
$gameDir = $PWD.Path

if (-not $EspDir) { $EspDir = $env:BRAINOUT_ESP_DIR }

# --- 1) Find the ESP jar ---
$jarPath = $null
$candidates = @()
if ($EspDir) { $candidates += (Join-Path $EspDir 'brainout-esp.jar') }
$candidates += (Join-Path $gameDir 'brainout-esp.jar')
$parentGames = Split-Path $gameDir -Parent
if ($parentGames) { $candidates += (Join-Path $parentGames 'brainout-esp\brainout-esp.jar') }

foreach ($c in $candidates) {
    if ($c -and (Test-Path -LiteralPath $c)) { $jarPath = $c; $EspDir = Split-Path $c -Parent; break }
}
if (-not $jarPath) {
    Write-Host 'brainout-esp.jar not found.' -ForegroundColor Red
    Write-Host 'Copy Play.esp.bat / Play.esp.ps1 next to Play.bat and either:' -ForegroundColor Yellow
    Write-Host '  - copy brainout-esp.jar next to them, or' -ForegroundColor Yellow
    Write-Host '  - set the BRAINOUT_ESP_DIR environment variable, or' -ForegroundColor Yellow
    Write-Host '  - pass -EspDir "<path to brainout-esp>"' -ForegroundColor Yellow
    exit 1
}
$configPath = Join-Path $EspDir 'config.properties'

# --- 2) Update components (same as Play.bat) ---
$updater = Join-Path $gameDir 'Update-Boot.ps1'
if (Test-Path -LiteralPath $updater) {
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File $updater -Role player
    if ($LASTEXITCODE -ne 0) {
        Write-Host 'Startup update failed. See the message above.' -ForegroundColor Red
        exit 1
    }
}

# --- 3) Find a full JDK javaw (the jlinked runtime has no java.instrument) ---
$javawOnPath = (Get-Command javaw.exe -ErrorAction SilentlyContinue).Source
$candidates = @()
if ($env:JAVA_HOME) { $candidates += (Join-Path $env:JAVA_HOME 'bin\javaw.exe') }
$candidates += 'C:\Program Files\Eclipse Adoptium\jdk-27\bin\javaw.exe'
$candidates += 'C:\Program Files\Eclipse Adoptium\jdk-26\bin\javaw.exe'
$candidates += 'C:\Program Files\Eclipse Adoptium\jdk-25\bin\javaw.exe'
$candidates += 'C:\Program Files\Java\jdk-27\bin\javaw.exe'
$candidates += 'C:\Program Files\Java\jdk-21\bin\javaw.exe'
$candidates += 'C:\Program Files\Microsoft\jdk-27\bin\javaw.exe'
$candidates += 'C:\Program Files\Amazon Corretto\jdk-27\bin\javaw.exe'
$candidates += $javawOnPath

$javaw = $null
foreach ($c in $candidates) {
    if ($c -and (Test-Path -LiteralPath $c)) { $javaw = $c; break }
}
if (-not $javaw) {
    Write-Host 'Full JDK javaw.exe not found (JDK 9+).' -ForegroundColor Red
    Write-Host "The friend's runtime has no java.instrument, so the game MUST be launched" -ForegroundColor Yellow
    Write-Host 'with a full JDK. Set JAVA_HOME or add javaw.exe to PATH.' -ForegroundColor Yellow
    exit 1
}

# --- 4) Server address ---
if (-not $ServerHost) {
    $saved = Join-Path $gameDir 'server-address.txt'
    if (Test-Path -LiteralPath $saved) {
        $raw = Get-Content -Path $saved -TotalCount 1
        if ($raw) { $ServerHost = $raw.Trim() }
    }
}
if (-not $ServerHost) {
    Write-Host 'No server address.' -ForegroundColor Red
    Write-Host 'Run Play.bat once to save one, or pass -ServerHost <address> as argument.' -ForegroundColor Yellow
    exit 1
}

# --- 5) Account ---
$accountPath = Join-Path $gameDir 'account.txt'
if (-not (Test-Path -LiteralPath $accountPath)) {
    Write-Host 'account.txt not found in the game directory.' -ForegroundColor Red
    exit 1
}
$account = Get-Content -Path $accountPath
if ($account.Count -lt 2 -or -not $account[0].Trim() -or -not $account[1].Trim()) {
    Write-Host 'account.txt has wrong format (expected 2 lines: login, secret).' -ForegroundColor Red
    exit 1
}
$login = $account[0] -replace "`uFEFF", ''
$secret = $account[1]

# --- 6) Client xmx ---
$xmx = 2048
$lp = Join-Path $gameDir 'launcher.properties'
if (Test-Path -LiteralPath $lp) {
    foreach ($line in Get-Content -Path $lp) {
        $line = $line.Trim()
        if ($line -match '^\s*client\.xmx\.mb\s*=\s*(\d+)') { $xmx = [int]$Matches[1]; break }
    }
}

# --- 7) Game bundle + token ---
$clientDir = Join-Path $gameDir 'client'
if (-not (Test-Path -LiteralPath (Join-Path $clientDir 'brainout-desktop.jar'))) {
    Write-Host 'client\brainout-desktop.jar not found.' -ForegroundColor Red
    exit 1
}
$token = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes(
    "$ServerHost;36555;36556;36557"))

# --- 8) Launch the game ---
$args = @(
    '-Xmx' + $xmx + 'm',
    '-javaagent:"' + $jarPath + '=' + $configPath + '"',
    '-jar', 'brainout-desktop.jar',
    '--offline', '--unsafe', '--connect', ('brainout://' + $token)
)

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $javaw
$psi.Arguments = ($args -join ' ')
$psi.WorkingDirectory = $clientDir
$psi.UseShellExecute = $false
$psi.EnvironmentVariables['BRAINOUT_LOGIN'] = $login
$psi.EnvironmentVariables['BRAINOUT_SECRET'] = $secret

$proc = New-Object System.Diagnostics.Process
$proc.StartInfo = $psi
$proc.Start()

Write-Host 'Starting BrainOut with ESP loaded (full JDK + -javaagent).' -ForegroundColor Green
