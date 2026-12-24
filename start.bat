@echo off
setlocal enabledelayedexpansion
title Ledger App

set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"

if exist "%JAVA_HOME%\bin\java.exe" goto jdk_ok
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
:jdk_ok
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [ERROR] JDK not found. Install JDK 11+ or set JAVA_HOME.
  pause
  exit /b 1
)

set "MVN="
for %%i in (mvn.cmd) do if not "%%~$PATH:i"=="" set "MVN=%%~$PATH:i"
if "%MVN%"=="" if exist "C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.4\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.4\plugins\maven\lib\maven3\bin\mvn.cmd"
if "%MVN%"=="" (
  echo [ERROR] Maven not found. Install mvn, or run LedgerApplication inside IDEA.
  pause
  exit /b 1
)

set "NPM="
for %%i in (npm.cmd) do if not "%%~$PATH:i"=="" set "NPM=%%~$PATH:i"
if "%NPM%"=="" (
  for /d %%d in ("%LOCALAPPDATA%\Doubao\User Data\sandbox_runtime\bases\*") do (
    if exist "%%d\node\npm.cmd" set "NPM=%%d\node\npm.cmd"
  )
)
if "%NPM%"=="" (
  echo [ERROR] npm not found. Install Node.js 18+.
  pause
  exit /b 1
)

call "%ROOT%\stop.bat" quiet

echo Starting backend on 8080 ...
start "ledger-backend" /min cmd /c "set JAVA_HOME=%JAVA_HOME%&& cd /d "%ROOT%\backend" && "%MVN%" -B -q spring-boot:run"

if not exist "%ROOT%\frontend\node_modules" (
  echo Installing frontend packages, first run only ...
  pushd "%ROOT%\frontend"
  call "%NPM%" install
  popd
)

echo Starting frontend on 5175 ...
start "ledger-frontend" /min cmd /c "cd /d "%ROOT%\frontend" && call "%NPM%" run dev"

echo Waiting for H2 schema, about 15 seconds ...
ping -n 16 127.0.0.1 >nul
start "" http://localhost:5175

echo.
echo Ready: http://localhost:5175
echo Close the two console windows to stop, or run stop.bat.
ping -n 5 127.0.0.1 >nul

