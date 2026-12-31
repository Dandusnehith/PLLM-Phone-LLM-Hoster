# PLLM Test Status

## Test Overview

Testing is a critical part of PLLM development. This document tracks the current test coverage and status.

## Test Types and Frameworks

| Test Type | Framework | Location |
|-----------|-----------|----------|
| Unit Tests | JUnit 4, MockK | `*/src/test/` |
| Integration Tests | Turbine, JUnit 4 | `*/src/test/` |
| UI Tests | Compose Testing, Robolectric | `*/src/androidTest/` |
| Device Tests | Physical device, Emulator | Manual/CI |

## Current Test Coverage

### Core Modules

| Module | Unit Tests | Integration Tests | UI Tests | Coverage |
|--------|------------|-------------------|----------|----------|
| `:core:common` | ❌ | ❌ | N/A | 0% |
| `:core:designsystem` | ❌ | ❌ | ❌ | 0% |
| `:core:database` | ❌ | ❌ | N/A | 0% |
| `:core:network` | ❌ | ❌ | N/A | 0% |
| `:core:security` | ❌ | ❌ | N/A | 0% |
| `:core:device` | ❌ | ❌ | N/A | 0% |
| `:core:monitoring` | ❌ | ❌ | N/A | 0% |

### Feature Modules

| Module | Unit Tests | UI Tests | Coverage |
|--------|------------|----------|----------|
| `:feature:dashboard` | ❌ | ❌ | 0% |
| `:feature:models` | ❌ | ❌ | 0% |
| `:feature:studio` | ❌ | ❌ | 0% |
| `:feature:server` | ❌ | ❌ | 0% |
| `:feature:connections` | ❌ | ❌ | 0% |
| `:feature:performance` | ❌ | ❌ | 0% |
| `:feature:automations` | ❌ | ❌ | 0% |
| `:feature:settings` | ❌ | ❌ | 0% |

### Inference & Server Modules

| Module | Unit Tests | Integration Tests | Coverage |
|--------|------------|-------------------|----------|
| `:inference:api` | ❌ | ❌ | 0% |
| `:inference:llama` | ❌ | ❌ | 0% |
| `:inference:native` | ❌ | ❌ | 0% |
| `:server:api` | ❌ | ❌ | 0% |
| `:server:runtime` | ❌ | ❌ | 0% |

### Data & Model Manager

| Module | Unit Tests | Integration Tests | Coverage |
|--------|------------|-------------------|----------|
| `:modelmanager` | ❌ | ❌ | 0% |
| `:data` | ❌ | ❌ | 0% |

## Test Infrastructure

### Dependencies Configured
```kotlin
// Unit testing
testImplementation("junit:junit:4.13.2")
testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
testImplementation("com.google.truth:truth:1.1.3")
testImplementation("io.mockk:mockk:1.13.14")
testImplementation("app.cash.turbine:turbine:1.0.0")
testImplementation("org.robolectric:robolectric:4.11")

// Android testing
androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
androidTestImplementation("androidx.compose.ui:ui-test-junit4")
androidTestImplementation("androidx.compose.ui:ui-test-manifest")
```

### Test Runner Configuration
- **Unit tests**: Standard JUnit runner
- **Instrumented tests**: AndroidJUnitRunner
- **Compose tests**: ComposeTestRule

## Test Plans by Component

### 1. Core Common (High Priority)

**Test Cases**:
- `Result` sealed class: success/failure, mapping, chaining
- `DeviceInfo` serialization/deserialization
- `ModelInfo` compatibility calculations
- `InferenceSettings` device recommendations
- `GenerationConfig` validation
- `ApiModels` JSON round-trip

**Files**: `core/common/src/test/`

### 2. Database (High Priority)

**Test Cases**:
- Entity insertion/retrieval
- DAO query results
- Flow emission on changes
- Migration from v1 → v2
- TypeConverter correctness
- Concurrent access handling

**Files**: `core/database/src/test/`, `core/database/src/androidTest/`

### 3. Device Detection (High Priority)

**Test Cases**:
- Device info extraction
- Foldable detection (mock)
- Performance tier classification
- GPU/Vulkan support detection
- NNAPI/NPU detection
- Battery/thermal API calls

**Files**: `core/device/src/test/`

### 4. Inference Engine (Critical)

**Test Cases**:
- Interface contract compliance
- Model load/unload lifecycle
- Generation config validation
- Token streaming callbacks
- Cancellation handling
- Memory pressure detection
- Error recovery

**Files**: `inference/api/src/test/`, `inference/llama/src/test/`

### 5. API Server (High Priority)

**Test Cases**:
- Request/response validation
- OpenAI schema compatibility
- Streaming SSE format
- Authentication middleware
- Rate limiting
- Error response format
- Model listing

**Files**: `server/api/src/test/`

### 6. Server Runtime (High Priority)

**Test Cases**:
- Server start/stop lifecycle
- Foreground service binding
- Wake lock management
- Notification updates
- Request tracking

**Files**: `server/runtime/src/test/`, `server/runtime/src/androidTest/`

### 7. Design System (Medium Priority)

**Test Cases**:
- Theme color resolution (dark/light)
- Typography application
- Component rendering
- Accessibility properties

**Files**: `core/designsystem/src/test/`, `core/designsystem/src/androidTest/`

### 8. Feature Screens (Medium Priority)

**Test Cases per Screen**:
- Navigation to/from screen
- State rendering (loading, error, empty, data)
- User interaction handling
- Back stack behavior
- Configuration changes

**Files**: `feature/*/src/androidTest/`

## CI Test Execution

### GitHub Actions

```yaml
test:
  needs: lint
  runs-on: ubuntu-latest
  steps:
    - uses: actions/checkout@v4
    - uses: actions/setup-java@v4
      with:
        distribution: 'temurin'
        java-version: '17'
    - run: ./gradlew test --no-daemon
```

### Target Metrics
- **Unit test coverage**: >80% for core modules
- **Integration test coverage**: >60% for data modules
- **UI test coverage**: Key user flows
- **Test execution time**: <10 minutes total

## Device Testing

### Emulator Configurations

| Config | API Level | ABI | Screen |
|--------|-----------|-----|--------|
| Pixel 6 | 34 | arm64-v8a | 1080x2400 |
| Pixel 7 Pro | 34 | arm64-v8a | 1440x3120 |
| Pixel Tablet | 34 | arm64-v8a | 1600x2560 |
| Galaxy Z Flip | 34 | arm64-v8a | Foldable |
| Generic x86_64 | 34 | x86_64 | 1080x1920 |

### Physical Device Testing

**Primary Target**: Samsung Galaxy Z Flip (exact model TBD)

**Test Scenarios**:
- Main unfolded display → full app
- Folded state → compact UI
- Flex mode → split layout
- Cover screen → widget (if supported)
- Continuity on fold/unfold
- Thermal behavior under load
- Battery drain during inference
- Background service lifecycle

### Test Checklist for Device Validation

- [ ] App installs and launches
- [ ] Navigation works across all screens
- [ ] Theme renders correctly (dark mode default)
- [ ] Model download starts
- [ ] Model loads into memory
- [ ] AI Studio generates response
- [ ] Server starts on port 8080
- [ ] Local connection works (127.0.0.1)
- [ ] LAN connection works (WiFi)
- [ ] OpenCode connects
- [ ] Python SDK connects
- [ ] Streaming tokens received
- [ ] Request cancellation works
- [ ] Background service persists
- [ ] Fold/unfold transitions smooth
- [ ] Memory pressure handled
- [ ] Thermal warnings appear

## Mocking Strategy

### Network Mocking
- Use `MockWebServer` for API responses
- Mock Hugging Face model listings
- Mock model file downloads

### Inference Mocking
- Implement fake `InferenceEngine` for UI tests
- Pre-recorded token streams
- Configurable latency/error rates

### Database Testing
- Use Room in-memory database
- Test migrations with `runMigrationsAndValidate`

### Device Info Mocking
- Use `ActivityScenario` with mocked `Context`
- Provide fake `Build` properties via reflection

## Test Data

### Fixtures Location
`core/common/src/test/resources/testdata/`

### Required Fixtures
- Sample ModelInfo objects
- Sample DeviceInfo objects
- Sample ApiModels (requests/responses)
- Sample chat conversations

## Regression Tests

### Critical Path Tests (Run on every PR)

1. Model download → load → generate
2. Server start → request → response
3. Database write → read → flow emit
4. Navigation: dashboard → models → studio → back
5. Settings persistence across restarts
6. Theme toggle (if implemented)

### Nightly/Release Tests

- Full benchmark suite on physical device
- Memory leak detection (LeakCanary)
- Performance regression check
- Battery drain measurement
- Network change resilience

---

*Test status: Infrastructure ready, test implementation pending*
*Last updated: 2026-12-31*