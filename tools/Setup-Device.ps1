<#
.SYNOPSIS
    Sets up an Android TV device once for the EsteemWorks apps' accessibility services, whatever its maker.

.DESCRIPTION
    Some makers keep apps from starting their own services: TCL's app boot guard, Xiaomi's autostart, others not
    known yet. An app cannot lift that by itself; adb can. This script, run once per device from the computer:

    1. gives Laterna WRITE_SECURE_SETTINGS, so it brings its YouTube button service back up by itself
       (LaternaYouTubeKey.heal) on any device where it was not started;
    2. tries every known autostart switch for Laterna and Andito, skipping the ones the device does not have;
    3. exempts both from battery and background limits (standard Android, every maker);
    4. with -YouTubeKey, switches Laterna's YouTube button service on;
    5. checks that each switched-on service really runs, restarts the binding where it does not, and says plainly
       which ones still do not run, with the device's own log line when there is one.

    Nothing outside the two apps is changed. -Undo takes every change back.

.EXAMPLE
    .\Setup-Device.ps1 -Device 192.168.178.94:5555 -YouTubeKey

.EXAMPLE
    .\Setup-Device.ps1 -Device 192.168.178.94:5555 -Undo
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [string] $Device,
    [switch] $YouTubeKey,
    [switch] $Undo
)

$ErrorActionPreference = 'Stop'

$Laterna = 'io.github.esteemworks.laterna'
$Andito = 'io.github.esteemworks.andito'
$Services = @{
    $Laterna = "$Laterna/com.liskovsoft.smartyoutubetv2.common.utils.LaternaKeyService"
    $Andito  = "$Andito/io.github.esteemworks.andito.HomeKeyService"
}
# The process each service runs in, to see whether the system has it bound.
$Processes = @{
    $Laterna = "${Laterna}:keys"
    $Andito  = $Andito
}
# Autostart switches of makers, as app ops. Unknown names are refused by the device and skipped.
$AutostartOps = @('APP_AUTO_START', 'AUTO_START', 'RUN_IN_BACKGROUND', 'RUN_ANY_IN_BACKGROUND')

function Invoke-Adb {
    # Arguments that start with a dash go inside one quoted string, or PowerShell reads them as its own parameters.
    param([Parameter(ValueFromRemainingArguments)] [string[]] $Arguments)
    $output = & adb -s $Device @Arguments 2>&1
    [pscustomobject]@{ Ok = ($LASTEXITCODE -eq 0); Text = ($output | Out-String).Trim() }
}

function Test-Installed([string] $Package) {
    (Invoke-Adb shell pm path $Package).Text -match '^package:'
}

function Get-EnabledServices {
    $list = (Invoke-Adb shell settings get secure enabled_accessibility_services).Text
    if ($list -eq 'null' -or [string]::IsNullOrWhiteSpace($list)) { return @() }
    @($list -split ':' | Where-Object { $_ })
}

function Set-EnabledServices([string[]] $Names) {
    $value = ($Names | Select-Object -Unique) -join ':'
    if ($value) {
        Invoke-Adb shell settings put secure enabled_accessibility_services $value | Out-Null
        Invoke-Adb shell settings put secure accessibility_enabled 1 | Out-Null
    } else {
        Invoke-Adb shell settings delete secure enabled_accessibility_services | Out-Null
    }
}

function Test-Running([string] $Package) {
    $process = $Processes[$Package]
    (Invoke-Adb shell 'ps -A -o NAME').Text -split "`r?`n" | ForEach-Object { $_.Trim() } | Where-Object { $_ -eq $process } |
        Select-Object -First 1 | ForEach-Object { $true }
}

function Restart-Binding([string] $Package) {
    $mine = $Services[$Package]
    $others = Get-EnabledServices | Where-Object { $_ -ne $mine }
    Set-EnabledServices $others
    Start-Sleep -Milliseconds 800
    Set-EnabledServices (@($others) + $mine)
    Start-Sleep -Seconds 3
}

$connect = & adb connect $Device 2>&1 | Out-String
if ((Invoke-Adb get-state).Text -ne 'device') {
    throw "No device at $Device ($($connect.Trim())). Switch on network debugging and allow this computer on the TV."
}
$model = (Invoke-Adb shell getprop ro.product.model).Text
$maker = (Invoke-Adb shell getprop ro.product.manufacturer).Text
Write-Host "Device: $maker $model ($Device)"

$apps = @($Laterna, $Andito) | Where-Object { Test-Installed $_ }
if (-not $apps) { throw 'Neither Laterna nor Andito is installed.' }

foreach ($app in $apps) {
    Write-Host ''
    Write-Host "== $app"
    foreach ($op in $AutostartOps) {
        $mode = if ($Undo) { 'default' } else { 'allow' }
        $result = Invoke-Adb shell cmd appops set $app $op $mode
        if ($result.Ok -and $result.Text -notmatch 'Unknown|Error|not') { Write-Host "  app op $op -> $mode" }
    }
    $sign = if ($Undo) { '-' } else { '+' }
    $result = Invoke-Adb shell "cmd deviceidle whitelist $sign$app"
    if ($result.Ok) { Write-Host "  battery limits: $(if ($Undo) { 'back to normal' } else { 'exempt' })" }

    if ($app -eq $Laterna) {
        $verb = if ($Undo) { 'revoke' } else { 'grant' }
        $result = Invoke-Adb shell pm $verb $Laterna android.permission.WRITE_SECURE_SETTINGS
        if ($result.Ok) { Write-Host "  WRITE_SECURE_SETTINGS: $verb" } else { Write-Warning "  WRITE_SECURE_SETTINGS: $($result.Text)" }
        if ($YouTubeKey -and -not $Undo -and (Get-EnabledServices) -notcontains $Services[$Laterna]) {
            Set-EnabledServices (@(Get-EnabledServices) + $Services[$Laterna])
            Write-Host '  YouTube button service switched on (switch the feature on in Laterna > Remote too)'
            Start-Sleep -Seconds 3
        }
    }
}

if ($Undo) {
    Write-Host ''
    Write-Host 'Taken back. Accessibility services were left as they are; switch them off in the TV''s settings if wanted.'
    return
}

Write-Host ''
Write-Host '== Check'
$failed = 0
foreach ($app in $apps) {
    if ((Get-EnabledServices) -notcontains $Services[$app]) {
        Write-Host "  ${app}: service not switched on, nothing to check"
        continue
    }
    if (-not (Test-Running $app)) {
        Restart-Binding $app
    }
    if (Test-Running $app) {
        Write-Host "  ${app}: service runs" -ForegroundColor Green
    } else {
        $failed++
        Write-Host "  ${app}: service is switched on but does NOT run" -ForegroundColor Red
        $why = (Invoke-Adb shell "logcat -d -t 2000 | grep -i 'forbid\|autostart\|auto_start' | grep $app | tail -2").Text
        if ($why) { Write-Host "    The device says: $why" }
        Write-Host '    This maker has a guard the script does not know yet. Look for "autostart" or "app launch" in the TV''s settings.'
    }
}
if ($failed) { exit 1 }
