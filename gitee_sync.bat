@echo off
cd /d "%~dp0"
set "GIT=C:\Users\LEE\.cache\codex-runtimes\codex-primary-runtime\dependencies\native\git\cmd\git.exe"

echo Syncing local cleanup to Gitee...
"%GIT%" add -A
"%GIT%" commit -a -m "chore: remove obsolete helper scripts"
"%GIT%" push
if errorlevel 1 (
    echo SYNC FAILED - see messages above.
) else (
    echo SYNC OK - https://gitee.com/Paullilee/repair-system
)
pause
