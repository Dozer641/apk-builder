@echo off
setlocal
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File "%~dp0build-apk.ps1" -Release
if errorlevel 1 (
  echo.
  echo Release build failed.
  pause
  exit /b 1
)
echo.
echo Release build finished.
pause
