# PLLM Installation Guide

## Prerequisites

### Android Device
- **Android 7.0+** (API 24)
- **ARM64 (arm64-v8a)** processor (required)
- **4 GB RAM minimum** (8 GB+ recommended for 7B+ models)
- **2 GB free storage** minimum (10 GB+ recommended)
- **Vulkan 1.1+** for GPU acceleration (optional)

### Development Machine (for building)
- **Windows 10/11**, macOS, or Linux
- **JDK 17** (Temurin recommended)
- **Android SDK** (Platform 34, Build Tools 34.0.0)
- **Android NDK** 27.0.12077973
- **CMake** 3.22.1
- **Git** 2.30+
- **Gradle** 8.7+ (via wrapper)

---

## Installation Methods

### Method 1: Pre-built APK (Recommended for Users)

1. **Download** latest release from [GitHub Releases](https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/releases)
2. **Enable** "Install unknown apps" for your browser/file manager
3. **Tap** the APK to install
4. **Grant** requested permissions on first launch

### Method 2: Build from Source

```bash
# Clone repository
git clone https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster

# Initialize submodules (for llama.cpp)
git submodule update --init --recursive

# Build debug APK
./gradlew.bat assembleDebug

# Install to connected device
./gradlew.bat installDebug
```

### Method 3: Android Studio

1. **Open** project in Android Studio Koala+
2. **Sync** Gradle (wait for download)
3. **Run** → 'app' on device/emulator

---

## Post-Installation Setup

### First Launch

1. **Open** PLLM app
2. **Grant** storage permission for model downloads
3. **Grant** notification permission for server alerts
4. **Wait** for device detection (automatic)

### Model Download

1. **Navigate** to Models → Discover
2. **Search** for a model (e.g., "Llama-3-8B-Instruct-Q4_K_M")
3. **Tap** Download → Wait for completion
4. **Verify** model appears in Installed tab

### Start Server

1. **Go to** Server tab
2. **Tap** "Start Server"
3. **Note** the Local URL (e.g., `http://192.168.1.100:8080/v1`)
4. **Copy** the API Key

### Connect Client

**OpenCode (Windows/Linux/macOS):**
```bash
opencode config set --endpoint http://PHONE_IP:8080/v1 --key YOUR_API_KEY
```

**Python:**
```python
from openai import OpenAI
client = OpenAI(
    base_url="http://PHONE_IP:8080/v1",
    api_key="YOUR_API_KEY"
)
```

**cURL:**
```bash
curl -X POST http://PHONE_IP:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model": "llama-3-8b-instruct", "messages": [{"role": "user", "content": "Hello!"}]}'
```

---

## Samsung Z Flip / Fold Setup

### Main Display
- Full PLLM experience automatically

### Cover Screen (Z Flip)
1. **Settings** → **Cover Screen**
2. **Add** PLLM widget
3. **Configure** status display

### Flex Mode
- **Fold** device to ~90°
- **UI adapts** to split layout automatically
- **Server controls** on bottom half

---

## Troubleshooting

### App Won't Install
- **Enable** "Install unknown apps" for your installer
- **Check** Android version ≥ 7.0
- **Verify** ARM64 device (`Settings → About → Processor`)

### Model Download Fails
- **Check** storage space (≥ model size + 1 GB)
- **Verify** internet connection
- **Try** different model/quantization
- **Check** logs in Settings → Advanced → Debug Logs

### Server Won't Start
- **Check** port 8080 not in use
- **Verify** LAN permission in Settings
- **Restart** app and try again
- **Check** battery optimization (exclude PLLM)

### Connection Refused
- **Verify** same WiFi network
- **Check** firewall (Windows: allow Python/OpenCode)
- **Use** Local URL for same-device testing
- **Enable** LAN in Server settings

### Slow Inference
- **Close** other apps to free RAM
- **Use** smaller quantization (Q4_K_M vs Q8_0)
- **Enable** GPU layers if available
- **Reduce** context length
- **Check** thermal throttling in Performance tab

### Model Won't Load
- **Verify** GGUF format (not .bin, .safetensors)
- **Check** RAM ≥ model size + 2 GB
- **Try** different quantization
- **Restart** app to clear memory

---

## Advanced Configuration

### Custom Model Path
1. **Settings** → **Storage** → **Download Path**
2. **Select** folder (external SD card supported)
3. **Restart** app

### Performance Profiles
- **Battery Saver**: Minimal threads, reduced context
- **Balanced**: Recommended for most devices
- **Performance**: Max threads, full context
- **Custom**: Manual configuration

### Network Settings
- **Port**: 8080 default (change if conflict)
- **Bind Address**: 0.0.0.0 (all interfaces) or 127.0.0.1 (local only)
- **LAN Access**: Opt-in only (Security → Server)

---

## Uninstallation

1. **Stop** server if running
2. **Long-press** app icon → Uninstall
3. **Confirm** removal of all data
4. **Optional**: Delete `/Android/data/com.dsdexdev.pllm/files/models/` manually

---

## Support

- **GitHub Issues**: https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/issues
- **Discussions**: https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/discussions
- **Documentation**: https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/tree/main/docs