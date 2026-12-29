@echo off
setlocal
title OpenDPI Desktop v1.0.0
cd /d "%~dp0"

if not exist "bin\ciadpi.exe" (
    echo [OpenDPI] bin\ciadpi.exe bulunamadi. Derleme deneniyor...
    powershell -ExecutionPolicy Bypass -File "build_windows.ps1"
    if errorlevel 1 (
        echo [HATA] ciadpi.exe derlenemedi. GitHub Releases sayfasindan hazir Windows paketini indirebilir veya MinGW-w64 kurabilirsiniz.
        pause
        exit /b 1
    )
)

where py >nul 2>nul
if %errorlevel%==0 (
    py -3 opendpi_desktop.py
) else (
    python opendpi_desktop.py
)
if errorlevel 1 pause
