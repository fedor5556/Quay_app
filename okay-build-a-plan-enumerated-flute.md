# Design Plan — "No-Account SSH Client" for Android

## Context

The "App research" pipeline (4 rounds, 186 mined Play-Store complaint clusters) surfaced this as the **#1 idea (rubric 75, PROMISING)** and the best strategic fit for a solo dev: it lives in the IT/privacy niche the builder knows, has daily-use retention, a proven one-time-purchase model, and free organic distribution in self-hosted communities.

**The gap (from real 1–3★ reviews of Termius/JuiceSSH/ConnectBot):**
- Termius went SaaS — *"I need an account to reach my own SSH devices? Instant uninstall."* Its terminal also mangles copy/paste, autocorrect, and tmux scrolling, and drops connections moving between Wi-Fi/5G.
- JuiceSSH is effectively abandoned (changelog ends Jan 2021); its host/key sync was a paid plugin.
- ConnectBot is the no-account FOSS option but has a dated UI and **no SFTP GUI and no sync**.
- Termux is a Linux environment, not a managed SSH client; its Play Store build is deprecated.

**Intended outcome:** a modern, polished, **no-account, local-first** SSH/SFTP client where credentials live on-device in hardware-backed storage, "sync" is a free encrypted file you move yourself, and the terminal actually works. Trust + UX are the moat; the core is commoditized, so execution quality is everything.

**Decisions locked with the user:**
- **Model:** Open-core + one-time Pro unlock (~$5–10). Free = SSH/SFTP, key mgmt, snippets, local vault. Pro = BYO-cloud sync, port forwarding, custom themes, extra key types.
- **Sync (v1):** Local-only + passphrase-encrypted vault export/import. BYO-cloud E2E deferred to v1.x.
- **Platform:** Android-only for v1. **Future: desktop companion** (Compose Multiplatform/Tauri) sharing the vault format — noted, not in v1.

---

## Product thesis & positioning

> **"Your servers, your keys, your device. No account, ever."**

A trustworthy daily-driver SSH client that never phones home, stores keys in the phone's secure hardware, and gives the no-frills crowd the polish that only the SaaS apps currently offer — without the SaaS.

Three guarantees made visible in-app and in store copy:
1. **No account, ever** — no email, no sign-up, works fully offline on first launch.
2. **Keys never leave your device** — hardware-backed storage; the only network traffic is to *your* SSH servers (no telemetry by default).
3. **You own your data** — open-source core + a portable, you-hold-the-passphrase encrypted vault file.

---

## Design improvements over competitors (the explicit "better than others" list)

| Area | Termius | JuiceSSH | ConnectBot | Termux | **This app's improvement** |
|---|---|---|---|---|---|
| Account required | **Yes (SaaS)** | Optional | No | No | **No account ever**; offline first-run |
| Host/key sync | Cloud-only, paid | Paid plugin (dead) | **None** | None | **Free** local encrypted export/import (v1); BYO-cloud E2E (Pro, v1.x) |
| Key storage | Cloud vault | App storage | App storage | Files | **Hardware-backed (Keystore/StrongBox) + biometric unlock**; optional non-exportable keys |
| Terminal copy/paste | Buggy (mangles) | OK | Basic | Good | **Block-select, IME-safe, no autocorrect mangling** |
| tmux/mosh scroll | Broken | n/a | Basic | Good | **Correct scrollback under tmux**; keepalive + auto-reconnect across network changes |
| SFTP file browser | Yes (Pro-ish) | Basic | **None** | CLI only | **First-class SFTP GUI** (browse, up/down, edit-in-place) |
| Mobile typing | OK | OK | Weak | Good | **Programmer key row** (Esc/Tab/Ctrl/Alt/arrows/pipe), gesture shortcuts |
| Pricing | Subscription | One-time (stale) | Free | Free | **One-time Pro unlock**, no subscription, no AI upsell |
| Maintenance/modernity | Active | **Abandoned** | Slow | Active | Modern Kotlin/Compose, Android 14+, ed25519-first |
| Trust | Closed SaaS | Closed | Open | Open | **Open core + no telemetry + portable vault** |

Items to **match (not lose)** vs ConnectBot: port forwarding and agent forwarding exist there for free. Plan keeps **basic local port-forward in Free**, advanced (remote/dynamic SOCKS) + agent forwarding in Pro — flagged as a competitive-parity decision to revisit if it draws criticism.

---

## Technical design

### Stack
- **Language/UI:** Kotlin + Jetpack Compose, Material 3. Min SDK 26 (target 34+).
- **SSH/SFTP:** [sshj](https://github.com/hierynomus/sshj) (Apache-2.0, maintained) — SSH2, SFTP, port forwarding, agent, ed25519/ECDSA/RSA. (Avoid dead original JSch; MINA SSHD is server-heavy.)
- **Terminal core:** vendor the **Apache-2.0** "Terminal Emulator for Android" VT/ANSI parser and render it in a fresh Compose view. **Do NOT use Termux/ConnectBot terminal code** — both are GPL/contested ([issue](https://github.com/termux/termux-app/issues/4257)); GPL would be viral across the APK and prevent keeping Pro features closed. This keeps the whole terminal subsystem permissively licensed.
- **Crypto/vault:** SQLCipher (or Room + field encryption) for the local DB; AES-GCM with an Argon2id-derived key for the export file (consider `age` format); no homegrown crypto.
- **Secure key storage:** [Android Keystore + StrongBox + BiometricPrompt](https://developer.android.com/privacy-and-security/keystore). Vault master key wrapped in hardware; in-app-generated keys can be hardware-backed/non-exportable (with a documented tradeoff vs portability).

### Module layout (new standalone repo — not the research project)
```
:app                 Compose navigation, theme, DI wiring
:core-model          Host, Identity, Snippet, KnownHost, Settings entities
:core-ssh            sshj wrapper: session lifecycle, SFTP, port-forward, keepalive/reconnect
:core-terminal       Apache-2.0 emulator core + Compose TerminalView + key-row accessory
:core-vault          encrypted DB, Keystore/StrongBox, biometric, export/import (Argon2id+AES-GCM)
:feature-hosts       host list, add/edit, quick-connect, jump hosts
:feature-terminal    session tabs, terminal screen, paste/scroll/IME handling
:feature-sftp        SFTP browser, transfers, in-place edit
:feature-keys        key generation/import, known_hosts management
:feature-settings    appearance, security (biometric timeout), export/import, "no account" page
(:sync-cloud         Pro, v1.x — BYO-cloud E2E)
```

### Data model (vault)
`Host(alias, hostname, port, identityRef, jumpHostRef?, portForwards[], knownHostKey?)` · `Identity(type=key|password|agent, keyRef?, hardwareBacked:Bool)` · `Snippet(name, command)` · `KnownHost(host, keyType, fingerprint)` · `Settings`.

### Key UX flows
- **First run:** straight to "Add host" → connect. No signup screen. A one-tap "No account needed — here's why" card.
- **Terminal:** tabs for multiple sessions; programmer key row; block-select copy; paste that respects bracketed-paste; pinch-to-zoom font; reconnect banner on network drop.
- **SFTP:** dual-pane-ish browser, swipe to upload/download, open-in-editor for text files, write-back over SFTP.
- **Keys:** generate ed25519 in seconds; show public key + copy/QR; import existing; choose hardware-backed (non-exportable) vs portable.
- **Security:** biometric/credential lock with configurable timeout; known-host change = blocking warning.
- **Export/Import:** "Back up vault" → passphrase → encrypted file (share/save); "Restore" on another device → passphrase → merge. (QR for a single identity.)

---

## v1 scope vs later

**v1 (MVP):** no-account onboarding; host management + quick connect; SSH shell with solid terminal (key row, copy/paste, tmux-safe scroll, reconnect); ed25519/RSA/ECDSA key gen + import; password + key + jump-host auth; known-hosts pinning; SFTP browser + transfers; snippets; biometric-locked hardware-backed vault; **encrypted export/import**; basic local port-forward (parity with ConnectBot); light/dark themes.

**v1.x / Pro:** BYO-cloud E2E sync (Drive/Dropbox/WebDAV, app holds no key); advanced port forwarding (remote, dynamic SOCKS) + agent forwarding; custom themes/fonts; extra key types/hardware keys; mosh (stretch).

**Future (noted):** **desktop companion** (Compose Multiplatform or Tauri) sharing the vault export format for true cross-device use; reproducible builds.

---

## Verification (how to test end-to-end)

1. **Test server:** run `docker run -d -p 2222:2222 linuxserver/openssh-server` (or local OpenSSH) for the emulator/device to target.
2. **Connection matrix:** password auth; ed25519 key auth; jump-host; known-host pin + change-detection warning; multiple concurrent sessions.
3. **Terminal fidelity:** run `tmux`, `vim`, `htop`, `less` — verify rendering, scrollback under tmux, resize, colors; verify copy/paste round-trip and that IME autocorrect does not corrupt input; verify key-row keys.
4. **Reconnect:** toggle Wi-Fi↔mobile mid-session → session resumes/reconnects without losing the tab.
5. **SFTP:** browse, upload, download, edit-in-place + write-back; large-file transfer.
6. **Security:** confirm `KeyInfo.isInsideSecureHardware` for generated keys where supported; biometric lock/timeout; **network inspection shows zero outbound traffic except to the SSH host** (no telemetry).
7. **Vault portability:** export on device A → import on device B → hosts/keys usable; wrong passphrase fails cleanly.
8. **Automated:** unit tests for vault crypto export/import round-trip, Argon2id KDF, and known_hosts logic; instrumented tests for Keystore/biometric.

---

## Risks & mitigations

- **Terminal emulation fidelity** (the hardest part and the key differentiator): reuse the battle-tested Apache-2.0 emulator core; heavy manual testing with tmux/vim/htop; treat copy/paste + scrollback as acceptance-blocking.
- **Licensing (GPL viral):** never link Termux/ConnectBot terminal code; keep terminal + Pro modules permissively licensed and cleanly separated.
- **Security correctness (it's a credential app):** hardware-backed storage, conservative vetted crypto, **third-party security audit before charging**, no homegrown crypto.
- **Hardware non-exportable keys vs "move your keys":** offer both key modes; document the tradeoff in the key-gen flow.
- **Commoditized market / low defensibility:** compete on trust + polish + the no-account promise; ship fast; cultivate community (F-Droid + Play, r/selfhosted launch, SEO "android ssh client no account").
- **Pro feature-gating backlash (port forwarding free in ConnectBot):** keep basic local port-forward free; revisit gating if criticized.

---

## Implementation roadmap (for the building session)

Build in vertical, independently-runnable milestones. Each ends with the matching acceptance check from **Verification**.

0. **Bootstrap** — Create a **new standalone Git repo** (name TBD, e.g. `nosshd`/`keyless`) — **NOT** inside the research folder. Android Studio project: Kotlin + Jetpack Compose, Material 3, Gradle version catalogs, minSdk 26 / target 34+. Scaffold the empty modules from **Module layout**. License the repo (core: Apache-2.0 or GPL-compatible-but-keep-Pro-separable).
1. **M1 — Connect & type:** `:core-ssh` (sshj) + `:core-terminal` (vendored Apache-2.0 emulator core + fresh Compose `TerminalView`) + minimal `:feature-terminal`. Hardcode one host, get an interactive shell. *Acceptance:* terminal-fidelity tests (tmux/vim/htop, scrollback, colors, copy/paste, IME-safe input).
2. **M2 — Vault & hosts:** `:core-vault` (SQLCipher + Keystore/StrongBox + BiometricPrompt) + `:core-model` + `:feature-hosts` + `:feature-keys`. Add/edit/connect hosts; ed25519 gen + import; known-hosts pinning + change warning. *Acceptance:* connection matrix + biometric lock + `isInsideSecureHardware`.
3. **M3 — SFTP, snippets, mobile UX, resilience:** `:feature-sftp` (browse/transfer/edit-in-place), snippets, programmer key row, keepalive + auto-reconnect across network changes, basic local port-forward. *Acceptance:* SFTP + reconnect tests.
4. **M4 — Portability & polish:** encrypted vault export/import (Argon2id + AES-GCM / `age`), `:feature-settings`, "no account — here's why" page, themes, onboarding. *Acceptance:* vault export→import on a 2nd device; **network inspection shows zero outbound traffic except to the SSH host**.
5. **Pre-launch:** automated tests (vault crypto round-trip, KDF, known_hosts), F-Droid + Play metadata, third-party security review **before** charging. Then Pro/v1.x (`:sync-cloud` BYO-cloud E2E, advanced forwarding, themes, mosh).

## Handoff notes (read first, do not re-litigate)

- This is a **brand-new standalone repo**, separate from the research pipeline at `C:\Users\Admin\Documents\GEMINI_PROJECTS\App research` (that folder is only the idea-mining tool — do not build the app there).
- **Locked decisions:** open-core + **one-time** Pro (no subscription); **v1 sync = local-only encrypted export/import** (BYO-cloud E2E is v1.x); **Android-only v1** (desktop companion is future).
- **Non-negotiables / trust moat:** no account, ever; no telemetry by default; only network traffic is to the user's own SSH servers; private keys in hardware-backed storage.
- **Licensing guardrail:** SSH = sshj (Apache-2.0); terminal core must be **Apache-2.0 or self-built — never Termux/ConnectBot GPL terminal code** (would force the whole APK to GPL and block closed Pro features). Keep `:core-terminal` and Pro modules cleanly separable.
- **Hardest part = terminal fidelity.** Treat copy/paste + tmux scrollback as acceptance-blocking; it's the main thing competitors get wrong and the core differentiator.
