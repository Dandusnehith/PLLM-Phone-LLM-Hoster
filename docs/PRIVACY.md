# PLLM Privacy Policy

**Effective Date**: 2026-12-31
**Version**: 1.0
**Last Updated**: 2026-12-31

---

## Overview

PLLM (Phone LLM Hoster) is designed with **privacy by default**. This policy explains what data we collect, how we use it, and your rights.

**TL;DR**: PLLM runs entirely on your device. We don't collect your chats, models, or usage data unless you explicitly opt in.

---

## Data We Collect

### Data You Provide

| Data | Purpose | Storage |
|------|---------|---------|
| Model files (GGUF) | Run inference | App-private storage |
| Chat messages | Conversation history | Room database (local) |
| Server config | API server settings | DataStore (local) |
| Settings/preferences | App behavior | DataStore (local) |
| API keys | Authentication | Android Keystore |

### Data We Generate

| Data | Purpose | Retention |
|------|---------|-----------|
| Inference logs | Debugging | Session only |
| Performance metrics | Monitoring | 30 days (configurable) |
| Download history | Model management | Until deleted |
| Activity log | Audit trail | 90 days |

### Data We DON'T Collect

❌ **No chat content sent to us**  
❌ **No model files uploaded**  
❌ **No usage analytics** (unless opted in)  
❌ **No crash reports** (unless opted in)  
❌ **No device identifiers**  
❌ **No location data**  
❌ **No contacts, messages, or media**  

---

## How We Use Data

### Local Processing Only

All inference happens **on your device**:
- Model loading → RAM
- Token generation → CPU/GPU/NPU
- Chat storage → Local database
- API server → Local network only

### Optional Features (Opt-In)

| Feature | Data Shared | Purpose |
|---------|-------------|---------|
| Crash reporting | Stack traces, device info | Bug fixes |
| Usage analytics | Feature usage, performance | Product improvement |
| Model recommendations | Hardware specs (anonymized) | Better suggestions |

**Default**: All opt-in features are **DISABLED**.

---

## Network Communication

### Local Network Only (Default)

- Server binds to **127.0.0.1** (localhost)
- No internet access required for inference
- LAN access **requires explicit enable** in Settings

### External Connections (Opt-In/Required)

| Connection | Purpose | Data Sent |
|------------|---------|-----------|
| Hugging Face API | Model search/download | Search query, model metadata |
| Model file download | GGUF file | None (download only) |
| GitHub API | Updates (optional) | Version check only |

**No chat data ever leaves your device.**

---

## Your Rights

### Access & Control

- **View all data**: Settings → Storage → View Data
- **Delete chats**: Long-press conversation → Delete
- **Delete models**: Models screen → Delete
- **Clear cache**: Settings → Storage → Clear Cache
- **Reset app**: Settings → Advanced → Reset All Settings
- **Uninstall**: Removes all app data

### Data Portability

- **Export chats**: JSON/Markdown (planned)
- **Export settings**: JSON (planned)
- **Model files**: Standard GGUF format

### Opt-Out

All optional features can be disabled:
- Settings → Privacy → Analytics: **OFF**
- Settings → Privacy → Crash Reporting: **OFF**
- Settings → Server → LAN Access: **OFF**

---

## Children's Privacy

PLLM is not directed at children under 13. We do not knowingly collect data from children. If you believe a child has provided data, contact us for deletion.

---

## Third-Party Services

### Used (with consent)

| Service | Purpose | Data Shared |
|---------|---------|-------------|
| Hugging Face | Model hosting | Search terms, model IDs |
| GitHub | Code hosting | None (code only) |

### Not Used

❌ Google Analytics  
❌ Firebase Analytics  
❌ Facebook SDK  
❌ Crashlytics (unless opted in)  
❌ Any advertising SDKs  

---

## Data Retention

| Data Type | Retention | Deletion |
|-----------|-----------|----------|
| Chat history | Until deleted | User-initiated |
| Model files | Until deleted | User-initiated |
| Download history | 90 days | Auto-cleanup |
| Performance metrics | 30 days | Auto-cleanup |
| Activity log | 90 days | Auto-cleanup |
| Crash reports | 30 days (opt-in) | Auto-cleanup |
| Settings | Until changed | Persistent |

---

## Security Measures

- **Encryption at rest**: Android file-based encryption
- **Encryption in transit**: TLS for external APIs
- **API keys**: Android Keystore (hardware-backed)
- **No root access** required
- **Scoped Storage** for model files
- **No debug logs** in release builds

---

## International Transfers

No data is transferred internationally by PLLM. If you use external services (Hugging Face, GitHub), their privacy policies apply to data you send them.

---

## Changes to This Policy

We may update this policy. Changes will be:
- Notified in-app (Settings → About → Privacy Policy)
- Posted on GitHub repository
- Effective 30 days after notice

---

## Contact

**Privacy Officer**: privacy@ds-dex-dev.local  
**GitHub**: https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster  
**Repository**: https://github.com/dsdexdev/PLLM-Phone-LLM-Hoster

---

## Summary

| Principle | Implementation |
|-----------|----------------|
| **Local-first** | All inference on-device |
| **Opt-in** | Analytics, crash reports, LAN disabled by default |
| **Minimal collection** | Only what's needed for features |
| **User control** | Delete, export, reset anytime |
| **Transparency** | Open source, auditable |

---

*This policy is part of the PLLM open-source project. The source code is the ultimate specification of data handling behavior.*