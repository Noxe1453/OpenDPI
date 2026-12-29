@echo off
setlocal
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

where pyw >nul 2>nul
if %errorlevel%==0 (
    start "" pyw -3 -O opendpi_desktop.py %*
    exit /b 0
)
where pythonw >nul 2>nul
if %errorlevel%==0 (
    start "" pythonw -O opendpi_desktop.py %*
    exit /b 0
)
python -O opendpi_desktop.py %*
