# OpenDPI Desktop Windows Builder (ciadpi.exe + optional standalone exe)
# Requires MinGW-w64 (gcc) or LLVM (clang) in PATH (e.g., via MSYS2, winget install BrechtSanders.WinLibs.POSIX.UCRT)
param(
    [switch]$PackageExe
)

$ErrorActionPreference = "Stop"
$DesktopDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RootDir = Split-Path -Parent $DesktopDir
$ByeDpiDir = Join-Path $RootDir "app\src\main\cpp\byedpi"
$BinDir = Join-Path $DesktopDir "bin"
New-Item -ItemType Directory -Force -Path $BinDir | Out-Null

$Sources = @(
    "main.c",
    "proxy.c",
    "extend.c",
    "desync.c",
    "packets.c",
    "conev.c",
    "mpool.c",
    "win_service.c"
) | ForEach-Object { Join-Path $ByeDpiDir $_ }

$OutExe = Join-Path $BinDir "ciadpi.exe"

$Compiler = $null
if (Get-Command gcc -ErrorAction SilentlyContinue) {
    $Compiler = "gcc"
} elseif (Get-Command clang -ErrorAction SilentlyContinue) {
    $Compiler = "clang"
} else {
    Write-Error "MinGW gcc or clang not found in PATH. Install WinLibs MinGW-w64 (winget install BrechtSanders.WinLibs.POSIX.UCRT) or MSYS2."
}

Write-Host "[OpenDPI] Compiling native Windows ciadpi.exe with $Compiler..."
& $Compiler -O2 -s -std=gnu11 @Sources -o $OutExe -lws2_32 -lmswsock -static-libgcc
if ($LASTEXITCODE -ne 0) {
    throw "Compilation failed with exit code $LASTEXITCODE"
}

Write-Host "[OpenDPI] Built $OutExe successfully."

if ($PackageExe) {
    Write-Host "[OpenDPI] Packaging standalone OpenDPI-Desktop.exe with PyInstaller..."
    python -m PyInstaller --noconfirm --onefile --windowed `
        --name "OpenDPI-Desktop" `
        --icon "$DesktopDir\assets\opendpi_icon.ico" `
        --add-data "$DesktopDir\ui;ui" `
        --add-data "$DesktopDir\assets;assets" `
        --add-data "$BinDir\ciadpi.exe;bin" `
        --hidden-import doh_server `
        --hidden-import os_integration `
        --hidden-import tray_icon `
        --hidden-import ui_window `
        "$DesktopDir\opendpi_desktop.py"
}
