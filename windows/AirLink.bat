@echo off
setlocal
set "DIR=%~dp0"
set "JAR=%DIR%airlink-desktop.jar"

where java >nul 2>nul
if errorlevel 1 (
  echo AirLink needs Java 17 or newer. Install it from https://adoptium.net/ then retry.
  pause
  exit /b 1
)

if not exist "%JAR%" (
  if exist "%DIR%..\linux-desktop\dist\airlink-desktop.jar" (
    copy "%DIR%..\linux-desktop\dist\airlink-desktop.jar" "%JAR%" >nul
  ) else (
    echo Cannot find airlink-desktop.jar. Put it next to this file.
    pause
    exit /b 1
  )
)

if "%~1"=="--cli" (
  shift
  java -cp "%JAR%" AirLinkDesktopKt %*
) else (
  java -jar "%JAR%" %*
)
