@echo off
set VERSION=8.9
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set DIST_DIR=%GRADLE_USER_HOME%\wrapper\dists\gradle-%VERSION%-bin\openbot
gradle-%VERSION%in\gradle.bat
if not exist "%DIST_DIR%" (
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$d=Join-Path $env:GRADLE_USER_HOME 'wrapper/dists/gradle-%VERSION%-bin/openbot'; New-Item -ItemType Directory -Force $d | Out-Null; $z=Join-Path $d 'gradle-%VERSION%-bin.zip'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile $z; Expand-Archive -Force $z $d" || exit /b 1
)
call "%DIST_DIR%" %*
