@echo off
chcp 65001 >nul 2>&1
cd /d "E:\毕业设计"

echo ==========================================
echo   University Repair System - Deploy to Gitee
echo ==========================================
echo.

REM Step 1: Clean temp files
echo [1/5] Cleaning temp files...
del /q push_to_gitee.bat install_frontend.js read_all.py read_excel.py deploy_to_gitee.ps1 2>nul
echo Done.
echo.

REM Step 2: Initialize Git
echo [2/5] Initializing Git repository...
if not exist ".git\" (
    git init --quiet
    git branch -m main
    echo Initialized new repository.
) else (
    echo Repository already exists.
)

git config user.email "paullilee@example.com"
git config user.name "Paullilee"
echo User configured.
echo.

REM Step 3: Add remote
echo [3/5] Configuring remote repository...
git remote remove origin 2>nul
git remote add origin https://gitee.com/Paullilee/repair-system.git
echo Remote: https://gitee.com/Paullilee/repair-system.git
echo.

REM Step 4: Commit
echo [4/5] Staging and committing files...
git add .

git status --short > git_status.txt
set /p COUNT=<git_status.txt
for /f "tokens=1 delims=," %%a in (git_status.txt) do set /a COUNT=COUNT+1

if %COUNT% gtr 0 (
    git commit -m "feat: University repair system - full project

Spring Boot 2.7 + MyBatis-Plus backend (RESTful API + JWT auth)
Vue 3 + Vite + Element Plus frontend (SPA + ECharts visualization)
MySQL 8.0 database design (8 tables + initial data)
AI smart dispatch: NLU classification + multi-weight worker matching
RBAC permission management (student / worker / admin / superadmin)" --quiet
    
    echo Committed %COUNT% files.
    echo Last commit: %COMPUTERNAME%
) else (
    echo No changes to commit.
)

del git_status.txt 2>nul
echo.

REM Step 5: Push to Gitee
echo [5/5] Pushing to Gitee...
echo Connecting to gitee.com...

git push -u origin main 2>&1

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ==========================================
    echo   SUCCESS! Repository deployed.
    echo   URL: https://gitee.com/Paullilee/repair-system
    echo ==========================================
    echo.
    start https://gitee.com/Paullilee/repair-system
) else (
    echo.
    echo ==========================================
    echo   PUSH FAILED
    echo ==========================================
    echo.
    echo Possible reasons:
    echo   1. Authentication required - use Gitee Token as password
    echo   2. Network issue - check connection
    echo   3. Repository not exists - create empty repo on Gitee first
    echo.
    echo Fix: Run this command with your token:
    echo   git remote set-url origin https://USERNAME:TOKEN@gitee.com/Paullilee/repair-system.git
    echo.
    pause
)

pause
