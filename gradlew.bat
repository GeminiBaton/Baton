@rem Gradle bootstrap script for Windows
@echo off
setlocal

set APP_HOME=%~dp0
set GRADLE_VERSION=8.10.2
set GRADLE_DIR=gradle-%GRADLE_VERSION%
set GRADLE_DIST=%GRADLE_DIR%-bin
set GRADLE_BIN=%APP_HOME%.gradle\dist\%GRADLE_DIR%\bin\gradle.bat

if not exist "%GRADLE_BIN%" (
    if not exist "%APP_HOME%.gradle" mkdir "%APP_HOME%.gradle"
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/%GRADLE_DIST%.zip' -OutFile '%APP_HOME%.gradle\%GRADLE_DIST%.zip'; Expand-Archive -Force '%APP_HOME%.gradle\%GRADLE_DIST%.zip' '%APP_HOME%.gradle\dist'"
)

call "%GRADLE_BIN%" %*
