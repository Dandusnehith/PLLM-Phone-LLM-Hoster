# PLLM Build Instructions (Free, No Google Play Store)

## Quick Start (Windows)

```batch
# 1. Prerequisites
# - JDK 17+ (Temurin recommended): https://adoptium.net/
# - Android SDK: https://developer.android.com/studio
# - Android NDK 27.0.12077973
# - Git

# 2. Set environment variables (add to System Environment Variables)
# ANDROID_HOME=C:\Users\YOUR_USERNAME\AppData\Local\Android\Sdk

# 3. Clone and build
git clone https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster
git submodule update --init --recursive

# 4. Build everything
build-all.bat

# Or step by step:
.\gradlew.bat :inference:native:externalNativeBuildDebug  # Native library (5-15 min)
.\gradlew.bat assembleDebug                              # Debug APK
.\gradlew.bat assembleUnsignedRelease                    # Unsigned Release APK
```

---

## Quick Start (Linux/macOS)

```bash
# 1. Prerequisites
# - JDK 17+ (Temurin): https://adoptium.net/
# - Android SDK: https://developer.android.com/studio
# - Android NDK 27.0.12077973
# - Git

# 2. Environment
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools

# 3. Clone and build
git clone https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster
git submodule update --init --recursive

# 4. Build everything
chmod +x build-all.sh
./build-all.sh

# Or step by step:
./gradlew :inference:native:externalNativeBuildDebug  # Native library (5-15 min)
./gradlew assembleDebug                               # Debug APK
./gradlew assembleUnsignedRelease                     # Unsigned Release APK
```

---

## Build Outputs

| Variant | Location | Install Command |
|---------|----------|-----------------|
| **Debug** | `app/build/outputs/apk/debug/debug.apk` | `adb install -t debug.apk` |
| **Unsigned Release** | `app/build/outputs/apk/unsignedRelease/unsignedRelease.apk` | `adb install -t unsignedRelease.apk` |
| **Release (ABI splits)** | `app/build/outputs/apk/release/` | `adb install -t app-release-arm64-v8a.apk` |

> **Important**: Use `adb install -t` flag for unsigned/debug APKs (test-only flag)

---

## Native Library (llama.cpp)

The native library is required for AI inference. If it fails:

```bash
# Retry native build
./gradlew :inference:native:externalNativeBuildClean
./gradlew :inference:native:externalNativeBuildDebug

# Check NDK
ls $ANDROID_HOME/ndk/27.0.12077973/
```

**If native build fails**: App builds but inference engine won't work (UI works, server starts, but model loading fails).

---

## Installing on Device

### Enable USB Debugging
1. Settings → About phone → Tap "Build number" 7 times
2. Settings → Developer options → USB debugging

### Install APK
```bash
# Debug (with logging)
adb install -t app/build/outputs/apk/debug/debug.apk

# Unsigned Release (production)
adb install -t app/build/outputs/apk/unsignedRelease/unsignedRelease.apk

# Or drag & drop APK to device and tap to install
```

### First Run
1. Open PLLM app
2. Grant storage permission (for models)
3. Grant notification permission (server alerts)
4. Wait for device detection
4. Go to Models → Discover → Download a model
5. Go to Server → Start Server
6. Note the API URL and API Key

---

## CI/CD (GitHub Actions)

The project includes `.github/workflows/android-ci.yml` that:
- Builds on every push/PR
- Runs lint, tests, native build
- Uploads artifacts
- Creates releases on tags

### To enable releases:
1. Go to GitHub repo → Settings → Actions → General
2. Enable "Allow GitHub Actions to create and approve pull requests"
3. Push a tag: `git tag v1.0.0 && git push origin v1.0.0`
4. GitHub Actions builds and creates Release with APK

---

## Troubleshooting

### "ANDROID_HOME not set"
```bash
# Windows (PowerShell)
[Environment]::SetEnvironmentVariable("ANDROID_HOME", "C:\Users\YOU\AppData\Local\Android\Sdk", "User")

# Linux/macOS
echo 'export ANDROID_HOME=$HOME/Android/Sdk' >> ~/.bashrc
source ~/.bashrc
```

### NDK not found
```bash
sdkmanager "ndk;27.0.12077973"
# Or in Android Studio: SDK Manager → SDK Tools → NDK 27.0.12077973
```

### Gradle wrapper missing
```bash
gradle wrapper --gradle-version 8.7
```

### Native build fails
- Ensure NDK 27.0.12077973 is installed
- Try: `./gradlew :inference:native:externalNativeBuildClean`
- Check `third_party/llama.cpp` exists (run `git submodule update --init --recursive`)

### Out of memory
```bash
export GRADLE_OPTS="-Xmx4g"
# Or in gradle.properties: org.gradle.jvmargs=-Xmx4g
```

### Device not found
```bash
adb kill-server
adb start-server
adb devices
```

---

## Distribution (Free)

### Direct APK Share
- Share unsignedRelease.apk via:
  - GitHub Releases (free)
  - Direct file share
  - Your own website

### Users install via:
1. Enable "Install unknown apps" for browser/file manager
2. Download APK
3. Tap to install (or `adb install -t`)

### Update mechanism
- Check GitHub Releases for new versions
- In-app update checker (planned)

---

## CI/CD Secrets (Optional)

For automated releases, add to GitHub repo secrets:
- `ANDROID_KEYSTORE_BASE64` - base64 encoded keystore (optional)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Without secrets: builds unsigned APKs (perfectly fine for direct install)

---

## Architecture Support

| ABI | APK | Notes |
|-----|-----|-------|
| arm64-v8a | ✅ | Most modern phones |
| armeabi-v7a | ✅ | Older 32-bit ARM |
| x86_64 | ✅ | Emulators, some tablets |

Universal APK includes all three (~50MB each).

---

## Verification

### SHA-256 Checksums
Generated automatically in `build-outputs/`:
```bash
sha256sum app/build/outputs/apk/unsignedRelease/unsignedRelease.apk
```

### Verify APK
```bash
# Check signature
apksigner verify --verbose app/build/outputs/apk/unsignedRelease/unsignedRelease.apk

# List contents
unzip -l app/build/outputs/apk/unsignedRelease/unsignedRelease.apk
```

---

## Support

- GitHub Issues: https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/issues
- Discussions: https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/discussions
- Documentation: https://Dandusnehith.github.io/PLLM-Phone-LLM-Hoster