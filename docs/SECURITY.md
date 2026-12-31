# PLLM Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | ✅        |
| < 1.0   | ❌        |

## Reporting a Vulnerability

If you discover a security vulnerability in PLLM, please report it responsibly:

1. **Email**: security@ds-dex-dev.local (replace with actual email)
2. **Subject**: `[SECURITY] PLLM Vulnerability Report`
3. **Include**:
   - Description of the vulnerability
   - Steps to reproduce
   - Potential impact
   - Suggested fix (if any)

We aim to acknowledge reports within 48 hours and provide a fix timeline within 7 days.

## Security Model

### Default-Local Architecture

PLLM is designed with a **default-local, opt-in network** security model:

1. **Server binds to 127.0.0.1** by default (loopback only)
2. **LAN access requires explicit user action** in Settings → Server
3. **No automatic port forwarding** or UPnP
4. **No public internet exposure** by default

### Authentication

- **API Key required** for all requests (Bearer token in Authorization header)
- **Generated on first run** using cryptographically secure random
- **Rotatable** via Settings → Server → Regenerate API Key
- **Stored in Android Keystore** (hardware-backed when available)
- **Never logged** or included in error responses

### Network Security

```xml
<!-- network_security_config.xml -->
<domain-config cleartextTrafficPermitted="true">
    <domain includeSubdomains="true">127.0.0.1</domain>
    <domain includeSubdomains="true">localhost</domain>
    <domain includeSubdomains="true">10.0.2.2</domain>
    <domain includeSubdomains="true">192.168.0.0/16</domain>
    <domain includeSubdomains="true">172.16.0.0/12</domain>
    <domain includeSubdomains="true">10.0.0.0/8</domain>
</domain-config>
```

- **Cleartext only on private networks** (RFC 1918)
- **TLS required for external domains** (Hugging Face, GitHub)
- **Certificate pinning** for external APIs (planned)

### Data Protection

| Data Type | Protection |
|-----------|------------|
| API Keys | Android Keystore (hardware-backed) |
| Model Files | App-private storage (Scoped Storage) |
| Chat History | Room database (app-private) |
| Server Logs | In-memory only, not persisted |
| Settings | DataStore (encrypted) |
| Downloads | App-private downloads folder |

### Input Validation

- **Request size limit**: 10 MB (configurable)
- **JSON schema validation** on all endpoints
- **Prompt length limits** enforced by context window
- **Sanitization** of user input in chat messages
- **Rate limiting**: 60 req/min default (configurable)

### Threat Model

| Threat | Mitigation |
|--------|------------|
| Unauthorized API access | API key required, opt-in LAN |
| Model theft | App-private storage, no export |
| Prompt injection | Context isolation, no system prompt override |
| DoS via large requests | Request size limits, rate limiting |
| Network sniffing | LAN only, no internet exposure by default |
| Keystore extraction | Hardware-backed Keystore (when available) |

### Client Security

When connecting from external clients (PC, other devices):

1. **Verify server fingerprint** on first connection
2. **Use HTTPS** when available (planned: self-signed cert support)
3. **Rotate API keys** periodically
4. **Monitor active connections** in PLLM Server screen
5. **Revoke access** by regenerating API key

### Model Security

- **GGUF format validation** on load (magic bytes, version)
- **SHA-256 verification** of downloaded models
- **No execution of embedded code** in models
- **Memory isolation** per model (single model at a time)
- **No model execution in background** without user action

### Server Hardening

- **Foreground service** with explicit notification
- **Wake lock** only during active inference
- **Wake lock released** on server stop
- **No persistent background threads** when idle
- **Request timeouts** enforced (120s default)
- **Concurrent request limits** (2 default, max 4)

### Android Permissions

| Permission | Purpose | Required |
|------------|---------|----------|
| INTERNET | Model downloads, LAN server | ✅ |
| ACCESS_NETWORK_STATE | LAN URL discovery | ✅ |
| ACCESS_WIFI_STATE | LAN IP detection | ✅ |
| WAKE_LOCK | Background inference | ✅ |
| FOREGROUND_SERVICE | Server lifecycle | ✅ |
| FOREGROUND_SERVICE_DATA_SYNC | Server data sync | ✅ |
| POST_NOTIFICATIONS | Server status | ✅ (API 33+) |

### Privacy by Design

- **No mandatory analytics**
- **No mandatory crash reporting**
- **No user tracking**
- **No telemetry without consent**
- **Local-only execution** by default
- **No cloud sync** of models or chats

### Secure Development Practices

- **Dependencies pinned** to specific versions
- **Gradle dependency verification** (planned)
- **ProGuard obfuscation** for release builds
- **No debug logs** with sensitive data in release
- **Secrets never committed** (enforced by CI)

### Incident Response

1. **Detect**: Monitor GitHub Security Advisories, dependency updates
2. **Assess**: CVSS scoring, exploitability
3. **Contain**: Release hotfix if critical
4. **Recover**: Patch, test, release
5. **Post-incident**: Document, improve processes

### Compliance

- **GDPR**: No personal data collected by default
- **CCPA**: No sale of data (no data collected)
- **Android Security Best Practices**: Followed

---

## Security Contacts

- **Primary**: security@ds-dex-dev.local
- **Backup**: opensource@ds-dex-dev.local

---

*Last updated: 2026-12-31*
*Version: 1.0.0*