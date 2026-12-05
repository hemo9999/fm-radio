# Launches the dev client, waits for the FM Radio client entrypoint, then
# closes the whole process tree. Used as a smoke test; not part of the mod.
# Use -SkipAssets when the asset cache is already partially populated and the
# download server is unreachable; missing sounds do not affect the entrypoint.
param([switch]$SkipAssets)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$log = Join-Path $root 'run\logs\latest.log'
$out = Join-Path $root 'tools\client-smoke.out'
$err = Join-Path $root 'tools\client-smoke.err'

if (Test-Path $log) { Remove-Item $log -Force }
if (Test-Path $out) { Remove-Item $out -Force }
if (Test-Path $err) { Remove-Item $err -Force }

$gradleArgs = '--no-daemon --console=plain runClient'
if ($SkipAssets) { $gradleArgs += ' -x downloadAssets' }

$process = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList '/c', "gradlew.bat $gradleArgs" `
    -WorkingDirectory $root -PassThru -WindowStyle Hidden `
    -RedirectStandardOutput $out -RedirectStandardError $err

$deadline = (Get-Date).AddMinutes(20)
$ready = $false
$crashed = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 4
    if (Test-Path $log) {
        $content = Get-Content $log -Raw -ErrorAction SilentlyContinue
        if ($content -match 'Client ready with') { $ready = $true; break }
        if ($content -match 'Minecraft Crash Report|A fatal error has been detected') {
            $crashed = $true
            break
        }
    }
    if ($process.HasExited) { break }
}

Start-Sleep -Seconds 6
try { & taskkill /PID $process.Id /T /F | Out-Null } catch { }

Write-Output "CLIENT_READY=$ready CLIENT_CRASHED=$crashed"
if (Test-Path $log) {
    Select-String -Path $log -Pattern 'FM Radio|Client ready|ERROR|Exception|Crash' |
        Select-Object -Last 30 | ForEach-Object { $_.Line }
}
if (Test-Path $err) {
    Write-Output '--- stderr ---'
    Get-Content $err -Tail 20
}
