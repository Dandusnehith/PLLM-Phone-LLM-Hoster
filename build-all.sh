#!/bin/bash
# PLLM Build Script - Linux/macOS
# Builds all variants: debug, release (unsigned), and native library
# No Google Play Store, no paid signing required

set -e

echo "============================================================"
echo "PLLM Build Script - Linux/macOS"
echo "============================================================"
echo

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check Java
echo "[1/6] Checking Java..."
if ! command -v java &> /dev/null; then
    echo -e "${RED}ERROR: Java not found in PATH${NC}"
    echo "Please install JDK 17+ (Temurin recommended)"
    exit 1
fi
java -version
echo -e "${GREEN}Java OK${NC}"

# Check Android SDK
echo
echo "[2/6] Checking Android SDK..."
if [ -z "$ANDROID_HOME" ]; then
    echo -e "${RED}ERROR: ANDROID_HOME not set${NC}"
    echo "Set ANDROID_HOME to your Android SDK path"
    exit 1
fi
echo -e "${GREEN}Android SDK: $ANDROID_HOME${NC}"

# Check NDK
echo
echo "[3/6] Checking Android NDK..."
if [ ! -d "$ANDROID_HOME/ndk/27.0.12077973" ]; then
    echo -e "${YELLOW}WARNING: NDK 27.0.12077973 not found at $ANDROID_HOME/ndk/27.0.12077973${NC}"
    echo "Install via: sdkmanager \"ndk;27.0.12077973\""
else
    echo -e "${GREEN}NDK OK${NC}"
fi

# Check gradlew
echo
echo "[3/6] Checking Gradle wrapper..."
if [ ! -f "./gradlew" ]; then
    echo -e "${RED}ERROR: gradlew not found in project root${NC}"
    exit 1
fi
chmod +x ./gradlew
echo -e "${GREEN}Gradle wrapper OK${NC}"

# Build native library
echo
echo "[4/6] Building native library (llama.cpp JNI)..."
echo "This may take 5-15 minutes..."
./gradlew :inference:native:externalNativeBuildDebug --no-daemon --stacktrace || {
    echo -e "${YELLOW}WARNING: Native build failed. APK will lack inference engine.${NC}"
    echo "You can still build the app, but inference won't work."
    read -p "Continue anyway? (y/N) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
}
echo -e "${GREEN}Native build OK${NC}"

# Build all APK variants
echo
echo "[5/6] Building APK variants..."
echo

echo "Building debug APK..."
./gradlew assembleDebug --no-daemon --stacktrace || {
    echo -e "${RED}ERROR: Debug build failed${NC}"
    exit 1
}
echo -e "${GREEN}Debug APK: app/build/outputs/apk/debug/debug.apk${NC}"

echo
echo "Building unsigned release APK (no Play Store, no signing)..."
./gradlew assembleUnsignedRelease --no-daemon --stacktrace || {
    echo -e "${RED}ERROR: Unsigned release build failed${NC}"
    exit 1
}
echo -e "${GREEN}Unsigned Release APK: app/build/outputs/apk/unsignedRelease/unsignedRelease.apk${NC}"

echo
echo "Building ABI split APKs (smaller per-architecture)..."
./gradlew assembleRelease --no-daemon --stacktrace || {
    echo -e "${RED}ERROR: Release build failed${NC}"
    exit 1
}
echo -e "${GREEN}ABI-split APKs: app/build/outputs/apk/release/${NC}"

# Generate checksums
echo
echo "Generating SHA-256 checksums..."
for f in app/build/outputs/apk/debug/debug.apk app/build/outputs/apk/unsignedRelease/unsignedRelease.apk; do
    if [ -f "$f" ]; then
        sha256sum "$f" > "$f.sha256"
        echo "Generated checksum: $f.sha256"
    fi
done

echo
echo "============================================================"
echo -e "${GREEN}BUILD COMPLETE${NC}"
echo "============================================================"
echo
echo "Output locations:"
echo "  Debug:           app/build/outputs/apk/debug/debug.apk"
echo "  Unsigned Release: app/build/outputs/apk/unsignedRelease/unsignedRelease.apk"
echo "  Release (ABI splits): app/build/outputs/apk/release/"
echo
echo "To install on device (USB debugging enabled):"
echo "  adb install -t app/build/outputs/apk/debug/debug.apk"
echo "  adb install -t app/build/outputs/apk/unsignedRelease/unsignedRelease.apk"
echo
echo "For unsigned release APK, use 'adb install -t' flag (test-only)"
echo

# List outputs
ls -la app/build/outputs/apk/debug/debug.apk 2>/dev/null
ls -la app/build/outputs/apk/unsignedRelease/unsignedRelease.apk 2>/dev/null
ls -la app/build/outputs/apk/release/ 2>/dev/null