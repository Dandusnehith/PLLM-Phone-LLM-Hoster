@echo off
echo ========================================
echo PLLM Signed Release Builder
echo ========================================
echo.

if not exist keystore.properties (
    echo Creating keystore.properties...
    echo Please enter your keystore password when prompted.
    set /p KEYSTORE_PASS="Keystore password: "
    echo.
    (
        echo storePassword=%KEYSTORE_PASS%
        echo keyPassword=%KEYSTORE_PASS%
        echo keyAlias=pllm
        echo storeFile=pllm-release.jks
    ) > keystore.properties
    echo keystore.properties created!
    echo.
)

echo Building signed release APK...
echo.
call gradlew.bat assembleRelease --no-daemon --stacktrace

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo BUILD SUCCESSFUL!
    echo ========================================
    echo.
    echo Signed APK location:
    echo app\build\outputs\apk\release\app-release.apk
    echo.
    echo To install on device:
    echo adb install app\build\outputs\apk\release\app-release.apk
    echo.
    echo To upload to GitHub release:
    echo gh release upload v1.0.0-alpha app\build\outputs\apk\release\app-release.apk --repo Dandusnehith/PLLM-Phone-LLM-Hoster
    echo.
) else (
    echo.
    echo ========================================
    echo BUILD FAILED
    echo ========================================
    echo.
    echo Check the error messages above.
    echo.
)

pause