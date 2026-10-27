@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0repair-system-frontend"
title Repair System - Dev Server (http://localhost:5173)

echo ============================================================
echo   Starting Vite Dev Server
echo   URL: http://localhost:5173
echo ============================================================
echo.

REM ---------- locate node.exe ----------
set "NODE_EXE="
if exist "C:\Users\LEE\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe" (
    set "NODE_EXE=C:\Users\LEE\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe"
)
if not defined NODE_EXE (
    for /f "delims=" %%i in ('where node 2^>nul') do (
        if not defined NODE_EXE set "NODE_EXE=%%i"
    )
)
if not defined NODE_EXE (
    echo [ERROR] node.exe not found.
    pause
    exit /b 1
)

REM ---------- check node_modules ----------
if not exist node_modules (
    echo [ERROR] node_modules not found. Run install_deps.bat first.
    pause
    exit /b 1
)

REM ---------- locate vite ----------
set "VITE_BIN=node_modules\vite\bin\vite.js"
if not exist "%VITE_BIN%" (
    echo [ERROR] vite not installed. Run install_deps.bat first.
    pause
    exit /b 1
)

echo [OK] Node: %NODE_EXE%
echo [OK] Vite: %VITE_BIN%
echo.
echo Server starting... keep this window open.
echo.

"%NODE_EXE%" "%VITE_BIN%" --port 5173 --host

pause
