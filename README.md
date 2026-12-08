<p align="center">
  <img src="docs/banner.png" alt="OpenCode Mobile">
</p>

<h1 align="center">OpenCode Mobile</h1>

<p align="center">
  <strong>Native Android client &amp; local runtime for <a href="https://opencode.ai">OpenCode</a> — redesigned with a sleek Obsidian &amp; Indigo UI, zero Ubuntu rootfs, and full slash command support.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8%2B%20arm64-34D399?style=for-the-badge" alt="Android 8+ arm64">
  <img src="https://img.shields.io/badge/Runtime-100%25%20Native-818CF8?style=for-the-badge" alt="100% Native Runtime">
  <img src="https://img.shields.io/badge/UI-Obsidian%20%2F%20Indigo-0D0F14?style=for-the-badge" alt="Obsidian UI">
</p>

<p align="center">
  <img src="docs/screenshots/home.jpg" width="23%" alt="Home">
  <img src="docs/screenshots/drawer.jpg" width="23%" alt="Navigation Drawer">
  <img src="docs/screenshots/providers.jpg" width="23%" alt="Providers">
  <img src="docs/screenshots/skills.jpg" width="23%" alt="Slash Commands">
</p>

---

## What's New in the Redesign

### Modern Obsidian / Indigo UI
- **Clean, high-contrast palette:** Deep obsidian surfaces (`#0D0F14`, `#151922`, `#1E2432`) with crisp indigo accents (`#818CF8`) and a clean light theme (`#F8FAFC`), plus optional Material You Dynamic Color on Android 12+.
- **Focused Navigation Drawer:** Quick 2×2 grid for **Projects**, **Providers**, **9Router**, and **Settings**, active model subtitle, pinned & recent chats, and a full-width **New chat** button.
- **Zero Bloat Settings:** Dropped unused menus (Mascot/CeloAgents, Billing, Usage clutter, Phone Tools, GitHub, Scheduled, Artifacts) so every screen is fast and straight to the point.

### Full OpenCode `/` Slash Commands & Context Compaction
- **`/compact` (and session menu → Compact context):** Properly sends `providerID` and `modelID` to `/api/session/:id/compact` (with `/session/:id/summarize` fallback), shows live toast feedback, and reloads the compacted session.
- **Built-in OpenCode commands:** `/compact`, `/new`, `/clear`, `/undo`, `/fork`, `/diff`, `/rename`, `/models`, `/providers`, `/agents`, `/skills`, `/stop`, `/settings`, and `/help` all appear in the `/` menu and execute directly.
- **Server commands & skills:** Custom OpenCode commands (`/api/command`) execute via `POST /api/session/:id/command` with template fallback, alongside all `SKILL.md` skills.

### Curated Providers (5 Only)
Settings → **Providers** is streamlined to just the essentials:
1. **OpenCode** (`opencode` / `opencode-go`)
2. **9Router** — local AI router gateway running **natively on `bun`** (no Ubuntu rootfs)
3. **Google**
4. **GPT Xiangphi** (`https://api.xingchiapi.com/v1` — GPT-6.1 Sol and GPT-6.1 Astra, pre-configured with `store: false` and reasoning variants)
5. **DKEY** (`https://dkey.my.id/v1` — models fetched from `/v1/models`)

### 100% Native Runtime & CLI Tools (No Ubuntu Rootfs)
- **No Ubuntu 24.04 download, no proot:** Both OpenCode and 9Router run directly on native Android bionic binaries (~400 MB footprint instead of 1.5+ GB).
- **Latest OpenCode v2:** Runs `curl -fsSL https://opencode.ai/v2/install | bash` natively (with automatic fallback to the native `opencode-termux` bundle).
- **Pre-installed Native CLI Tools:** Automatically fetched from Termux repos with SHA-256 verification during setup:
  - **Runtimes:** `bun`, `nodejs-lts`, `python`, `libicu`
  - **Search & Shell:** `bash`, `curl`, `ca-certificates`, `ripgrep` (`rg`), `pcre2`, `fd`, `jq`, `tree`
  - **Dev & Archive:** `git`, `openssh`, `sqlite`, `zip`, `unzip`, `tar`

---

## Install

1. Download the latest APK from [Releases](../../releases) and install it (Android 8+, arm64).
2. On first launch, the app automatically installs the native runtime (`bun`, OpenCode v2, and CLI tools).
3. Open **Settings → Providers**, connect **OpenCode**, **9Router**, **Google**, **GPT Xiangphi**, or **DKEY**, and start chatting.

---

## Build

```bash
./gradlew :app:assembleDebug
```

JDK 21 and Android SDK are required. Release APKs are built automatically via GitHub Actions (`.github/workflows/release.yml`) on push to `main`.

> `targetSdk` is intentionally `28` so Android allows executing native binaries from the app's data directory (same approach as Termux).

---

## License

MIT License (see [LICENSE](LICENSE)). OpenCode Mobile is an unofficial client and is not affiliated with the OpenCode developers.
