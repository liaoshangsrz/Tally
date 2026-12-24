@echo off
chcp 65001 >nul
title 记账 App 后端 8080
cd /d "%~dp0backend"

set "JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
set "MAVEN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.4\plugins\maven\lib\maven3\bin\mvn.cmd"

if not exist "%JAVA_HOME%\bin\java.exe" (
  echo 没找到 JDK 21，请先检查路径
  pause
  exit /b
)

if not exist "%MAVEN%" (
  echo 没找到 Maven，请先检查路径
  pause
  exit /b
)

call "%MAVEN%" spring-boot:run
pause
