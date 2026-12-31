# PLLM Changelog

## v0.1.0 — Milestone 1: Environment & Repository (2026-12-31)

### Added
- **Git repository** initialized at `C:\Users\dandu\Projects\PLLM`
- **GitHub repository** created: `https://github.com/Dandusnehith/PLLM-Phone-LLM-Hoster` (private)
- **Android SDK** installed with Platform 34, Build Tools 34.0.0, NDK 27, CMake 3.22.1
- **Gradle project** with Kotlin DSL and version catalogs
- **30+ Gradle modules** organized in clean architecture (core, feature, inference, server, modelmanager, data)
- **Project structure** established with proper module boundaries
- **README.md** — Complete project overview with features, quick start, architecture
- **LICENSE** — Apache 2.0 with third-party licenses
- **CONTRIBUTING.md** — Contribution guidelines
- **PROJECT_STATUS.md** — Current status tracking
- **NEXT_STEPS.md** — Detailed task breakdown for all 13 milestones
- **ARCHITECTURE_DECISIONS.md** — All major architectural choices documented
- **BUILD_STATUS.md** — Build environment and commands
- **TEST_STATUS.md** — Test infrastructure and coverage plans
- **GitHub Actions CI** workflow (`.github/workflows/android-ci.yml`)
- **AndroidManifest.xml** with proper permissions and services
- **local.properties.template** with SDK and signing config
- **.gitignore** comprehensive (excludes models, caches, temp files, secrets)
- **.editorconfig** for consistent code formatting

### Changed
- Initial project setup

### Deprecated
- N/A (initial release)

### Fixed
- N/A (initial release)

---

## v0.2.0 — Milestone 2: Device Intelligence (Planned)

### Added
- **DeviceDetector** with comprehensive hardware queries
- **Foldable detection** via Jetpack WindowManager, Samsung/Google detection
- **6-tier PerformanceTier classification** (Entry → High-Memory Flagship)
- **CompatibilityAdvisor** model recommendations per device tier
- **GPU/Vulkan/NPU detection** and info
- **Battery and thermal monitoring**
- **Fold state observation** (FLAT, HALF_OPENED via WindowManager)
- **Device info Flow** for UI integration
- **Performance tier classification logic** with API level awareness

### Changed
- Updated `core/device/` module structure
- Added `CompatibilityAdvisor` class for model recommendations

### Fixed
- N/A

---

## v0.3.0 — Milestone 3: Native Inference (Planned)

### Added
- **Complete JNI bridge** (`llama_bridge.cpp`) with:
  - Model loading/unloading with GGUF support
  - Sync and streaming token generation
  - Tokenization/detokenization
  - Memory usage tracking (model, KV cache, context)
  - Model info JSON retrieval
  - Warm-up and cancellation support
- **LlamaCppEngine Kotlin wrapper** with Flow-based state
- **CMakeLists.txt** for native build with llama.cpp submodule
- **Support for CPU** and Vulkan backends
- **Thread-safe mutex** locking for JNI calls
- **Proper JNI lifecycle** (Init → Load → Generate → Unload → Shutdown)
- **Native library** targeting arm64-v8a, armeabi-v7a, x86_64
- **NEON optimizations** for ARM architectures
- **kotlinx.serialization** for all data transfer

### Changed
- Updated `inference/llama/` module with new engine
- Updated `inference/native/` with C++ bridge
- Updated `inference/api/` with inference interface

### Fixed
- N/A

---

## v0.4.0 — Milestone 4: Model Center (Planned)

### Added
- **ModelManager** with download progress tracking
- **Pause/resume/cancel** support with HTTP range requests
- **SHA256 verification** of downloaded models
- **Local model import** from GGUF files
- **Search/mock Hugging Face model discovery**
- **Database entity management** for models
- **Download progress and status persistence**
- **SHA-256 hash calculation**
- **Mock model discovery** for testing

### Changed
- Added `modelmanager/` module
- Updated database entities for download tracking

### Fixed
- N/A

---

## v0.5.0 — Milestone 5: AI Studio (Planned)

### Added
- **Chat interface** with streaming responses
- **Conversation history** persistence (Room database)
- **Model switching** during conversations
- **System prompts** support
- **Parameter controls** (temperature, top-p, top-k, repeat penalty, seeds)
- **Markdown and code rendering** with syntax highlighting
- **Message copying, editing, regeneration**
- **Streaming token display** in real-time
- **Stop generation** capability

### Changed
- Updated `feature/studio/` with full chat UI
- Updated `MainViewModel` with chat state
- Updated `ApiModels` with chat message DTOs

### Fixed
- N/A

---

## v0.6.0 — Milestone 6: PLLM Server (Planned)

### Added
- **Ktor embedded server** as Android foreground service
- **OpenAI-compatible API routes**:
  - `GET /health`, `GET /v1/models`, `GET /v1/models/{id}`
  - `POST /v1/chat/completions` (streaming + non-streaming)
  - `POST /v1/completions` (text completions)
  - `POST /v1/embeddings` (stub)
- **SSE streaming** for chat completions
- **API key authentication** (Bearer token, rotatable)
- **Request queue management** with concurrent limits
- **Server health monitoring** and logging
- **Client connection tracking** (active, total, success, failed)
- **LAN URL discovery** via network interface scanning
- **Configurable port, bind address, timeout, rate limits**

### Changed
- Updated `server/runtime/` with PLLMServer lifecycle service
- Updated `server/api/` with complete API routes
- Updated `MainActivity` with server start/stop

### Fixed
- N/A

---

## v1.0.0 — PLLM 1.0 Release (Planned)

### Added
- **Complete workflow** from install to API connection
- **Cross-device connectivity** (PC → phone API)
- **Security hardened** (auth, opt-in LAN, rate limiting)
- **Professional polish** (accessibility, error messages)
- **Full documentation suite**
- **CI pipeline** (GitHub Actions)
- **Signed release builds**
- **GitHub Release** with APK/AAB

### Changed
- All previous milestones integrated
- All 13 milestones completed

### Fixed
- All critical defects resolved
- Performance optimized
- Memory leaks fixed
- UI refinements across all screens

---

*Changelog auto-generated from milestone commits. Last updated: 2026-12-31*