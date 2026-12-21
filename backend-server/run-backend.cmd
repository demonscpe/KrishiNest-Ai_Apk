@echo off
REM KrishiNest AI - Android-only backend copy (independent of web Backend/ on port 8000)
REM Uses "python -m uvicorn" because Device Guard blocks Scripts\uvicorn.exe
cd /d "%~dp0"

set "ADB_EXE=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if exist "%ADB_EXE%" (
    "%ADB_EXE%" reverse tcp:8001 tcp:8001 >nul 2>&1
    "%ADB_EXE%" reverse tcp:8000 tcp:8001 >nul 2>&1
)

echo ====================================================================
echo KrishiNest APK Backend (Port 8001)
echo  - Emulator URL      : http://10.0.2.2:8001
echo  - USB Phone URL     : http://127.0.0.1:8001  (when plugged in)
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /i "IPv4"') do (
    for /f "tokens=* delims= " %%b in ("%%a") do echo  - Wi-Fi Phone URL   : http://%%b:8001
)
echo ====================================================================
python -m uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload
