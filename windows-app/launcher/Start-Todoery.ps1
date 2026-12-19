$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$AppSource = Join-Path $ScriptDir "app"
$RuntimeRoot = Join-Path $env:LOCALAPPDATA "Todoery\runtime"
$ExePath = Join-Path $RuntimeRoot "Todoery.exe"
$ResourcesDir = Join-Path $RuntimeRoot "resources"
$AppTarget = Join-Path $ResourcesDir "app"

if (-not (Test-Path $AppSource)) {
    Write-Error "Missing app folder next to Start-Todoery.ps1."
    exit 1
}

if (-not (Test-Path $ExePath)) {
    Write-Host "Setting up native Todoery desktop runtime (first run only)..." -ForegroundColor Cyan
    New-Item -ItemType Directory -Path $RuntimeRoot -Force | Out-Null

    $ZipUrl = "https://github.com/electron/electron/releases/download/v33.4.11/electron-v33.4.11-win32-x64.zip"
    $ZipTemp = Join-Path $env:TEMP "todoery-electron-win32-x64.zip"

    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    try {
        Import-Module BitsTransfer -ErrorAction SilentlyContinue
        Start-BitsTransfer -Source $ZipUrl -Destination $ZipTemp -DisplayName "Todoery Desktop"
    } catch {
        Invoke-WebRequest -Uri $ZipUrl -OutFile $ZipTemp -UseBasicParsing
    }

    Write-Host "Unpacking native runtime..." -ForegroundColor Cyan
    Expand-Archive -Path $ZipTemp -DestinationPath $RuntimeRoot -Force
    Remove-Item -Path $ZipTemp -Force -ErrorAction SilentlyContinue

    $ElectronExe = Join-Path $RuntimeRoot "electron.exe"
    if (Test-Path $ElectronExe) {
        Move-Item -Path $ElectronExe -Destination $ExePath -Force
    }
    $DefaultAsar = Join-Path $ResourcesDir "default_app.asar"
    if (Test-Path $DefaultAsar) {
        Remove-Item -Path $DefaultAsar -Force -ErrorAction SilentlyContinue
    }
}

# Ensure any existing Todoery instance closes cleanly before updating & relaunching
Get-Process -Name "Todoery" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 350

# Deploy latest Todoery UI & local Node/LAN bridge into resources\app
New-Item -ItemType Directory -Path $ResourcesDir -Force | Out-Null
if (Test-Path $AppTarget) {
    Remove-Item -Path $AppTarget -Recurse -Force
}
Copy-Item -Path $AppSource -Destination $AppTarget -Recurse -Force

# Create Desktop shortcut silently if possible
try {
    $DesktopPath = [Environment]::GetFolderPath("Desktop")
    if ($DesktopPath) {
        $ShortcutPath = Join-Path $DesktopPath "Todoery.lnk"
        $Shell = New-Object -ComObject WScript.Shell
        $Shortcut = $Shell.CreateShortcut($ShortcutPath)
        $Shortcut.TargetPath = $ExePath
        $Shortcut.WorkingDirectory = $RuntimeRoot
        $Shortcut.Description = "Todoery"
        $Shortcut.Save()
    }
} catch {}

Start-Process -FilePath $ExePath -WorkingDirectory $RuntimeRoot
