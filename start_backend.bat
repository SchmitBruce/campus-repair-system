@echo off
@if "%~1"=="" @cmd /k "%~f0" keep & @exit /b
chcp 65001 >nul
setlocal EnableDelayedExpansion
title Repair System Backend
cd /d "%~dp0"

echo ============================================
echo  Starting Repair System Backend, port 8080
echo ============================================
echo.

REM ---------- Detect Java ----------
set "JHOME="
where java >nul 2>nul
if %errorlevel%==0 (
  for /f "delims=" %%i in ('where java') do if not defined JHOME set "JHOME=%%~dpi.."
)
if not defined JHOME if exist "D:\Java\jdk1.8.0_441\bin\java.exe" set "JHOME=D:\Java\jdk1.8.0_441"
if not defined JHOME if exist "C:\Program Files\Java" (
  for /d %%d in ("C:\Program Files\Java\jdk*") do set "JHOME=%%d"
)
if not defined JHOME if exist "D:\Java" (
  for /d %%d in ("D:\Java\jdk*") do set "JHOME=%%d"
)
if not defined JHOME (
  echo [ERROR] Java not found. Run setup_backend.bat first.
  pause
  exit /b 1
)
set "JAVA_HOME=!JHOME!"
set "PATH=!JHOME!\bin;%PATH%"

REM ---------- Detect Maven ----------
set "MVNCMD="
where mvn >nul 2>nul
if %errorlevel%==0 (
  for /f "delims=" %%i in ('where mvn') do set "MVNCMD=%%i"
)
if not defined MVNCMD if exist "%~dp0tools\apache-maven-3.9.9\bin\mvn.cmd" (
  set "MVNCMD=%~dp0tools\apache-maven-3.9.9\bin\mvn.cmd"
)
if not defined MVNCMD (
  echo [ERROR] Maven not found. Run setup_backend.bat first.
  pause
  exit /b 1
)

echo   JAVA_HOME = !JAVA_HOME!
echo   Maven     = !MVNCMD!
echo.
echo   Wait for the line:  Started RepairApplication in x.x seconds
echo   Then open http://localhost:5173 and login with admin / admin123
echo   Keep this window open. Press Ctrl+C to stop the backend.
echo.

pushd "%~dp0repair-system-backend"
call "!MVNCMD!" -s "%~dp0tools\settings.xml" spring-boot:run
popd

echo.
echo Backend stopped.
pause
endlocal
exit /b 0
