# PLLM Architecture Decisions

This document captures the key architectural decisions made during PLLM development.

## 1. Module Structure

### Decision: Modular Gradle Multi-Project

**Chosen approach**: Single root project with included Gradle subprojects rather than separate repositories.

**Rationale**:
- Unified build configuration with shared dependencies
- Atomic commits and versioning
- Single GitHub repository (cleanliness requirement from spec)
- Easier CI pipeline management
- No need for Git LFS or large binary handling

**Considered alternatives**:
- Multi-repository approach — rejected due to "clean repository" requirement
- Single monolithic module — rejected due to maintainability concerns
- Separate feature modules only — rejected because core infrastructure (database, inference) needs shared access

### Module Boundary Decisions

| Module | Purpose | Boundary Rationale |
|--------|---------|-------------------|
| `:core:common` | Shared models, Result type, utilities | Pure Kotlin, no Android UI |
| `:core:designsystem` | Theme, typography, reusable Compose components | UI-independent, can be tested without device |
| `:core:database` | Room entities, DAOs, TypeConverters | Data access layer only |
| `:core:network` | Ktor client, serialization, API communication | Network layer abstraction |
| `:core:security` | Auth, encryption, keystore operations | Security-critical separation |
| `:core:device` | Hardware detection, compatibility analysis | Device-specific but reusable |
| `:core:monitoring` | Metrics, logging, activity tracking | Infrastructure concerns |
| `:feature:dashboard` | Main overview screen | High-level feature integration |
| `:feature:models` | Model Center UI | User-facing model management |
| `:feature:studio` | AI Studio chat interface | Core user interaction |
| `:feature:server` | Server management UI | Configuration and monitoring |
| `:feature:connections` | Client setup guides | Documentation/UX focus |
| `:feature:performance` | Monitoring and benchmarks | Non-functional concerns |
| `:feature:automations` | Rules and triggers | User-controlled features |
| `:feature:settings` | Application configuration | User preferences |

### :inference: vs :feature: Inference

**Decision**: Separate `:inference:` module tree from feature modules.

**Rationale**:
- Inference engine is reusable across features
- Testable without UI
- Clear separation of concerns
- Other features could plug into same inference engine

### :server: vs :feature: Server

**Decision**: Separate `:server:` module tree.

**Rationale**:
- Server is infrastructure, not a UI feature
- Could be extracted to separate service
- Testing without full UI dependency

## 2. Dependency Management

### Version Catalog (`gradle/libs.versions.toml`)

**Chosen approach**: Centralized version catalog in root project.

**Rationale**:
- Single source of truth for all versions
- Easy updates — bump once, propagate everywhere
- Avoids version drift between modules
- Gradle best practice

### Dependency Propagation

**Pattern**: Feature modules depend on core modules only; `:app` depends on all feature modules.

```kotlin
// Example: Studio feature depends on core infrastructure
dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    // ... other core modules
}
```

### Plugin Management

**Centralized in root `build.gradle.kts`**:
- All Gradle plugins declared once
- Resolution strategy for Android plugins
- Kotlin compiler arguments configured once

## 3. Architecture Pattern

### MVVM + Clean Architecture

**Chosen pattern**: Model-View-ViewModel with Clean Architecture layers.

**Layers**:
1. **Presentation** — Compose UI, ViewModels
2. **Domain** — Use cases, business logic (via Repository)
3. **Data** — Room, DataStore, network clients, Hilt DI

**Rationale**:
- Testability — ViewModels testable without UI
- Separation of concerns — Clear module boundaries
- Maintainability — Easy to modify one layer without affecting others
- Hilt integration — Constructor injection works well

### Dependency Injection: Hilt

**Chosen framework**: Google Hilt for Dependency Injection.

**Rationale**:
- Standard Android approach (room around Dagger)
- Compile-time performance (no reflection at runtime)
- Easy testing with HiltAndroidRule
- Official Google support
- Clean constructor injection syntax

### Data Persistence: Room Database

**Chosen solution**: Room SQLite database.

**Rationale**:
- Android-optimized SQLite library
- Compile-time schema validation
- LiveData/Flow support via Room
- Migration support for schema evolution
- Testable with in-memory database

**Alternative considered**: DataStore (Preferences DataStore)
- Rejected for: Complex entity relationships, need for Room's query API
- Kept as: User preferences stored in DataStore

## 4. Inference Engine Design

### Decision: JNI Bridge to llama.cpp

**Architecture**: Kotlin ← JNI ← C++ llama.cpp library

**Rationale**:
- llama.cpp is the most mature, widely-adopted GGUF inference engine
- Strong Android NDK support via llama.cpp's `llama.android` example
- CPU-optimized with NEON intrinsics
- Vulkan support planned for future
- Active development and community

**JNI Design Decisions**:

| Aspect | Decision | Reason |
|--------|----------|--------|
| Threading | Main thread for API, IO thread for generation | Avoids blocking UI; matches Android patterns |
| Memory management | Explicit load/unload calls | Prevents native memory leaks |
| Streaming | Channel-based callback system | Reactive Kotlin Flow compatible |
| Error handling | Sealed `InferenceError` class | Comprehensive error coverage |
| Model lifecycle | `loadModel()` / `unloadModel()` explicit | User controls when to load |

**Alternative backends evaluated**:
- **ONNX Runtime** — Good cross-platform support, but less mature GGUF support
- **TensorFlow Lite** — Deprecated for on-device inference, TensorFlow 3 roadmap unclear
- **ONNX Runtime GenAI** — Too new, limited Android NDK support
- **Pure Kotlin implementation** — Would need to reimplement llama.cpp logic

### Native Library Distribution

**Decision**: CMake build via Gradle `externalNativeBuild`.

**Rationale**:
- Standard Android NDK build pattern
- Can target specific ABIs (arm64-v8a, armeabi-v7a, x86_64)
- CMakeLists.txt controls compilation flags
- Install to `app/src/main/jniLibs` or custom location

### Kotlin Serialization

**Decision**: `kotlinx.serialization` for all data transfer.

**Rationale**:
- Native Kotlin multiplatform support
- Compile-time safety for schema changes
- Works well with Hilt and Room (via TypeConverters)
- JSON and ProtoBuf support
- Default for Kotlin-first projects

**Alternative**: Moshi, Gson
- Kept as fallback: Moshi for third-party APIs not using serialization

## 4. API Design

### OpenAI-Compatible Endpoints

**Decided endpoints** (from spec §9):
- `GET /health` — Server health
- `GET /v1/models` — List models
- `GET /v1/models/{model_id}` — Model detail
- `POST /v1/chat/completions` — Chat completions
- `POST /v1/completions` — Text completions
- `POST /v1/embeddings` — Embeddings (not yet implemented)

**Design decisions**:
- **Streaming via SSE** — Server-Sent Events for real-time token delivery
- **Authentication** — API key in Authorization header or query parameter
- **Request validation** — Schema validation before inference
- **Error responses** — Standard OpenAI error format
- **Usage tracking** — Prompt/completion token counts

### Authentication Strategy

**Decision**: API key in header, generated at server start.

**Rationale**:
- Simple for developer onboarding
- No external identity provider needed
- Can rotate keys via UI
- Android Keystore for key persistence
- Explicit user action required to enable LAN access (security principle)

### Request Size Limits

**Decision**: Max 10MB per request, configurable.

**Rationale**:
- Mobile devices have limited memory
- Prevent OOM crashes from giant prompts
- Configurable per deployment
- Warns users about excessive requests

## 5. Navigation Architecture

### Decision: Jetpack Compose Navigation

**Chosen**: `androidx.navigation:navigation-compose`.

**Rationale**:
- Type-safe route navigation
- Deep link support
- Back stack management
- Argument passing between screens
- Compose-native (no XML fragments)

**Route scheme** (from `MainActivity`):
```
dashboard → models → studio → server → connections → performance → automations → settings
```

**Each route carries**:
- `viewModel` via `viewModels()` or `hiltViewModel()`
- `navController` for deep linking
- Optional route-specific arguments

### Bottom Navigation vs Side Drawer

**Decision**: Bottom navigation for primary routes, side drawer for secondary.

**Primary routes** (BottomNav):
- Dashboard
- Models  
- AI Studio
- Server

**Secondary routes** (Drawer or direct navigation):
- Connections
- Performance
- Automations
- Settings

**Rationale**:
- BottomNav for most-frequented screens
- Foldable devices have horizontal space for persistent nav
- Drawer accessible from anywhere

## 6. Security Model

### Decision: Default-Local, Opt-In LAN

**Chosen model**:
- Server binds to `127.0.0.1` by default (loopback only)
- User explicitly opts into LAN via settings
- Generated API keys, rotatable
- No automatic router port forwarding
- Clear risk disclosure for LAN access

**Rationale**:
- Mobile devices on untrusted networks
- Prevent accidental public exposure
- User-controlled convenience
- Aligns with privacy-first product goals

### Data Privacy

**Principles**:
- Private-by-default local execution
- No mandatory analytics
- No mandatory cloud synchronization
- No hidden network traffic
- Android Keystore for secrets
- Diagnostics export opt-in only

**Data never sent without consent**:
- Model download URLs (user chooses)
- API usage metrics (opt-in)
- Crash reports (opt-in)
- Diagnostic data (opt-in)

## 6. Build and Release

### CI Pipeline

**Decision**: GitHub Actions on every push/PR.

**Workflows**:
- `android-ci.yml` — Build, lint, test
- On failure: block merge (if branch protection rules set)
- On success: artifact upload (APK/AAB)

### Release Process

1. Version bump in `gradle.properties`
2. Update `CHANGELOG.md`
3. Final testing on device
4. `./gradlew assembleRelease`
5. Sign with release keystore (user-configurable)
6. GitHub Release with APK/AAB
7. Update `PROJECT_STATUS.md` and `NEXT_STEPS.md`

### APK vs AAB

**Both supported**:
- `assembleDebug/Release` — APK for sideloading, testing
- `bundleRelease` — AAB for Google Play Store
- Play Console upload from AAB

### Native Library Updates

**Decision**: Llama.cpp as git submodule.

**Process**:
```
git submodule update --remote third_party/llama.cpp
./gradlew :inference:native:externalNativeBuildResetArm64
```

### Gradle Configuration

**Key settings** (`gradle.properties`):
```
android.nonTransitiveRClass=true
android.enableBuildCache=true
kotlin.incremental=true
android.abiFilters=arm64-v8a,armeabi-v7a,x86_64
```

## 6. Testing Strategy

### Test Levels

| Level | Framework | Scope |
|-------|-----------|-------|
| Unit | JUnit, MockK | Business logic, Repository |
| Integration | Turbine | Database operations, Flow |
| UI | Compose Testing | Screen interactions |
| Device | Physical/emulator | Native inference, UI flows |

### Test Targets

- Model metadata parsing
- Model compatibility analysis
- Download handling and resumability
- Model loading and unloading
- JNI lifecycle (load/unload/cancel)
- Native inference (basic generation)
- Token streaming cancellation
- Memory pressure handling
- API request validation
- API authentication
- OpenAI response format compatibility
- SSE streaming behavior
- Request cancellation
- Server lifecycle (start/stop)
- Client connectivity
- Network changes detection
- Database migrations
- Settings persistence
- Foldable screen transitions
- Responsive layouts (6 screen sizes)
- Low-memory operation
- Error recovery scenarios

### Device Testing Priorities

1. **Samsung Galaxy Z Flip** (primary physical target)
2. **Emulator** with API 34, x86_64
3. **Pixel 8 Pro** (if available)
4. **Various ABI configurations**

### Test Matrix

| Device | ABI | Android | Inference | Notes |
|--------|-----|---------|-----------|-------|
| Z Flip | arm64-v8a | 34 | Basic | Primary target |
| Emulator | arm64-v8a | 34 | Basic | CI |
| Emulator | x86_64 | 34 | Basic | CI |
| Z Flip | armeabi-v7a | 34 | Basic | Fallback |
| Various | All | All | Stress | Nightly |

## 7. Future Considerations

### Distributed Inference

**Not implemented by spec**: True distributed inference across multiple phones.

**Architecture designed for future**:
- Multi-device host interface planned (Milestone 11)
- Device monitoring and discovery interfaces
- Resource-aware task placement hooks
- Cluster management abstractions

**Design principle**: Individual device host solid first, then distributed on top.

### Alternative Inference Backends

**Planned extensibility**:
- Abstract `InferenceEngine` interface
- Pluggable backends via service loader
- Future: NNAPI, Vulkan, Metal, QNN acceleration
- Future: Cloud fallback for overflow

### Multi-Model Support

**Current**: Single model at a time.

**Future**: Queue of models, auto-unload, priority-based.

### Multi-User Support

**Not implemented**: Single-device, single-user model.

**Design note**: Authentication per-connection, not per-user.

## 8. Deviations from Spec

### Minor Deviations (Intentional)

| Spec Section | Deviation | Reason |
|--------------|-----------|--------|
| §7. Model Configuration | Some settings exposed conditionally | Only expose settings that make sense on device |
| §9. API Endpoints | `POST /v1/embeddings` returns 501 not implemented | Embeddings require separate model; not yet validated |
| §12. Android Hosting Service | Foreground service type `dataSync` only | `connectedDevice` added for Z Flip support |
| §14. Autopilot | Hardware analysis implemented, model advisor pending | Core inference takes priority |
| §20. Security and Privacy | No mandatory analytics ✅ | Product principle, implemented |
| §25. Release and Build Engineering | Debug/Release APK + AAB supported | Build infrastructure available |

### Minor Omissions (Will Add)

- `docs/ARCHITECTURE.md` — Will create after Milestone 1
- `docs/OPENCODE_INTEGRATION.md` — Will create after OpenCode config
- `docs/PYTHON_INTEGRATION.md` — Will create after Python SDK tests
- Full `CHANGELOG.md` — Will populate with each release
- `SECURITY.md` and `PRIVACY.md` — Will create before public release

## 9. Summary of Decisions

| Category | Decision |
|----------|----------|
| **Module Structure** | Multi-project Gradle, 30 modules |
| **Architecture** | MVVM + Clean Architecture |
| **DI** | Hilt |
| **Database** | Room SQLite |
| **Inference** | JNI → llama.cpp |
| **API** | OpenAI-compatible SSE |
| **Auth** | API key, opt-in LAN |
| **Navigation** | Navigation Compose |
| **Security** | Default-local, opt-in |
| **CI** | GitHub Actions |
| **Testing** | Unit + Integration + Device |
| **Build** | Gradle Kotlin DSL |
| **Roadmap** | 13 milestones defined |

---

*Document last updated: 2026-12-31*
*Decision log maintained for verifiability*