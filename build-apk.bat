@echo off
setlocal enabledelayedexpansion

REM One-click Windows APK builder for GAME BOOSTER (NO Android Studio required)
REM Requirements: JDK 17/21 and Android SDK command-line tools (ANDROID_HOME set)

set MODE=%1
if "%MODE%"=="" set MODE=debug

where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: Java (JDK 17 or 21^) not found on PATH.
    echo Install OpenJDK 17 and re-run this script.
    exit /b 1
)

if "%ANDROID_HOME%"=="" if "%ANDROID_SDK_ROOT%"=="" (
    echo ERROR: ANDROID_HOME is not set.
    echo Install Android Command-Line Tools (no Android Studio needed^) and set ANDROID_HOME.
    echo See BUILD_INSTRUCTIONS.md for exact setup steps.
    exit /b 1
)

if /I "%MODE%"=="release" (
    echo Building optimized release APK...
    call gradlew.bat assembleRelease --no-daemon
    if errorlevel 1 exit /b 1
    echo Built: app\build\outputs\apk\release\app-release-unsigned.apk
) else (
    echo Building directly installable debug-signed APK...
    call gradlew.bat assembleDebug --no-daemon
    if errorlevel 1 exit /b 1
    copy /Y "app\build\outputs\apk\debug\app-debug.apk" "GAME_BOOSTER.apk" >nul
    echo.
    echo SUCCESS! Ready-to-install APK created at: %~dp0GAME_BOOSTER.apk
)

endlocal
