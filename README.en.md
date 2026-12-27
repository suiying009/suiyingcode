<div align="center">
  <img src="docs/icon.webp" width="112" alt="suiyingcode" />
  <h1>suiyingcode</h1>
  <p>
    <strong>Universal AI Coding Agent for Android</strong>
    <br />
    A full Linux dev environment on your phone, local or over remote SSH
  </p>
  <p>
    <a href="README.md">简体中文</a> · <a href="README.en.md">English</a>
  </p>
  <p>
    <a href="https://gitea.com/suiying1120/suiyingcode/releases">Download</a> ·
    <a href="https://gitea.com/suiying1120/suiyingcode/src/branch/main/docs-site/docs">Docs</a> ·
    <a href="#quick-start">Quick Start</a> ·
    <a href="#faq">FAQ</a> ·
    <a href="https://gitea.com/suiying1120/suiyingcode/issues">Feedback</a>
  </p>
  <p>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License GPL-3.0" /></a>
    <img src="https://img.shields.io/badge/Platform-Android-green.svg" alt="Android Platform" />
  </p>
</div>

## Preview

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="docs/screenshots/home.png" alt="suiyingcode home - AI chat with code generation and Markdown rendering" width="190" /></td>
      <td align="center"><img src="docs/screenshots/git.png" alt="suiyingcode Git integration - visual commit history and branch management" width="190" /></td>
      <td align="center"><img src="docs/screenshots/container.png" alt="suiyingcode container settings - container image management" width="190" /></td>
      <td align="center"><img src="docs/screenshots/models.png" alt="suiyingcode model list - multi-provider model management" width="190" /></td>
    </tr>
    <tr>
      <td align="center"><sub>Home · AI Chat</sub></td>
      <td align="center"><sub>Git · Commit History</sub></td>
      <td align="center"><sub>Container · Images</sub></td>
      <td align="center"><sub>Models · Providers</sub></td>
    </tr>
  </table>
</div>

## What is suiyingcode

suiyingcode is a universal AI coding assistant that runs on Android. It ships with a ready-to-use Linux container and terminal, so you can read and write code, run commands, debug and build on your phone without a computer. It can also connect to a remote SSH server, turning your phone into a portable dev workstation.

- **Low barrier to entry** — Install the app, enter your own model API key and start. No computer or complex setup required.
- **Bring your own model** — No bundled models and no vendor lock-in; compatible with the OpenAI / Anthropic / Gemini protocols and custom endpoints.
- **Highly extensible** — Supports MCP, a plugin system and custom skills, so you can shape your own mobile AI workflow.

## Quick Start

> Requirements: Android 8.0+ (API 26), `arm64-v8a` / `x86_64`.

1. **Install**: download `suiyingcode-universal-<version>.apk` from the [latest release](https://gitea.com/suiying1120/suiyingcode/releases).
2. **Set up a model**: open Settings → AI Vendors, add a preset or custom provider and enter your API key.
3. **Initialize the environment**: back on the home screen, tap "More" (⋮) at the top right → "Terminal"; the first visit initializes the local container automatically. You can also switch to a remote SSH backend under Container & Images.

Create a new session and start working with the AI agent. More tutorials are in the [docs directory](https://gitea.com/suiying1120/suiyingcode/src/branch/main/docs-site/docs) (the same content as the in-app docs).

## Core Features

### AI Agent & Automation

- **Coding agent** — Reads, writes and edits files, runs shell commands and background terminals, searches code and the web, recognizes images and keeps todo lists; streaming output, Markdown rendering and automatic compression for long conversations.
- **Built-in browser** — Multi-tab WebView that the AI can navigate, click, fill and screenshot directly; night mode and local file previews supported.
- **Parallel subagents** — Spawns subagents with their own context to research, review or compare approaches in the background, with custom models, tools and prompts.
- **Three run modes** — `BUILD` for normal development, `PLAN` for read-only planning (writes blocked at the tool layer), `AUTO` to run without approval prompts.
- **Checkpoints & undo** — Snapshots are saved before changes; roll back code, the conversation, or both in one tap.
- **Skills, memory & MCP** — Global and project-level skills, long-term memory across sessions, and local (`stdio`) or remote (`HTTP`) MCP servers.
- **Fine-grained control** — Per-tool authorization rules; system prompts can be overridden by the user and survive app upgrades.

### Plugins & Extensions

- **Plugin system (preview)** — Install from a local `.zip` or the built-in store to add skills, subagents, tools, MCP servers, OpenAI-compatible providers, settings pages, sidebar pages and hooks, with unified enable/disable and uninstall.
- **Isolated runtime** — Plugins run in container subprocesses, not in the app process, keeping them away from the core app.
- **For developers** — A TypeScript SDK and project template are provided; see the [plugin development docs](https://gitea.com/suiying1120/suiyingcode/tree/main/docs-site/docs/advanced/plugin).

### Dev Environment & Workflow

- **Local Linux container** — Built-in Alpine image (based on Termux / PRoot) with support for custom rootfs images and host directory mounts; multi-tab terminals that stay alive in the background.
- **Remote SSH & Shizuku** — Use a remote server as the execution backend, or run shell and adb commands on the host Android system through Shizuku (each call requires approval).
- **File tree & editor** — Syntax highlighting for mainstream languages and Markdown preview; `file:line` references in AI replies jump straight to the location (local and remote SSH).
- **Git & workspace sync** — Visual management of status, branches, commit history, diffs and tags; SFTP / FTP sync and a built-in FTP server.

### Models & Experience

- **Multiple providers & keys** — OpenAI, Anthropic and Gemini protocols, custom models and pricing, multiple keys with sequential or round-robin rotation, and adjustable reasoning effort.
- **Tablet & large screens** — A persistent sidebar on wide screens with code or terminal beside the chat; switches to a single pane when narrow.
- **Utilities** — Token usage and cost stats, light/dark themes, Material You colors and custom backgrounds, Chinese/English UI, global and per-provider proxies, and encrypted backup & restore.

## Download & Releases

### Stable

| Device | File | Notes |
| :--- | :--- | :--- |
| **ARM64 phones / x86_64 emulators / universal** | `suiyingcode-universal-<version>.apk` | Includes both `arm64-v8a` and `x86_64` ABIs and both container images |

- **Gitea Releases**: [latest stable](https://gitea.com/suiying1120/suiyingcode/releases) · [all versions](https://gitea.com/suiying1120/suiyingcode/releases)
- **In-app update**: tap the version row under Settings → About to check for updates; the app picks the APK matching your device ABI
- **Build locally**: run `./gradlew :app:assembleUniversalRelease`; for smaller packages use the `armsolo` (`arm64-v8a` only) or `x86solo` (`x86_64` only) flavor

> Release assets are `universal` by default. Picking the wrong ABI may leave the built-in container unable to start.

<details>
<summary><b>RC pre-releases (try release candidates early)</b></summary>
<br />

Before a stable release, a candidate build with an `-rc` suffix may be published and marked as Pre-release on the [Releases](https://gitea.com/suiying1120/suiyingcode/releases) page. An RC is tagged and built by the release pipeline, but may still receive further fixes.

To try it, download the RC from the Releases page, or switch Settings → About → Update Channel to "Preview" to also receive RC builds (the default "Stable" channel filters them out).

</details>

<details>
<summary><b>Beta builds (separate package name, for testing only)</b></summary>
<br />

Beta builds contain features that have not been officially released yet and may be unstable; they are not recommended as your daily driver. If something breaks, please open an [Issue](https://gitea.com/suiying1120/suiyingcode/issues) with the version number and build hash.

- **Installs side by side with the stable app**: the package name is `com.suiyingcode.beta`, so it never replaces the stable app, but the two keep separate data (providers, history and containers must be set up again).
- **`universal` only**: the version looks like `x.y.z-dev.N+g<hash>`.
- **In-app updates never deliver Beta builds**: build the `beta` variant yourself and install it manually.

</details>

## FAQ

<details>
<summary><b>Do I need a computer or a complex setup?</b></summary>
<br />

No. Install the app, configure a model under Settings → AI Vendors and initialize the local terminal once, then you are ready to go.

</details>

<details>
<summary><b>Does suiyingcode bundle models or lock me into a specific provider?</b></summary>
<br />

No. You configure your own provider, key and endpoint for any model that speaks the OpenAI, Anthropic or Gemini protocol. Presets for several popular providers are built in, and custom providers are supported.

</details>

<details>
<summary><b>Not sure which APK to download?</b></summary>
<br />

Stable releases provide `suiyingcode-universal-<version>.apk`, which works on both `arm64-v8a` and `x86_64` devices. Just download it directly.

</details>

## Support & Feedback

> I've been a bit busy lately, so replies may be slow. If you run into a problem, please open an [Issue](https://gitea.com/suiying1120/suiyingcode/issues) and I'll get to them in batch — thanks for your patience and support.

- **Support the project**: if suiyingcode helps you, a [Star on the Gitea repository](https://gitea.com/suiying1120/suiyingcode) is appreciated.
- **Bug reports / suggestions**: open an [Issue](https://gitea.com/suiying1120/suiyingcode/issues) with reproduction steps, device model and OS version.
- **Contributing**: pull requests are welcome at [Pull Request](https://gitea.com/suiying1120/suiyingcode/pulls).

## Acknowledgements

- [OpenCode](https://github.com/anomalyco/opencode) — Terminal-based AI coding tool and the core inspiration for this project.
- [Termux](https://github.com/termux/termux-app) — Android terminal emulator; provides the terminal components and the PRoot approach.
- [Kelivo](https://github.com/Chevey339/kelivo) — Cross-platform LLM chat client; reference for the chat UI design.

## Disclaimer

suiyingcode is provided "as is", for learning, research and lawful software development only. Using this software for any illegal or infringing purpose is strictly prohibited, including but not limited to unauthorized access to, cracking or reverse engineering of others' software or systems, circumventing technical protection measures, stealing or leaking others' data, or distributing malicious code.

You bear all risks and responsibility for your use of this software. The authors and contributors shall not be liable for any loss arising from your use of, or inability to use, this software, nor for any act you perform using it or its consequences.

If you do not agree with this disclaimer, please stop using the software and uninstall it immediately.

## License

This project is licensed under [GPL-3.0](LICENSE).
