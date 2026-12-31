@echo off
REM PLLM Build Script - Windows
REM Builds all variants: debug, release (unsigned), and native library
REM No Google Play Store, no paid signing required

setlocal enabledelayedexpansion

echo ============================================================
echo PLLM Build Script - Windows
echo ============================================================
echo.

REM Check Java
echo [1/6] Checking Java...
java -version 2>&1 | findstr /R "version" >nul
if errorlevel 1 (
    echo ERROR: Java not found in PATH
    echo Please install JDK 17+ (Temurin recommended)
    exit /b 1
)
echo Java OK

REM Check Android SDK
echo.
echo [2/6] Checking Android SDK...
if not defined ANDROID_HOME (
    echo ERROR: ANDROID_HOME not set
    echo Set ANDROID_HOME to your Android SDK path
    exit /b 1
)
echo Android SDK: %ANDROID_HOME%

REM Check NDK
echo.
echo [3/6] Checking Android NDK...
if not exist "%ANDROID_HOME%\ndk\27.0.12077973" (
    echo WARNING: NDK 27.0.12077973 not found at %ANDROID_HOME%\ndk\27.0.12077973
    echo Install via: sdkmanager "ndk;27.0.12077973"
) else (
    echo NDK OK
)

REM Check gradlew
echo.
echo [4/6] Checking Gradle wrapper...
if not exist "gradlew.bat" (
    echo ERROR: gradlew.bat not found in project root
    exit /b 1
)
echo Gradle wrapper OK

REM Build native library
echo.
echo [5/6] Building native library (llama.cpp JNI)...
echo This may take 5-15 minutes...
./gradlew.bat :inference:native:externalNativeBuildDebug --no-daemon --stacktrace
if errorlevel 1 (
    echo WARNING: Native build failed. APK will lack inference engine.
    echo You can still build the app, but inference won't work.
    pause
) else (
    echo Native build OK
)

REM Build all APK variants
echo.
echo [6/6] Building APK variants...
echo.

echo Building debug APK...
./gradlew.bat assembleDebug --no-daemon --stacktrace
if errorlevel 1 (
    echo ERROR: Debug build failed
    exit /b 1
)
echo Debug APK: app/build/outputs/apk/debug/debug.apk

echo.
echo Building unsigned release APK (no Play Store, no signing)...
./gradlew.bat assembleUnsignedRelease --no-daemon --stacktrace
if errorlevel 1 (
    echo ERROR: Unsigned release build failed
    exit /b 1
)
echo Unsigned Release APK: app/build/outputs/apk/unsignedRelease/unsignedRelease.apk

echo.
echo Building ABI split APKs (smaller per-architecture)...
./gradlew.bat assembleRelease --no-daemon --stacktrace
if errorlevel 1 (
    echo ERROR: Release build failed
    exit /b 1
)
echo ABI-split APKs: app/build/outputs/apk/release/

echo.
echo ============================================================
echo BUILD COMPLETE
echo ============================================================
echo.
echo Output locations:
echo   Debug:          app/build/outputs/apk/debug/debug.apk
echo   Unsigned Release: app/build/outputs/apk/unsignedRelease/unsignedRelease.apk
echo   Release (ABI splits): app/build/outputs/apk/release/
echo.
echo To install on device (USB debugging enabled):
echo   adb install -t app/build/outputs/apk/debug/debug.apk
echo   adb install -t app/build/outputs/apk/unsignedRelease/unsignedRelease.apk
echo.
echo For unsigned release APK, use 'adb install -t' flag (test-only)
echo.

REM Generate checksums
echo Generating SHA-256 checksums...
for %%f in (app\build\outputs\apk\debug\debug.apk app\build\outputs\apk\unsignedRelease\unsignedRelease.apk) do (
    if exist "%%f" (
        certutil -hashfile "%%f" SHA256 > "%%f.sha256"
        echo Generated checksum: %%f.sha256
    )
)

echo.
echo Done!
pause