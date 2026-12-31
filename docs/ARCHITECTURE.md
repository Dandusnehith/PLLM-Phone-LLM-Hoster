# PLLM Architecture

## System Overview

PLLM (Phone LLM Hoster) is an Android application that transforms smartphones into local AI inference servers. The system consists of a modular Android app with native inference capabilities via llama.cpp, exposing an OpenAI-compatible REST API.

```
┌─────────────────────────────────────────────────────────────────┐
│                        PLLM Application                          │
├─────────────────────────────────────────────────────────────────┤
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐              │
│  │   Core      │  │  Feature    │  │  Inference  │              │
│  │  Modules    │  │  Modules    │  │  Engine     │              │
│  ├─────────────┤  ├─────────────┤  ├─────────────┤              │
│  │ • common    │  │ • dashboard │  │ • api       │              │
│  │ • designsys │  │ • models    │  │ • llama     │              │
│  │ • database  │  │ • studio    │  │ • native    │              │
│  │ • network   │  │ • server    │  └──────┬──────┘              │
│  │ • security  │  │ • connections│         │                    │
│  │ • device    │  │ • performance│    JNI │                    │
│  │ • monitoring│  │ • automations│         ▼                    │
│  └─────────────┘  │ • settings  │  ┌─────────────┐              │
│                   └─────────────┘  │  llama.cpp  │              │
│                                    │  (C++ JNI)  │              │
│  ┌─────────────┐                   └─────────────┘              │
│  │   Server    │                                               │
│  │  Modules    │                                               │
│  ├─────────────┤                                               │
│  │ • api       │                                               │
│  │ • runtime   │                                               │
│  └─────────────┘                                               │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
                    ┌─────────────────┐
                    │   Android OS    │
                    │  (Linux Kernel) │
                    └─────────────────┘
```

## Core Modules

### :core:common
Shared data models, Result type, and utility classes used across all modules.

**Key Types:**
- `Result<T>` - Functional error handling
- `DeviceInfo` - Hardware specifications
- `ModelInfo` - Model metadata and compatibility
- `InferenceState` - Real-time inference status
- `ApiModels` - OpenAI-compatible request/response DTOs

### :core:designsystem
Complete design system with PLLM branding (dark theme, purple accents).

**Components:**
- `PLLMTheme` - Material3 theme wrapper
- `Color.kt` - Purple palette, surface colors, status colors
- `Typography.kt` - Display, headline, title, body, label, code styles
- `Components.kt` - Reusable UI components (cards, buttons, indicators, charts)
- `BrandIcons.kt` - Material icons mapped to semantic names

### :core:database
Room database with entities for all persistent data.

**Entities:**
- `ModelEntity` - Downloaded/installed models
- `ConversationEntity` / `MessageEntity` - Chat history
- `ServerConfigEntity` - Server configuration
- `ClientConnectionEntity` - Connected clients
- `BenchmarkEntity` - Performance benchmarks
- `DownloadHistoryEntity` - Download tracking
- `AutomationRuleEntity` - User automation rules
- `ActivityLogEntity` - Audit trail
- `UserPreferencesEntity` - Settings

### :core:network
Ktor HTTP client for external API communication (Hugging Face, model downloads).

### :core:security
Authentication, encryption, Android Keystore integration, API key management.

### :core:device
Hardware detection, foldable support, performance tier classification, compatibility analysis.

**Key Classes:**
- `DeviceDetector` - Hardware info, fold state, GPU/NPU detection
- `CompatibilityAdvisor` - Model-device compatibility analysis
- `PerformanceTier` - 6-tier classification (Entry → High-Memory Flagship)

### :core:monitoring
Real-time metrics collection (CPU, RAM, temperature, battery, inference speed).

## Feature Modules

### :feature:dashboard
Main overview screen with server status, metrics grid, quick actions, recent activity.

### :feature:models
Model Center with tabs: Discover, Installed, Downloads, Collections, Favorites.
- Hugging Face search integration
- Download manager with progress/resume
- Compatibility badges
- Model cards with architecture/quantization info

### :feature:studio
AI Studio chat interface with streaming responses, conversation history, model switching.

### :feature:server
Server management: start/stop, configuration, API endpoints, logs, client connections.

### :feature:connections
Client setup guides for OpenCode, Python SDK, VS Code, cURL with copyable configs.

### :feature:performance
Live monitoring (CPU, RAM, temp, battery), benchmark suite, performance profiles.

### :feature:automations
Rule-based automation: triggers (model downloaded, thermal, storage) → actions (notify, unload, limit).

### :feature:settings
Comprehensive settings: General, Appearance, Inference, Server, Storage, Privacy, Notifications, Advanced, About.

## Inference Engine

### :inference:api
Abstract interface for inference engines.

**Interface:** `InferenceEngine`
- `loadModel()` / `unloadModel()`
- `generate()` / `generateStream()`
- `tokenize()` / `detokenize()`
- `cancelGeneration()`
- `getMemoryUsage()`
- State via `StateFlow<InferenceState>`

### :inference:llama
llama.cpp Kotlin wrapper with JNI bridge.

**LlamaCppEngine:**
- Loads native library `pllm_inference`
- Delegates to JNI for all heavy operations
- Thread-safe via coroutines on IO dispatcher
- Streaming via callback + Channel

### :inference:native
C++ JNI bridge (`llama_bridge.cpp`)

**JNI Functions:**
- `nativeInit()` / `nativeShutdown()`
- `nativeLoadModel()` / `nativeUnloadModel()`
- `nativeGenerate()` / `nativeGenerateStream()`
- `nativeTokenize()` / `nativeDetokenize()`
- `nativeGetMemoryUsage()` / `nativeGetModelInfo()`
- `nativeCancelGeneration()` / `nativeWarmUp()`

**Native Architecture:**
- Global mutex for thread safety
- Single model/context at a time
- llama.cpp sampling chain (top-k → top-p → temp → penalties)
- SSE-compatible streaming callback
- Memory tracking (model, KV cache, context)

**CMake Build:**
- Links llama.cpp as subdirectory
- Targets: arm64-v8a, armeabi-v7a, x86_64
- NEON optimizations for ARM
- c++_shared STL

## Server Runtime

### :server:api
OpenAI-compatible REST API routes.

**Endpoints:**
- `GET /health` - Health check
- `GET /v1/models` - List models
- `GET /v1/models/{id}` - Model details
- `POST /v1/chat/completions` - Chat (streaming + non-streaming)
- `POST /v1/completions` - Text completions
- `POST /v1/embeddings` - Embeddings (stub)

**Features:**
- SSE streaming for chat completions
- API key authentication (Bearer token)
- Request validation
- Standard OpenAI error format

### :server:runtime
Embedded Ktor server as Android foreground service.

**PLLMServer (LifecycleService):**
- Start/stop/restart lifecycle
- Foreground notification with server status
- Wake lock for background operation
- Request tracking (active, total, success, failed)
- Uptime monitoring
- LAN URL discovery
- Model change notifications

**Network Security:**
- Default bind: 127.0.0.1 (loopback only)
- LAN access: opt-in via settings
- API key required by default
- Rate limiting (configurable)
- Request size limits

## Data Flow

### Model Loading
```
User → ModelsScreen → ModelManager.downloadModel()
  → Database.insert(DownloadStatus.DOWNLOADING)
  → HTTP Range request → File
  → SHA256 verify → Database.update(isDownloaded=true)
  → ModelsScreen.refresh()
```

### Inference Request (HTTP)
```
Client → HTTP POST /v1/chat/completions
  → ApiRoutes.validateAuth() → ApiRoutes.convertMessages()
  → InferenceEngine.generateStream()
    → LlamaCppEngine.generateStream()
      → JNI nativeGenerateStream()
        → llama.cpp sampling loop
        → Callback.onToken() → Channel → SSE chunk
  → SSE response to client
```

### Chat Message (Studio)
```
User → StudioScreen.sendMessage()
  → Conversation + Message → Database
  → InferenceEngine.generateStream()
    → Token stream → StudioScreen UI update
  → Assistant message → Database
```

## Security Model

1. **Default Local**: Server binds to 127.0.0.1 only
2. **Opt-in LAN**: User explicitly enables LAN binding
3. **API Keys**: Generated on first run, rotatable, Android Keystore
4. **No Cloud**: All inference local, no mandatory analytics
5. **Input Validation**: Request size limits, schema validation
6. **Rate Limiting**: Per-IP configurable limits

## Build System

- **Gradle Kotlin DSL** with version catalogs (`gradle/libs.versions.toml`)
- **30+ modules** with clean dependency graph
- **Compose Compiler** 2.0.0 for Kotlin 2.0
- **CMake** for native (llama.cpp + JNI)
- **Hilt** for DI
- **ProGuard** for release builds

## Deployment Targets

| Target | Min SDK | ABI |
|--------|---------|-----|
| Phones | 24 (Android 7.0) | arm64-v8a, armeabi-v7a |
| Tablets | 24 | arm64-v8a, x86_64 |
| Foldables | 24 | arm64-v8a |
| Emulators | 24 | x86_64, arm64-v8a |

## Testing Strategy

- Unit tests: JUnit, MockK, Turbine (Flow testing)
- Integration: Room in-memory, Ktor test client
- UI: Compose Testing, Robolectric
- Device: Physical Samsung Z Flip, Pixel emulators
- Benchmarks: Automated inference speed, memory, thermal

## Future Extensibility

- **Backend plugins**: NNAPI, Vulkan, QNN, Metal
- **Model formats**: Safetensors, ONNX, TensorRT
- **Distributed inference**: Multi-device clustering
- **Embeddings**: Dedicated embedding models
- **RAG**: Local document indexing + retrieval