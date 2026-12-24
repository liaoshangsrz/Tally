@echo off
setlocal
if /i not "%~1"=="quiet" title Ledger App - stop

for %%P in (8080 5175) do call :kill %%P
if /i not "%~1"=="quiet" (
  echo Ports 8080 and 5175 released.
  ping -n 3 127.0.0.1 >nul
)
goto :eof

:kill
for /f "tokens=5" %%a in ('netstat -ano ^| findstr /r /c:":%~1 .*LISTENING"') do taskkill /f /pid %%a >nul 2>nul
exit /b 0

