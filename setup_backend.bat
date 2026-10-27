@echo off
@if "%~1"=="" @cmd /k "%~f0" keep & @exit /b
chcp 65001 >nul
setlocal EnableDelayedExpansion
title Backend Environment Setup
cd /d "%~dp0"

echo ============================================
echo  Repair System - Backend Environment Setup
echo ============================================
echo.

REM ---------- Step 1: Detect Java (JDK) ----------
echo [1/4] Detecting Java ...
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
  echo [ERROR] No JDK found. Please install JDK 8 and run this script again.
  pause
  exit /b 1
)
set "JAVA_HOME=!JHOME!"
set "PATH=!JHOME!\bin;%PATH%"
echo   Java found: !JHOME!
echo.

REM ---------- Step 2: Install Maven ----------
echo [2/4] Checking Maven ...
set "MVNCMD="
set "MVBIN=%~dp0tools\apache-maven-3.9.9\bin\mvn.cmd"
where mvn >nul 2>nul
if %errorlevel%==0 (
  for /f "delims=" %%i in ('where mvn') do set "MVNCMD=%%i"
)
if not defined MVNCMD if exist "!MVBIN!" set "MVNCMD=!MVBIN!"
if not defined MVNCMD (
  echo   Maven not found, downloading apache-maven-3.9.9 ...
  echo   A stalled mirror is skipped automatically after about 30 seconds.
  if not exist "%~dp0tools" mkdir "%~dp0tools"
  del "%~dp0tools\maven.zip" >nul 2>nul
  for %%U in (
    https://maven.aliyun.com/repository/public/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip
    https://repo.huaweicloud.com/apache/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip
    https://repo1.maven.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip
    https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip
  ) do if not defined DL_OK (
    echo   Trying mirror: %%U
    curl -fL --connect-timeout 15 --retry 2 --retry-delay 3 --speed-limit 5000 --speed-time 30 --max-time 600 -o "%~dp0tools\maven.zip" %%U
    if errorlevel 1 (
      echo   This mirror failed or stalled, moving on.
      del "%~dp0tools\maven.zip" >nul 2>nul
    ) else (
      set "ZSIZE=0"
      for %%A in ("%~dp0tools\maven.zip") do set "ZSIZE=%%~zA"
      if !ZSIZE! LSS 5000000 (
        echo   File too small, mirror returned an error page, moving on.
        del "%~dp0tools\maven.zip" >nul 2>nul
      ) else (
        echo   Downloaded !ZSIZE! bytes, looks good.
        set "DL_OK=1"
      )
    )
  )
  if defined DL_OK (
    echo   Extracting ...
    tar -xf "%~dp0tools\maven.zip" -C "%~dp0tools" >nul 2>nul
    if not exist "!MVBIN!" (
      echo   tar failed, trying PowerShell Expand-Archive ...
      powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%~dp0tools\maven.zip' -DestinationPath '%~dp0tools' -Force"
    )
    if exist "!MVBIN!" (
      del "%~dp0tools\maven.zip" >nul 2>nul
      set "MVNCMD=!MVBIN!"
    ) else (
      echo [ERROR] Extract failed, maven.zip is not a valid zip archive.
    )
  ) else (
    echo [ERROR] All download mirrors failed.
  )
)
if not defined MVNCMD (
  echo [ERROR] Maven install failed. Check your network and run this script again.
  pause
  exit /b 1
)
echo   Maven ready: !MVNCMD!
echo.

REM ---------- Step 3: Detect MySQL and import schema ----------
echo [3/4] Checking MySQL ...
set "MYSQLCMD="
where mysql >nul 2>nul
if %errorlevel%==0 (
  for /f "delims=" %%i in ('where mysql') do set "MYSQLCMD=%%i"
)
if not defined MYSQLCMD if exist "C:\Program Files\MySQL" (
  for /f "delims=" %%d in ('dir /b /s "C:\Program Files\MySQL\mysql.exe" 2^>nul') do set "MYSQLCMD=%%d"
)
if not defined MYSQLCMD if exist "D:\phpstudy_pro" (
  for /f "delims=" %%d in ('dir /b /s "D:\phpstudy_pro\mysql.exe" 2^>nul') do set "MYSQLCMD=%%d"
)
if not defined MYSQLCMD (
  echo [WARN] mysql client not found. Import sql\schema.sql manually
  echo        with Navicat or phpMyAdmin, then run start_backend.bat
) else (
  echo   MySQL client: !MYSQLCMD!
  set "MYSQL_PWD="
  set /p MYSQL_PWD=Enter MySQL root password, or press Enter to skip import:
  if defined MYSQL_PWD (
    "!MYSQLCMD!" -uroot -p"!MYSQL_PWD!" -e "CREATE DATABASE IF NOT EXISTS repair_system DEFAULT CHARACTER SET utf8mb4;"
    "!MYSQLCMD!" -uroot -p"!MYSQL_PWD!" repair_system < "%~dp0sql\schema.sql"
    if errorlevel 1 (
      echo [WARN] Schema import reported an error, check password and MySQL service.
    ) else (
      echo   Database repair_system initialized successfully.
    )
  ) else (
    echo   Skipped database import.
  )
)
echo.

REM ---------- Step 4: Pre-download backend dependencies ----------
echo [4/4] Pre-downloading Maven dependencies, may take 5-15 min on first run ...
pushd "%~dp0repair-system-backend"
call "!MVNCMD!" -s "%~dp0tools\settings.xml" -DskipTests dependency:go-offline
if errorlevel 1 (
  echo [WARN] Some dependencies were not pre-downloaded. They will be
  echo        fetched automatically when you run start_backend.bat
)
popd
echo.
echo ============================================
echo  Setup finished. Run start_backend.bat now.
echo ============================================
pause
endlocal
exit /b 0
