@rem Minimal Gradle wrapper for Windows.
@echo off
set GRADLE_VERSION=8.7
set GRADLE_BIN=%USERPROFILE%\.gradle\wrapper\dists\gradle-%GRADLE_VERSION%\bin\gradle.bat
if not exist "%GRADLE_BIN%" (
  echo Downloading Gradle %GRADLE_VERSION%...
  powershell -Command "Invoke-WebRequest -Uri https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip -OutFile $env:TEMP\gradle.zip; Expand-Archive -Path $env:TEMP\gradle.zip -DestinationPath %USERPROFILE%\.gradle\wrapper\dists -Force"
)
"%GRADLE_BIN%" %*
