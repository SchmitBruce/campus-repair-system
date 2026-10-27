@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0repair-system-frontend"
title Frontend Dependencies Installer

echo ============================================================
echo   Frontend Dependencies Installer
echo ============================================================
echo.
echo Working directory: %CD%
echo.

REM ---------- Step 1: locate node.exe ----------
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
    for /f "delims=" %%i in ('dir /s /b "C:\Users\LEE\.cache\codex-runtimes\*node.exe" 2^>nul') do (
        if not defined NODE_EXE set "NODE_EXE=%%i"
    )
)
if not defined NODE_EXE (
    echo [ERROR] node.exe not found. Please install Node.js first.
    echo   https://nodejs.org/
    pause
    exit /b 1
)

REM ---------- KEY FIX: put node dir into PATH ----------
REM Child processes (esbuild postinstall etc.) call plain "node",
REM so node's folder MUST be on PATH, not just used by full path.
for %%i in ("%NODE_EXE%") do set "NODE_DIR=%%~dpi"
set "PATH=%NODE_DIR%;%PATH%"
echo [OK] Node found: %NODE_EXE%
echo [OK] Added to PATH: %NODE_DIR%

node -v >nul 2>&1
if errorlevel 1 (
    echo [ERROR] node still not callable from PATH.
    pause
    exit /b 1
)
for /f "delims=" %%v in ('node -v') do echo [OK] node version: %%v
echo.

REM ---------- Step 2: locate npm-cli.js ----------
set "NPM_CLI="
if exist "D:\edgedownload\HBuilderX\plugins\npm\node_modules\npm\bin\npm-cli.js" (
    set "NPM_CLI=D:\edgedownload\HBuilderX\plugins\npm\node_modules\npm\bin\npm-cli.js"
)
if not defined NPM_CLI (
    if exist "D:\HBuilderX\HBuilderX\plugins\npm\node_modules\npm\bin\npm-cli.js" (
        set "NPM_CLI=D:\HBuilderX\HBuilderX\plugins\npm\node_modules\npm\bin\npm-cli.js"
    )
)
if not defined NPM_CLI (
    for /f "delims=" %%i in ('dir /s /b "D:\*npm-cli.js" 2^>nul') do (
        if not defined NPM_CLI set "NPM_CLI=%%i"
    )
)
if not defined NPM_CLI (
    echo [ERROR] npm-cli.js not found.
    pause
    exit /b 1
)
echo [OK] npm found: %NPM_CLI%
echo.

REM ---------- Step 3: clean stale state ----------
if exist package-lock.json (
    echo [INFO] Removing stale package-lock.json ...
    del /q package-lock.json
)
if exist node_modules (
    echo [INFO] Removing broken node_modules from previous attempt ...
    rmdir /s /q node_modules
)
echo.

REM ---------- Step 4: install ----------
echo ============================================================
echo   Installing dependencies (this may take 2-5 minutes)...
echo   Mirror: https://registry.npmmirror.com
echo ============================================================
echo.

set "npm_config_registry=https://registry.npmmirror.com"
node "%NPM_CLI%" install --registry=https://registry.npmmirror.com --no-audit --no-fund --loglevel=warn

if errorlevel 1 (
    echo.
    echo [WARN] First attempt failed, retrying ...
    node "%NPM_CLI%" install --registry=https://registry.npmmirror.com --no-audit --no-fund
    if errorlevel 1 (
        echo.
        echo [ERROR] Installation failed. See messages above.
        pause
        exit /b 1
    )
)

echo.
echo ============================================================
echo   INSTALL SUCCESS
echo ============================================================
echo.
echo Next: double-click start_dev.bat
echo.
pause
