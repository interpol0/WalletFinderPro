@echo off
setlocal
cd /d "%~dp0"

where gradle >nul 2>nul
if errorlevel 1 (
  echo ERROR: Gradle is not installed or not on PATH.
  echo Open this folder in Android Studio and use Build ^> Build APK(s),
  echo or install Gradle and Android SDK, then run this file again.
  pause
  exit /b 1
)

echo Building debug APK...
gradle --no-daemon assembleDebug
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Check the error messages above.
  pause
  exit /b 1
)

echo.
echo APK created at:
echo %~dp0app\build\outputs\apk\debug\app-debug.apk
explorer "%~dp0app\build\outputs\apk\debug"
pause
