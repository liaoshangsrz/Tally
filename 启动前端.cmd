@echo off
chcp 65001 >nul
title 记账 App 前端 5175
cd /d "%~dp0frontend"

set "NODE_DIR=C:\Users\bam\AppData\Local\Doubao\User Data\sandbox_runtime\bases\ca52cca8393ceb2a8741a52854fa7fa0\node"

if not exist "%NODE_DIR%\node.exe" (
  echo 没找到内置 Node，改用系统 node
  node node_modules\vite\bin\vite.js --port 5175 --host 127.0.0.1
) else (
  "%NODE_DIR%\node.exe" node_modules\vite\bin\vite.js --port 5175 --host 127.0.0.1
)

pause
