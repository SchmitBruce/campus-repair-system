@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title Gitee Push Tool

echo ============================================
echo   Repair System - Push to Gitee
echo ============================================
echo.

REM ---------- clean old helper files ----------
del /q "%~dp0push_to_gitee.bat" 2>nul
del /q "%~dp0deploy_to_gitee.ps1" 2>nul
del /q "%~dp0install_frontend.js" 2>nul
del /q "%~dp0read_all.py" 2>nul
del /q "%~dp0read_excel.py" 2>nul

REM ---------- locate git.exe ----------
set "GIT="
where git >nul 2>&1 && set "GIT=git"
if not defined GIT if exist "C:\Program Files\Git\cmd\git.exe" set "GIT=C:\Program Files\Git\cmd\git.exe"
if not defined GIT if exist "C:\Program Files (x86)\Git\cmd\git.exe" set "GIT=C:\Program Files (x86)\Git\cmd\git.exe"
if not defined GIT if exist "D:\Git\cmd\git.exe" set "GIT=D:\Git\cmd\git.exe"
if not defined GIT if exist "D:\Program Files\Git\cmd\git.exe" set "GIT=D:\Program Files\Git\cmd\git.exe"
if not defined GIT for /f "delims=" %%i in ('dir /s /b "C:\Users\LEE\.cache\codex-runtimes\codex-primary-runtime\dependencies\git.exe" 2^>nul') do if not defined GIT set "GIT=%%i"
if not defined GIT for /f "delims=" %%i in ('dir /s /b "D:\HBuilderX\HBuilderX\plugins\git.exe" 2^>nul') do if not defined GIT set "GIT=%%i"
if not defined GIT for /f "delims=" %%i in ('dir /s /b "D:\edgedownload\HBuilderX\plugins\git.exe" 2^>nul') do if not defined GIT set "GIT=%%i"

if not defined GIT (
    echo [ERROR] git.exe not found on this computer.
    echo Please install Git for Windows first:
    echo   https://git-scm.com/download/win
    echo Then run this script again.
    pause
    exit /b 1
)
echo Found git: %GIT%
echo.

REM ---------- optional: embed your Gitee token here ----------
REM If push keeps asking for password, create a token at
REM   https://gitee.com/profile/personal_access_tokens
REM and put it between the quotes below:
set "GITEE_TOKEN="

set "REMOTE=https://gitee.com/Paullilee/repair-system.git"
if defined GITEE_TOKEN set "REMOTE=https://Paullilee:%GITEE_TOKEN%@gitee.com/Paullilee/repair-system.git"

REM ---------- step 1: init repo ----------
if not exist ".git" (
    echo [1/4] Initializing git repository...
    "%GIT%" init
) else (
    echo [1/4] Git repository already exists.
)
"%GIT%" branch -M main
"%GIT%" config user.name "Paullilee"
"%GIT%" config user.email "paullilee@example.com"

REM ---------- step 2: remote ----------
echo [2/4] Setting remote origin...
"%GIT%" remote remove origin >nul 2>&1
"%GIT%" remote add origin "%REMOTE%"

REM ---------- step 3: commit ----------
echo [3/4] Adding and committing files...
"%GIT%" add repair-system-backend repair-system-frontend sql README.md .gitignore
"%GIT%" commit -m "init: university campus repair system (Spring Boot + Vue3 + MySQL)"

REM ---------- step 4: push ----------
echo [4/4] Pushing to Gitee...
"%GIT%" push -u origin main
if errorlevel 1 (
    echo First push rejected - syncing remote changes...
    "%GIT%" pull origin main --rebase --allow-unrelated-histories
    "%GIT%" push -u origin main
)
if errorlevel 1 (
    echo.
    echo PUSH FAILED.
    echo If a login window or password prompt appears, use your
    echo Gitee personal access token as the password:
    echo   https://gitee.com/profile/personal_access_tokens
    echo Or paste the token into GITEE_TOKEN at the top of this file.
    pause
    exit /b 1
)

echo.
echo ============================================
echo   SUCCESS!
echo   https://gitee.com/Paullilee/repair-system
echo ============================================
pause
