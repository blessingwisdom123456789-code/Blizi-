# BLIZI Agent — Android AI agent platform (new build)

New project, built from scratch. Milestone 1: the spine.

**Version:** `0.1.0-milestone1` · **Package:** `com.bliziagent`

---

## What milestone 1 proves

The single most important thing, and nothing else: **a message typed into BLIZI reaches a real AI model and a real reply comes back.** Every later engine builds on this spine.

Everything not yet built is listed honestly in the capability registry and shown in the app, so BLIZI never claims a capability she does not have.

---

## Module layout

| Module | Purpose |
|---|---|
| `:core` | Domain (Plan/Step/RiskClass), capability registry, engine contracts. Pure Kotlin, no Android UI. |
| `:ai` | `ModelProvider` abstraction + one Anthropic-compatible implementation serving both DeepSeek and Ollama. |
| `:data` | Room memory store (messages, memories, task checkpoints) and encrypted key storage. |
| `:app` | Jetpack Compose UI, manual DI container, ViewModel. |

Dependency direction is strictly inward: `app → data/ai → core`. `core` depends on nothing.

---

## Why one provider implementation serves two backends

DeepSeek (`https://api.deepseek.com/anthropic`) and a local Ollama server (`http://127.0.0.1:11434`) both speak the Anthropic Messages API:

```
POST /v1/messages
headers: anthropic-version: 2023-06-01, x-api-key: <key or "ollama">
```

So switching between cloud and offline is a base-URL change, not a code change. A third vendor needs one factory in `Providers.kt` and nothing above it changes.

---

## Build

There is **no JDK, Gradle or Android SDK on the phone**, and installing them is not practical (Android SDK needs ~5–7 GB against ~6 GB free, plus glibc via proot, and Gradle would thrash a 2 GB RAM budget).

**The build runs on GitHub Actions.** `.github/workflows/build-apk.yml`:

1. installs Android SDK 35 + build-tools 35.0.0
2. runs `gradle testDebugUnitTest`
3. runs `gradle assembleDebug`
4. uploads `app-debug.apk` as an artifact

Triggers on push to `main`, or manually via **Actions → Build BLIZI APK → Run workflow**.

### Local build (only on a real machine)

```bash
gradle assembleDebug          # needs JDK 17 + Android SDK 35
gradle testDebugUnitTest
```

---

## Configuration

No keys are ever stored in source. The DeepSeek key is entered in-app and written to `EncryptedSharedPreferences` (AES-256-GCM, hardware-backed master key from the Android Keystore). It is excluded from cloud backup and device transfer in `data_extraction_rules.xml`.

Offline mode needs no key: run Ollama separately in Termux and the app talks to `127.0.0.1:11434`.

---

## Capability status vocabulary

Every capability carries one of these, and only `AVAILABLE` may be presented as something BLIZI can do.

| Status | Meaning |
|---|---|
| `AVAILABLE` | Implemented and verified working on this device |
| `TESTED` | Verified by automated test |
| `UNTESTED` | Implemented, never exercised |
| `EXPERIMENTAL` | Works sometimes; expected to break |
| `PERMISSION_REQUIRED` | Ready, needs a user grant |
| `UNAVAILABLE` | This device/Android build cannot support it |
| `BLOCKED` | Platform or policy forbids it; no override |
| `FAILED` | Was working, currently broken |
| `PLANNED` | Designed, not built |

Honest entries already in the registry include `system.cpu` (**BLOCKED** — Android hides `/proc/stat`, so device-wide CPU cannot be measured), `secure.apps` (**BLOCKED** — banking apps blank screenshots), `key.inject` (**BLOCKED** — needs root), and `crossapp.drive` (**EXPERIMENTAL** — driving ChatGPT/Claude/Manus apps breaks when they update).

---

## Balanced autonomy

Expressed in code, not prose:

| Class | Behaviour |
|---|---|
| `SAFE` | Acts without asking (open app, read screen, search) |
| `CONFIRM` | Approval card every single time; approval never carries over |
| `BLOCKED` | Refused with an explanation; user consent cannot exceed Android's boundaries |

---

## Feature status — milestone 1

| Feature | Status |
|---|---|
| Modular Gradle project (4 modules) | **Implemented** |
| Compose chat UI | **Implemented**, not yet rendered on device |
| `ModelProvider` abstraction + DeepSeek/Ollama | **Implemented**, no live request yet |
| Capability registry with honest statuses | **Implemented** + **unit tested** |
| Room memory foundation | **Implemented**, not yet exercised |
| Encrypted key storage | **Implemented**, not yet exercised |
| Risk-class policy | **Implemented** + **unit tested** |
| CI APK build | **Configured**, never run for this project |
| Phone control / accessibility | **Not built** (phase 5+) |
| Cross-app orchestration | **Not built** (phase 8, experimental) |
| Voice, avatar, dashboard, evolution | **Not built** |

---

## Known limitations of the build agent

Documented because the project rule requires it:

- No JDK/Gradle/SDK access on the device, so **no local compile or test run is possible** — build correctness is proven only by CI.
- Cannot type into Termux (Android blocks input injection), so the user must run terminal commands.
- Cannot read Termux's private data (SELinux).
- Cannot push to GitHub without a user-supplied token.
- No paid AI inference has been run, so the DeepSeek path is verified only up to the endpoint responding with a correct auth error.


---

## Separation from the old BLIZI app

This is a **new application**, not an update of the previous one.

| | Old BLIZI (untouched) | New BLIZI Agent (this repo) |
|---|---|---|
| Application ID | `com.blizi.ai` | **`com.bliziagent`** |
| Stack | Capacitor + web frontend | Native Kotlin + Compose |
| Source | `blessingwisdom123456789-code/blizi` | new repo (to be created) |
| Local dir | workspace/blizi, workspace/build-package | workspace/blizi-v1 |
| Status | frozen, preserved | active development |

The old project's directories have not been modified. Do not point CI, Gradle or
any build at the old repository, and never present the old APK as this app.
