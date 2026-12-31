# PLLM Windows Build Guide

## Prerequisites

| Tool | Version | Installation |
|------|---------|-------------|
| **JDK** | 17 (Temurin) | `sdk install java 17.temurin` |
| **Android SDK** | Platform 34 | `sdk install platform-tools` |
| **Android NDK** | 27.0.12077973 | `sdk install ndk;27.0.12077973` |
| **CMake** | 3.22.1 | `sdk install cmake;3.22.1` |
| **Git** | 2.30+ | `winget install Git.Git` |
| **Python** | 3.10+ | Optional (for Python SDK configs) |

---

## Build Steps

### Step 1: Set Up Environment

```powershell
# Install build tools
winget install -e ID.OpenJDK21
winget install -e ID.AndroidSDK
winget install -e ID.AndroidNDK
winget install -e ID.CMake

# Accept Android licenses
./gradlew.bat --sdk_root=C:\Users\dandu\AppData\Local\Android\Sdk sdkmanager --licenses
```

### Step 2: Clone & Setup

```powershell
# Clone repository
git clone https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster

# Initialize git submodules (llama.cpp)
git submodule update --init --recursive
```

### Step 3: Install Python Dependencies (for Python SDK configs)

```powershell
pip install openai  # For OpenAI SDK compatibility
pip install psutil    # For process monitoring
pip install pytest   # For test framework
```

### Step 4: Build Configuration

Edit `gradle.properties` if needed:

```powershell
# ABI configurations
android.abiFilters=arm64-v8a,armeabi-v7a,x86_64

# Build types
android.compileSdk=34
android.minSdk=24
android.targetSdk=34

# Kotlin settings
kotlin.jvm.target=17

# Performance flags
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
org.gradle.parallel=true
```

### Step 5: Build Variants

#### Debug Build (for testing)
```powershell
./gradlew.bat assembleDebug
```
- Output: `app/build/outputs/apk/debug/debug.apk`
- **For device**: `./gradlew.bat installDebug`
- **For emulator**: Run AVD with ARM64 image

#### Release Build (requires signing)
```powershell
./gradlew.bat assembleRelease
```
- **Must configure** signing in `local.properties.template`
- **Output**: `app/build/outputs/apk/release/release.apk`

#### Android App Bundle (for Play Store)
```powershell
./gradlew.bat bundleRelease
```
- **Output**: `app/build/outputs/bundle/release/app-release.aab`

#### Debug Tests
```powershell
./gradlew.bat test
```
- Runs all unit/integration tests

#### Lint Check
```powershell
./gradlew.bat lint
```
- Reports code quality and Android best practices

---

## Configuring Release Signing

Create `local.properties`:

```properties
sdk.dir=C\:/Users\dandu\AppData\Local\Android\Sdk
ndk.dir=C\:/Users\dandu\AppData\Local\Android\Sdk\ndk\27.0.12077973
# Signing config (generate via: keytool -genkey -keyalg RSA -alias pllm -keypass pllm)
signing.storeFile=C\:/path/to/pllm.keystore
signing.storePassword=your_store_password
signing.keyAlias=pllm
signing.keyPassword=your_key_password
```

### Native Library Build

The llama.cpp native library builds automatically:

```powershell
# Clean native build
./gradlew.bat :inference:native:externalNativeBuildClean

# Debug native build
./gradlew.bat :inference:native:externalNativeBuildDebug

# Release native build
./gradlew.bat :inference:native:externalNativeBuildRelease
```

**Output**: `inference/native/src/main/jniLibs/<abi>/libpllm_inference.so`

---

## CI/CD (GitHub Actions)

The project includes `.github/workflows/android-ci.yml` that automatically:

1. **Build**: Debug APK on every push to main
2. **Lint**: Code quality checks
3. **Test**: Unit and integration tests

### Custom CI Pipeline

Add secrets to GitHub repository:

```yaml
# repo settings → Secrets → Actions
ANDROID_KEYSTORE_PATH: /path/to/keystore
ANDROID_KEYSTORE_PASSWORD: ***
ANDROID_KEY_ALIAS: pllm
ANDROID_KEY_PASSWORD: ***
```

Then add to workflow:

```yaml
- name: Sign Release APK
  if: starts_with(github.ref, 'refs/tags/v')
  uses: r0adkll/sign-android-release@v1
  with:
    releaseDirectory: ./app/build/outputs/apk/release
    signingKey: ${{ secrets.ANDROID_KEYSTORE_PASSWORD }}
    signingKeyPassword: ${{ secrets.ANDROID_KEY_PASSWORD }}
    keystoreLocation: ${{ secrets.ANDROID_KEYSTORE_PATH }}
    keyAlias: ${{ secrets.ANDROID_KEY_ALIAS }}
```

---

## Emulator Setup

### ARM64 Emulator

```powershell
# Create ARM64 AVD
avdmanager create avd -n test_arm64 -k "system-images;android-34;arm64-v8a;google_playstore"

# Launch
emulator -avd test_arm64 -wipe-data -read-only
```

### x86_64 Emulator

```powershell
avdmanager create avd -n test_x86 -k "system-images;android-34;x86_64;google_playstore"

emulator -avd test_x86 -wipe-data -read-only
```

### Emulator Performance Tips

- Use **HAXM** or **Hyper-V** acceleration
- Allocate **4 GB RAM minimum** to AVD
- Enable **Graphics**: SwiftShader
- Use **CPU**: 4 cores minimum

---

## Debugging on Device

### Enable Developer Options
1. **Settings** → **About phone** → Tap **Build number** 7 times
2. **Settings** → **Developer options** → **USB debugging**

### ADB Commands

```powershell
# List devices
adb devices

# Check device info
adb shell getprop ro.product.model
adb shell getprop ro.product.device

# Install APK
adb install app/build/outputs/apk/debug/debug.apk

# View logs
adb logcat | findstr PLLM

# Check device state
adb shell dumpsys battery
adb shell dumpsys thermald
```

### Common ADB Issues

| Issue | Fix |
|-------|-----|
| `device not found` | Enable USB debugging, try different cable |
| `permission denied` | `adb server kill && adb start-server` |
| `slow device` | Disable animations, close background apps |
| `emulator not starting` | Increase AVD RAM, enable HAXM |

---

## Cross-Platform Client Integration

### OpenCode Integration

```yaml
# .opencode/settings.json or config file
{
  "endpoint": "http://PHONE_IP:8080/v1",
  "apiKey": "YOUR_API_KEY"
}
```

**CLI usage:**
```bash
opencode config set --endpoint http://192.168.1.50:8080/v1 --key abc123def456
opencode chat --model llama-3-8b-instruct
```

### Python SDK Integration

```python
from openai import OpenAI

client = OpenAI(
    base_url="http://192.168.1.50:8080/v1",
    api_key="YOUR_API_KEY"
)

# Basic usage
response = client.chat.completions.create(
    model="llama-3-8b-instruct",
    messages=[{"role": "user", "content": "Hello, PLLM!"}]
)
print(response.choices[0].message.content)

# Streaming
for chunk in client.chat.completions.create(
    model="llama-3-8b-instruct",
    messages=[{"role": "user", "content": "Hello!"}],
    stream=True
):
    print(chunk.choices[0].delta.content or "", end="", flush=True)
```

### VS Code (Cody/Continue)

Add to `settings.json`:
```json
{
  "continue.endpoint": "http://PHONE_IP:8080/v1",
  "continue.apiKey": "YOUR_API_KEY",
  "continue.model": "llama-3-8b-instruct"
}
```

### cURL Quick Reference

```bash
# Chat completion (non-streaming)
curl -X POST http://192.168.1.50:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"llama-3-8b-instruct","messages":[{"role":"user","content":"Hello!"}]}'

# Check models
curl -X GET http://192.168.1.50:8080/v1/models

# Health check
curl -X GET http://192.168.1.50:8080/health
```

---

## Release Preparation Checklist

### Code Quality
- [ ] All tests passing
- [ ] Lint clean
- [ ] ProGuard rules verified
- [ ] No `TODO` or `FIXME` comments
- [ ] All `TODO` migrated to issues

### Build Verification
- [ ] `./gradlew.bat assembleDebug` succeeds
- [ ] `./gradlew.bat assembleRelease` succeeds (with signing)
- [ ] `./gradlew.bat bundleRelease` succeeds
- [ ] `./gradlew.bat test` passes
- [ ] `./gradlew.bat lint` passes

### Content Verification
- [ ] README.md updated
- [ ] CHANGELOG.md updated
- [ ] Screenshots updated in README
- [ ] GitHub Release created
- [ ] APK/AAB uploaded to Release

### Legal/Compliance
- [ ] LICENSE file present and correct
- [ ] Third-party licenses included
- [ ] No secrets in source code
- [ ] .gitignore excludes model files

### Post-Release
- [ ] Monitor GitHub Issues
- [ ] Track crash reports
- [ ] Plan next milestone
- [ ] Update PROJECT_STATUS.md