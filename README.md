# PLLM — Phone LLM Hoster

<div align="center">
  <a href="https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster">
    <img src="https://raw.githubusercontent.com/Dandusnehith/PLLM-Phone-LLM-Hoster/main/docs/assets/logo.svg" alt="PLLM Logo" width="200"/>
  </a>
  <br/>
  <h3>Your Phone. Your Models. Your AI Infrastructure.</h3>
</div>

<div align="center">

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-orange.svg)](https://developer.android.com/jetpack/compose)
[![llama.cpp](https://img.shields.io/badge/Engine-llama.cpp-purple.svg)](https://github.com/ggml-org/llama.cpp)
[![API](https://img.shields.io/badge/API-OpenAI%20Compatible-red.svg)](https://platform.openai.com/docs/api-reference)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![GitHub Release](https://img.shields.io/github/v/release/Dandusnehith/PLLM-Phone-LLM-Hoster.svg)](https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/releases)
[![GitHub Stars](https://img.shields.io/github/stars/Dandusnehith/PLLM-Phone-LLM-Hoster.svg)](https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/stargazers)
[![GitHub Forks](https://img.shields.io/github/forks/Dandusnehith/PLLM-Phone-LLM-Hoster.svg)](https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/network/members)

</div>

---

## 🎯 Overview

**PLLM** (Phone LLM Hoster) is a comprehensive Android application that transforms your smartphone into a portable, private AI inference server. Run GGUF language models locally on your device and expose them through an **OpenAI-compatible REST API** that other applications and computers can use.

### The Core Experience

```text
┌─────────────┐     HTTPS      ┌─────────────┐     ┌─────────────┐
│   Android   │ ◄─────────────► │   Windows   │ ◄──► │   Linux/    │
│   Phone     │   REST API     │   Desktop   │      │   macOS     │
│  (Host)     │   + WebSocket  │  (Client)   │      │  (Client)   │
└─────────────┘                └─────────────┘      └─────────────┘
       ▲                            ▲                   ▲
       │                            │                   │
       └────────────── Local Network ──────────────────┘
```

1. **Install PLLM** on your Android phone
2. **Download a GGUF model** (Llama, Mistral, Gemma, Phi, etc.)
3. **Start the server** — PLLM exposes a local API endpoint
4. **Connect from any device** — Use OpenCode, Python, VS Code, or any OpenAI-compatible client
5. **Run inference locally** — Your phone does the computation, no cloud required

---

## ✨ Features

### 🏠 **Local-First Architecture**
- **Zero cloud dependency** — Models run entirely on your device
- **Offline capable** — Works without internet after model download
- **Privacy by design** — Your data never leaves your device
- **No accounts required** — No sign-up, no tracking, no mandatory analytics

### 🤖 **Model Management**
| Feature | Description |
|---------|-------------|
| **Hugging Face Integration** | Discover and download models directly from HF Hub |
| **GGUF Support** | All quantization levels (Q2_K through Q8_0, F16, BF16) |
| **Smart Compatibility** | Honest assessment of what runs on your hardware |
| **Import Local Models** | Load GGUF files from storage |
| **Model Collections** | Curated categories (Coding, Reasoning, General, etc.) |
| **Download Manager** | Pause/resume/cancel with HTTP Range requests |
| **SHA-256 Verification** | Integrity checks on downloaded models |

### 💬 **AI Studio**
- **Built-in chat interface** — Test models directly in the app
- **Conversation history** — Persistent local chat storage
- **Streaming responses** — Real-time token generation
- **System prompts & parameters** — Full control over generation
- **Markdown & code rendering** — Syntax highlighting for code blocks
- **Model switching** — Hot-swap models mid-conversation

### 🌐 **OpenAI-Compatible API Server**
| Endpoint | Description | Streaming |
|----------|-------------|-----------|
| `GET /health` | Server health check | ❌ |
| `GET /v1/models` | List available models | ❌ |
| `GET /v1/models/{id}` | Model details | ❌ |
| `POST /v1/chat/completions` | Chat completions | ✅ SSE |
| `POST /v1/completions` | Text completions | ✅ SSE |
| `POST /v1/embeddings` | Embeddings (planned) | ❌ |

**Compatible with:** OpenCode, Python OpenAI SDK, VS Code (Continue/Cody), LangChain, AutoGPT, cURL, and any OpenAI-compatible client.

### 📱 **Universal Android Support**
- **All major brands**: Samsung, Google Pixel, OnePlus, Xiaomi, Motorola, OPPO, Vivo, Sony, etc.
- **All form factors**: Phones, tablets, foldables (Flip, Fold, dual-screen)
- **Adaptive UI** — Optimized for every screen size
- **Foldable features** — Flex Mode, cover screen widgets (Samsung Z Flip/Fold)

### ⚡ **Performance & Monitoring**
- **Real-time metrics** — CPU, RAM, temperature, battery, inference speed
- **Benchmark suite** — Model load, prompt processing, token generation, sustained inference
- **Performance profiles** — Battery Saver, Balanced, Performance, Custom
- **Thermal management** — Automatic throttling warnings
- **Memory pressure handling** — Automatic model unloading under pressure

### 🔧 **Automation**
- **Event-driven rules** — Model downloaded, server stopped, low storage, thermal throttle
- **Actions** — Notifications, unload model, limit requests, apply profile
- **User-controlled** — Inspect, pause, delete any automation
- **Schedule support** — Time-based triggers

### 🔒 **Security**
- **API key authentication** — Generated secure keys with rotation
- **Local-only by default** — LAN access requires explicit opt-in
- **Rate limiting** — Configurable request limits
- **Request validation** — Size limits, input sanitization
- **Android Keystore** — Hardware-backed key storage
- **End-to-end encryption** — AES-GCM for sensitive data

---

## 📋 Requirements

| Component | Minimum | Recommended |
|-----------|---------|-------------|
| Android Version | 7.0 (API 24) | 13+ (API 33) |
| RAM | 4 GB | 8 GB+ |
| Storage | 2 GB free | 10 GB+ free |
| CPU | ARM64 (arm64-v8a) | ARM64 with NEON |
| GPU | Optional | Vulkan 1.1+ for acceleration |

> **Note:** Model compatibility depends on available RAM. A 7B Q4_K_M model (~4 GB) typically needs ~6 GB total RAM for comfortable inference.

---

## 🚀 Quick Start

### 1. Build from Source

```bash
# Clone the repository
git clone https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster

# Initialize submodules (for llama.cpp)
git submodule update --init --recursive

# Build debug APK
./gradlew.bat assembleDebug

# Install on device
./gradlew.bat installDebug
```

### 2. Download a Model

1. Open PLLM → **Models** → **Discover**
2. Search for a model (e.g., "Llama-3-8B-Instruct-Q4_K_M")
3. Tap **Download** — PLLM handles the rest

### 3. Start the Server

1. Go to **Server** tab
2. Tap **Start Server**
3. Note the **Local URL** (e.g., `http://192.168.1.100:8080/v1`) and **API Key**

### 4. Connect from Your Computer

#### OpenCode
```bash
opencode config set --endpoint http://PHONE_IP:8080/v1 --key YOUR_API_KEY
```

#### Python
```python
from openai import OpenAI

client = OpenAI(
    base_url="http://PHONE_IP:8080/v1",
    api_key="YOUR_API_KEY"
)

response = client.chat.completions.create(
    model="llama-3-8b-instruct",
    messages=[{"role": "user", "content": "Hello!"}]
)
print(response.choices[0].message.content)
```

#### cURL
```bash
curl -X POST http://PHONE_IP:8080/v1/chat/completions \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model": "llama-3-8b-instruct",
    "messages": [{"role": "user", "content": "Hello!"}],
    "stream": true
  }'
```

#### VS Code (Continue/Cody)
```json
{
  "continue.endpoint": "http://PHONE_IP:8080/v1",
  "continue.apiKey": "YOUR_API_KEY",
  "continue.model": "llama-3-8b-instruct"
}
```

---

## 🏗️ Architecture

```
PLLM/
├── app/                    # Main application module
├── core/
│   ├── common/             # Shared models, Result types
│   ├── designsystem/       # UI theme, components, icons
│   ├── database/           # Room entities, DAOs, repositories
│   ├── network/            # HTTP client, API communication
│   ├── security/           # Auth, encryption, key management
│   ├── device/             # Hardware detection, compatibility
│   └── monitoring/         # Performance metrics, logging
├── feature/
│   ├── dashboard/          # Main overview screen
│   ├── models/             # Model Center (discover, download, manage)
│   ├── studio/             # AI Studio (chat interface)
│   ├── server/             # Server management
│   ├── connections/        # Client connection guides
│   ├── performance/        # Monitoring & benchmarks
│   ├── automations/        # Automation rules
│   └── settings/           # App settings
├── inference/
│   ├── api/                # Inference engine interface
│   ├── llama/              # llama.cpp Kotlin wrapper
│   └── native/             # JNI bridge, C++ implementation
├── server/
│   ├── api/                # OpenAI-compatible REST API
│   └── runtime/            # Embedded Ktor server, foreground service
├── modelmanager/           # Model download, import, validation
└── data/                   # Data layer, repositories
```

### Technology Stack

| Layer | Technology |
|-------|------------|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM, Clean Architecture, Hilt DI |
| Database | Room, DataStore |
| Networking | Ktor Client/Server, OkHttp |
| Inference | llama.cpp (C++), JNI |
| Build | Gradle Kotlin DSL, Version Catalogs |
| Testing | JUnit, Turbine, MockK, Robolectric |

---

## 📱 Samsung Z Flip / Fold Support

PLLM provides first-class support for Samsung foldable devices:

| Feature | Z Flip | Z Fold | Dual Screen |
|---------|--------|--------|-------------|
| **Main Display** | ✅ Full PLLM | ✅ Full PLLM | ✅ Full PLLM |
| **Cover Screen** | ✅ Widgets | ❌ | ✅ Widgets |
| **Flex Mode** | ✅ Split layout | ✅ Split layout | ✅ |
| **Flex Window** | ✅ Official SDK | ✅ | ✅ |
| **Continuity** | ✅ Seamless | ✅ Seamless | ✅ |
| **Hinge Angle** | ✅ | ✅ | ✅ |

**Cover Screen Widget Actions:**
- Server start/stop
- Current model display
- Connection status
- Battery level
- Thermal status

---

## 🛠️ Building

### Prerequisites
- **JDK 17+** (Temurin recommended)
- **Android SDK** (API 34, Build Tools 34.0.0)
- **Android NDK** (27.0.12077973)
- **CMake** (3.22.1)
- **Git**

### Build Commands

```bash
# Debug build
./gradlew.bat assembleDebug

# Release build (requires signing config)
./gradlew.bat assembleRelease

# Android App Bundle
./gradlew.bat bundleRelease

# Run tests
./gradlew.bat test

# Lint check
./gradlew.bat lint

# Build native
./gradlew.bat :inference:native:externalNativeBuildDebug
```

### Native Library

The llama.cpp native library is built automatically via CMake:

```bash
# Update llama.cpp submodule
git submodule update --remote third_party/llama.cpp

# Rebuild native
./gradlew.bat :inference:native:externalNativeBuildClean
./gradlew.bat :inference:native:externalNativeBuildDebug
```

---

## 🧪 Testing

```bash
# Unit tests
./gradlew.bat test

# Instrumented tests (requires device/emulator)
./gradlew.bat connectedAndroidTest

# All tests
./gradlew.bat check
```

### Test Coverage Targets
- **Unit tests**: >80% for core modules
- **Integration tests**: >60% for data modules
- **UI tests**: Critical user flows
- **Device tests**: Physical Samsung Z Flip, Pixel emulators

---

## 📖 Documentation

| Document | Description |
|----------|-------------|
| [Architecture](docs/ARCHITECTURE.md) | System architecture with diagrams |
| [Roadmap](docs/ROADMAP.md) | 13-milestone development plan |
| [Changelog](docs/CHANGELOG.md) | Version history |
| [Security](docs/SECURITY.md) | Security model, threat model |
| [Privacy](docs/PRIVACY.md) | Local-first privacy policy |
| [Installation](docs/INSTALLATION.md) | User installation guide |
| [Build Windows](docs/BUILD_WINDOWS.md) | Developer build guide |
| [Contributing](CONTRIBUTING.md) | Contribution guidelines |

---

## 🤝 Contributing

We welcome contributions! Please see [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

1. Fork the repository
2. Create a feature branch (`feat/amazing-feature`)
3. Make your changes
4. Run tests and lint
5. Submit a pull request

### Code Standards
- Kotlin official style guide
- ktlint for formatting
- Clean Architecture + MVVM
- Conventional Commits

---

## 📄 License

```
Copyright 2024 DS_DEX_DEV Studios

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

**Third-party licenses:** llama.cpp (MIT), Android (Apache 2.0), Kotlin (Apache 2.0), and others. See [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

---

## 🙏 Acknowledgments

- **llama.cpp** by Georgi Gerganov and contributors — The incredible inference engine powering PLLM
- **ggml** — The tensor library behind llama.cpp
- **Android Open Source Project** — The platform making this possible
- **Jetpack Compose Team** — Modern UI toolkit
- **Ktor Team** — Elegant Kotlin networking

---

## 🔗 Links

- **GitHub**: https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster
- **Issues**: https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/issues
- **Discussions**: https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster/discussions
- **Website**: https://Dandusnehith.github.io/PLLM-Phone-LLM-Hoster

---

<div align="center">
  <sub>Built with ❤️ by <a href="https://github.com/dsdexdev">DS_DEX_DEV Studios</a></sub>
  <br/>
  <sub>PLLM — Your Phone. Your Models. Your AI Infrastructure.</sub>
</div>