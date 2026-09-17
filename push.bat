@echo off
chcp 65001 >nul 2>&1
cd /d "E:\毕业设计"

echo ========================================
echo   Pushing to Gitee...
echo ========================================

REM cleanup temp files
del push_to_gitee.bat 2>nul
del deploy_to_gitee.ps1 2>nul
del install_frontend.js 2>nul
del read_all.py 2>nul
del read_excel.py 2>nul

REM init git
git init -q 2>nul
git branch -m main 2>nul
git config user.email "paullilee@example.com"
git config user.name "Paullilee"

REM add remote
git remote remove origin 2>nul
git remote add origin https://gitee.com/Paullilee/repair-system.git

REM add and commit
git add .
git commit -m "feat: campus repair system - full project"

REM push
git push -u origin main

if %errorlevel% equ 0 (
    echo.
    echo PUSH SUCCESS!
    echo Repo: https://gitee.com/Paullilee/repair-system
) else (
    echo.
    echo PUSH FAILED - check credentials
    echo User: paullilee
    echo Repo: https://gitee.com/Paullilee/repair-system.git
)

pause
