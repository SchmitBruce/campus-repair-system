@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title Frontend Install & Run

echo ============================================
echo   Repair System Frontend - Install & Run
echo ============================================
echo.

REM ---------- check node/npm ----------
where node >nul 2>&1 || (
    echo [ERROR] node.js not found
    echo Please install Node.js first: https://nodejs.org/
    pause
    exit /b 1
)

where npm >nul 2>&1 || (
    echo [WARN] npm not in PATH, trying HBuilderX npm...
    if exist "D:\edgedownload\HBuilderX\plugins\npm\npm.cmd" (
        set "NPM=D:\edgedownload\HBuilderX\plugins\npm\npm.cmd"
    ) else (
        echo [ERROR] npm not found
        pause
        exit /b 1
    )
) || set "NPM=npm"

echo Found node: %NODE_PATH%
echo Found npm: %NPM%
echo.

REM ---------- install ----------
echo [1/2] Installing dependencies...
"%NPM%" install --registry=https://registry.npmmirror.com

if errorlevel 1 (
    echo.
    echo INSTALL FAILED.
    echo Try manual installation with npm install --registry=https://registry.npmmirror.com
    pause
    exit /b 1
)

echo.
echo [2/2] Starting development server...
echo.
echo Opening http://localhost:5173 in browser...
start http://localhost:5173

"%NPM%" run dev

pause
