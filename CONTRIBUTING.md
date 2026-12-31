# Contributing to PLLM

Thank you for your interest in contributing to PLLM! This document provides guidelines for contributing to the project.

## Code of Conduct

By participating in this project, you agree to abide by our [Code of Conduct](CODE_OF_CONDUCT.md). Please be respectful and constructive in all interactions.

## How to Contribute

### Reporting Bugs

1. Check if the bug has already been reported in [Issues](https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/issues)
2. If not, create a new issue with:
   - Clear, descriptive title
   - Steps to reproduce
   - Expected vs actual behavior
   - Device info (model, Android version)
   - Logs/screenshots if applicable

### Suggesting Features

1. Check existing [Discussions](https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/discussions) and Issues
2. Create a feature request with:
   - Clear description of the feature
   - Use cases and motivation
   - Possible implementation approach

### Pull Requests

1. **Fork** the repository
2. **Create a branch** from `main` with a descriptive name:
   - `feat/feature-name` for new features
   - `fix/bug-description` for bug fixes
   - `docs/update-description` for documentation
   - `refactor/component-name` for refactoring
3. **Make your changes** following the guidelines below
4. **Test thoroughly** — run tests, lint, and verify on device
5. **Submit PR** with:
   - Clear title and description
   - Reference related issues
   - Screenshots for UI changes

## Development Setup

### Prerequisites

- Android Studio Koala or later
- JDK 17 (Temurin recommended)
- Android SDK 34
- Android NDK 27.0.12077973
- CMake 3.22.1
- Git

### Environment Setup

```bash
# Clone your fork
git clone https://github.com/YOUR_USERNAME/PLLM-Phone-LLM-Hoster
cd PLLM-Phone-LLM-Hoster

# Add upstream remote
git remote add upstream https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster

# Initialize submodules (for llama.cpp)
git submodule update --init --recursive

# Build debug APK
./gradlew assembleDebug
```

### Running Tests

```bash
# Unit tests
./gradlew test

# Instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest

# All tests
./gradlew check
```

## Coding Standards

### Kotlin

- Follow [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use [ktlint](https://github.com/pinterest/ktlint) for formatting
- Enable `kotlin.code.style=official` in gradle.properties

### Compose UI

- Use Material 3 components
- Follow [Compose Guidelines](https://developer.android.com/jetpack/compose/guidelines)
- Prefer stateless composables
- Use `remember` and `derivedStateOf` appropriately

### Architecture

- **Clean Architecture** — Separate layers (data, domain, presentation)
- **MVVM** — ViewModels for UI state
- **Repository Pattern** — Abstract data sources
- **Dependency Injection** — Hilt for DI
- **Coroutines & Flow** — Async programming

### Native (C++)

- C++17 standard
- Follow [Google C++ Style Guide](https://google.github.io/styleguide/cppguide.html)
- Minimize JNI surface area
- Proper memory management (no leaks)

### Git Commits

Follow [Conventional Commits](https://www.conventionalcommits.org/):

```
<type>[optional scope]: <description>

[optional body]

[optional footer(s)]
```

Types:
- `feat` — New feature
- `fix` — Bug fix
- `docs` — Documentation
- `style` — Formatting
- `refactor` — Code restructuring
- `perf` — Performance
- `test` — Tests
- `chore` — Maintenance

Examples:
```
feat(models): add Hugging Face model search
fix(inference): resolve memory leak in token streaming
docs(readme): update installation instructions
refactor(server): extract API routes to separate module
```

## Project Structure

```
PLLM/
├── app/                    # Main app module
├── core/                   # Shared core libraries
│   ├── common/             # Base types, Result, models
│   ├── designsystem/       # Theme, components, icons
│   ├── database/           # Room, DataStore, repositories
│   ├── network/            # HTTP client, serialization
│   ├── security/           # Auth, crypto, keystore
│   ├── device/             # Hardware detection
│   └── monitoring/         # Metrics, logging
├── feature/                # Feature modules
│   ├── dashboard/
│   ├── models/
│   ├── studio/
│   ├── server/
│   ├── connections/
│   ├── performance/
│   ├── automations/
│   └── settings/
├── inference/              # Inference engine
│   ├── api/                # Interface
│   ├── llama/              # llama.cpp wrapper
│   └── native/             # JNI, C++ bridge
├── server/                 # API server
│   ├── api/                # OpenAI-compatible routes
│   └── runtime/            # Ktor server, foreground service
├── modelmanager/           # Model downloads, imports
└── data/                   # Data layer
```

## Testing Guidelines

### Unit Tests
- Test business logic in isolation
- Use MockK for mocking
- Target >80% coverage for critical paths

### Integration Tests
- Test database operations
- Test API client/server communication
- Test model loading/unloading

### UI Tests
- Test critical user flows
- Use Compose Testing APIs
- Test on multiple screen sizes

### Device Testing
- Test on physical devices when possible
- Verify foldable layouts
- Test thermal behavior
- Test background service lifecycle

## Documentation

- Update README for user-facing changes
- Document public APIs with KDoc
- Update architecture docs for structural changes
- Add comments for complex logic

## Review Process

1. **Automated checks** — CI runs tests, lint, build
2. **Code review** — At least one maintainer approval
3. **Testing** — Verified on device/emulator
4. **Merge** — Squash and merge to main

## Release Process

1. Version bump in `gradle.properties`
2. Update `CHANGELOG.md`
3. Create release branch
4. Final testing
5. Tag and push
6. GitHub Release with APK/AAB

## Questions?

- Open a [Discussion](https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/discussions)
- Check existing [Issues](https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster/issues)
- Review [Architecture Docs](docs/ARCHITECTURE.md)

---

Thank you for contributing to PLLM! 🚀