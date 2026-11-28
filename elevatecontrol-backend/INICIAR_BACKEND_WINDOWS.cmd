@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0iniciar-backend.ps1"
if errorlevel 1 (
  echo.
  echo O backend nao iniciou. Verifique a mensagem acima.
  pause
)
endlocal
