# Quay

> **Your servers, your keys, your device. No account, ever.**

A modern, local-first SSH/SFTP client for Android. No account, no telemetry —
the only network traffic Quay makes is to *your* SSH servers. Private keys live
in hardware-backed storage, and "sync" is a portable, passphrase-encrypted vault
file you move yourself.

This is a standalone app, separate from the idea-mining research pipeline it
came out of.

## Status

| Milestone | Scope | State |
|---|---|---|
| **M0 — Bootstrap** | Kotlin/Compose multi-module Gradle project, Material 3 | ✅ done |
| **M1 — Connect & type** | sshj transport + vendored Apache-2.0 VT/ANSI emulator + interactive shell + programmer key row | ✅ code complete, builds to APK |
| M2 — Vault & hosts | SQLCipher + Keystore/StrongBox + biometric, host list, key gen/import, known-hosts pinning | ⏳ planned |
| M3 — SFTP, snippets, resilience | SFTP browser, keepalive + reconnect, local port-forward | ⏳ planned |
| M4 — Portability & polish | encrypted vault export/import, settings, themes, onboarding | ⏳ planned |

## Non-negotiables (the trust moat)

- **No account, ever.** No email, no sign-up; fully offline on first launch.
- **No telemetry by default.** No analytics/crash SDKs are present. The app
  requests only `INTERNET` + `ACCESS_NETWORK_STATE`; backups/device-transfer are
  disabled (see `app/src/main/res/xml/data_extraction_rules.xml`).
- **Keys never leave the device** (hardware-backed storage — M2).
- **Permissive licensing.** SSH via [sshj](https://github.com/hierynomus/sshj)
  (Apache-2.0); terminal core is Apache-2.0 (vendored from jackpal's Android
  Terminal Emulator) — **never** GPL Termux/ConnectBot terminal code. See
  `NOTICE` and `core-terminal/NOTICE`.
- **One-time Pro unlock**, no subscription.

## Architecture

Multi-module (see `settings.gradle.kts`):

```
:app                Compose nav, theme, DI wiring, MainActivity
:core-model         entities (M2)
:core-ssh           sshj wrapper: connect/auth/host-key, PTY shell, resize
:core-terminal      vendored Apache-2.0 VT/ANSI emulator + Compose TerminalView + key controller
:core-vault         encrypted DB + Keystore/StrongBox + biometric (M2)
:feature-hosts      host list / add-edit (M2)
:feature-terminal   terminal screen, ViewModel, programmer key row (M1)
:feature-sftp       SFTP browser (M3)
:feature-keys       key gen/import, known_hosts (M2)
:feature-settings   appearance, security, export/import (M4)
```

## Toolchain

- JDK 21 (Android Studio JBR), Android Gradle Plugin 8.9.1, Gradle 8.13
- Kotlin 2.1.10, Jetpack Compose (BOM 2025.01.01), Material 3
- `compileSdk`/`targetSdk` 36, `minSdk` 26, `applicationId` `app.quay.client`

## Build

```bash
# from the repo root
./gradlew :app:assembleDebug
# APK -> app/build/outputs/apk/debug/app-debug.apk
```

`local.properties` must point at your Android SDK (`sdk.dir=...`); it is
git-ignored.

## Run the M1 demo terminal

The M1 build connects to one hardcoded host (`app/.../DemoHost.kt`):
`quay@10.0.2.2:2222` (`10.0.2.2` is the host machine as seen from the Android
emulator). Bring up a throwaway SSH server on your PC:

```bash
docker run -d --name quay-sshd -p 2222:2222 \
  -e USER_NAME=quay -e USER_PASSWORD=quay -e PASSWORD_ACCESS=true \
  -e SUDO_ACCESS=true linuxserver/openssh-server
```

Then install and launch on an emulator/device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n app.quay.client.debug/app.quay.client.MainActivity
```

Tap **Open demo terminal**. Acceptance checks (per the design plan): run `tmux`,
`vim`, `htop`, `less`; verify colors, scrollback under tmux, resize, copy/paste
round-trip, IME-safe input, and the programmer key-row keys.

## License

Apache-2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
