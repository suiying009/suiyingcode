<div align="center">
  <img src="docs/icon.webp" width="112" alt="suiyingcode" />
  <h1>suiyingcode</h1>
  <p>
    <strong>Android 上的通用 AI Coding Agent</strong>
    <br />
    把 Linux 开发环境装进手机，支持本地运行与远程 SSH
  </p>
  <p>
    <a href="README.md">简体中文</a> · <a href="README.en.md">English</a>
  </p>
  <p>
    <a href="https://gitea.com/suiying1120/suiyingcode/releases">下载最新版</a> ·
    <a href="https://gitea.com/suiying1120/suiyingcode/src/branch/main/docs-site/docs">使用文档</a> ·
    <a href="#快速开始">快速开始</a> ·
    <a href="#常见问题">常见问题</a> ·
    <a href="https://gitea.com/suiying1120/suiyingcode/issues">问题反馈</a>
  </p>
  <p>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License GPL-3.0" /></a>
    <img src="https://img.shields.io/badge/Platform-Android-green.svg" alt="Android Platform" />
  </p>
</div>

## 项目预览

<div align="center">
  <table>
    <tr>
      <td align="center"><img src="docs/screenshots/home.png" alt="suiyingcode 主页 - AI 对话界面，支持代码生成与 Markdown 渲染" width="190" /></td>
      <td align="center"><img src="docs/screenshots/git.png" alt="suiyingcode Git 集成 - 可视化提交记录与分支管理" width="190" /></td>
      <td align="center"><img src="docs/screenshots/container.png" alt="suiyingcode 容器设置 - 容器镜像管理" width="190" /></td>
      <td align="center"><img src="docs/screenshots/models.png" alt="suiyingcode 模型列表 - 多供应商模型管理" width="190" /></td>
    </tr>
    <tr>
      <td align="center"><sub>主页 · AI 对话</sub></td>
      <td align="center"><sub>Git · 提交历史</sub></td>
      <td align="center"><sub>容器 · 镜像管理</sub></td>
      <td align="center"><sub>模型 · 列表配置</sub></td>
    </tr>
  </table>
</div>

## suiyingcode 是什么

suiyingcode 是一款运行在 Android 上的通用 AI 编程助手。它内置开箱即用的 Linux 容器与终端，让你无需电脑也能在手机上完成读写代码、运行命令、调试和构建；同时支持连接远程 SSH 服务器，把手机变成随身开发工作站。

- **上手门槛低**：安装 App 并填入自己的模型 API Key 即可开始，不需要电脑或复杂环境配置。
- **模型自选**：不内置模型、不绑定供应商，兼容 OpenAI / Anthropic / Gemini 协议与自定义端点。
- **可扩展性强**：支持 MCP 协议、插件系统与自定义技能，按需打造你的移动 AI 工作流。

## 快速开始

> 系统要求：Android 8.0+（API 26），支持 `arm64-v8a` / `x86_64`。

1. **下载安装**：前往 [最新正式版](https://gitea.com/suiying1120/suiyingcode/releases) 下载 `suiyingcode-universal-<版本>.apk`。
2. **配置模型**：打开「设置 → AI 供应商」，添加预设或自定义供应商并填入 API Key。
3. **初始化环境**：回到主页，点击右上角「⋮」→「终端」，首次进入会自动初始化本地容器；也可在「容器与镜像」中切换为远程 SSH 后端。

完成后新建会话，即可开始与 AI Agent 协作。更多教程见 [使用文档目录](https://gitea.com/suiying1120/suiyingcode/src/branch/main/docs-site/docs)（与 App 内置文档同源）。

## 核心功能

### AI Agent 与自动化

- **编码 Agent** — 读写编辑文件、执行 Shell / 后台终端、搜索代码与网页、图片识别与待办清单；支持流式输出、Markdown 渲染与长对话自动压缩。
- **内置浏览器** — 多标签 WebView，AI 可直接导航、点击、填表与截图；支持夜间模式与本地文件预览。
- **子代理并行** — 派生独立上下文的子代理在后台调研、审查或对比方案，支持自定义模型、工具与提示词。
- **三种运行模式** — `BUILD` 正常开发、`PLAN` 只读规划（工具层拦截写操作）、`AUTO` 免授权全放行。
- **检查点与撤销** — 修改前自动保存快照，支持一键回滚代码、对话或两者。
- **技能、记忆与 MCP** — 支持全局/项目级 Skills、跨会话长期记忆，以及本地（`stdio`）与远程（`HTTP`）MCP 服务器。
- **细粒度控制** — 可逐工具配置授权规则；系统提示词支持用户覆盖且升级不丢失。

### 插件与扩展

- **插件系统（预览）** — 可从本地 `.zip` 或内置商店安装，扩展技能、子代理、工具、MCP 服务器、OpenAI 兼容供应商、设置页、侧栏页面与 hooks，支持统一启停与卸载。
- **独立隔离运行** — 插件运行在容器子进程中，不进入 App 主进程，降低对主程序的影响。
- **开发者支持** — 提供 TypeScript SDK 与项目模板，详见 [插件开发文档](https://gitea.com/suiying1120/suiyingcode/tree/main/docs-site/docs/advanced/plugin)。

### 开发环境与工作流

- **本地 Linux 容器** — 内置 Alpine 镜像（基于 Termux / PRoot），支持导入自定义 rootfs、挂载宿主目录；终端支持多标签与后台常驻。
- **远程 SSH 与 Shizuku** — 支持以远程服务器作为执行后端；也可通过 Shizuku 在宿主 Android 上执行 Shell 与 ADB 命令（需逐次授权）。
- **文件树与编辑器** — 支持主流语言高亮与 Markdown 预览；AI 回复中的 `文件:行号` 可直接跳转（本地与远程 SSH 均支持）。
- **Git 与工作区同步** — 可视化管理状态、分支、提交历史、差异与标签；支持 SFTP / FTP 同步及内置 FTP 服务端。

### 模型管理与体验

- **多供应商与多 Key** — 兼容 OpenAI、Anthropic、Gemini 协议，支持自定义模型与单价、多 Key 顺序/轮询切换与思考强度调节。
- **平板与大屏适配** — 宽屏常驻侧边栏并支持聊天与代码/终端并排，窄屏自动切为单栏。
- **实用工具** — Token 用量与费用统计、明暗主题/莫奈取色/自定义背景图、中英双语、全局/供应商级代理，以及加密备份与还原。

## 下载与版本

### 正式版

| 适用设备 | 文件名 | 说明 |
| :--- | :--- | :--- |
| **ARM64 真机 / x86_64 模拟器 / 通用** | `suiyingcode-universal-<版本>.apk` | 同时包含 `arm64-v8a` 与 `x86_64` 两套架构及两套容器镜像 |

- **Gitea Releases**：[下载最新正式版](https://gitea.com/suiying1120/suiyingcode/releases) · [查看历史版本](https://gitea.com/suiying1120/suiyingcode/releases)
- **App 内更新**：在「设置 → 关于」点击版本行检查更新，自动匹配设备架构
- **自行打包**：在本地执行 `./gradlew :app:assembleUniversalRelease`；如需更小体积，可改用 `armsolo`（仅 `arm64-v8a`）或 `x86solo`（仅 `x86_64`）flavor

> 发布包默认全部为 `universal`；架构选错可能导致内置容器无法运行。

<details>
<summary><b>RC 预览版（提前体验候选版本）</b></summary>
<br />

正式版发布前可能推出带 `-rc` 后缀的候选版本，并在 [Releases](https://gitea.com/suiying1120/suiyingcode/releases) 页面标记为 Pre-release。RC 已打 Tag 并经过正式构建，但仍可能继续修复问题。

体验方式：在 Releases 页面手动下载，或将「设置 → 关于 → 更新通道」切换为「预览版」即可一并接收 RC（默认的「稳定版」通道会过滤 RC）。

</details>

<details>
<summary><b>Beta 测试版（包名独立，仅供测试）</b></summary>
<br />

Beta 包含尚未正式发布的功能，可能存在不稳定之处，不建议作为日常主力版本。遇到问题欢迎到 [Issues](https://gitea.com/suiying1120/suiyingcode/issues) 反馈，并附上版本号与构建哈希。

- **与正式版共存**：包名为 `com.suiyingcode.beta`，不覆盖正式版，但应用数据互不相通（配置、记录和容器需重新准备）。
- **仅提供 `universal` 包**：版本号形如 `x.y.z-dev.N+g<哈希>`。
- **应用内更新不会推送 Beta**：需自行构建 `beta` 变体并手动安装。

</details>

## 常见问题

<details>
<summary><b>需要电脑或复杂的环境配置吗？</b></summary>
<br />

不需要。安装 App 后在「设置 → AI 供应商」配置好模型，再初始化一次本地终端即可开始使用。

</details>

<details>
<summary><b>suiyingcode 内置模型或绑定特定供应商吗？</b></summary>
<br />

不内置，也不绑定。你需要自行配置支持 OpenAI、Anthropic 或 Gemini 协议的模型供应商、密钥与服务端点；App 内已内置多家常用预设，也可以自定义。

</details>

<details>
<summary><b>不确定该下载哪个 APK？</b></summary>
<br />

目前正式版统一提供 `suiyingcode-universal-<版本>.apk`，同时兼容 `arm64-v8a` 与 `x86_64` 设备，直接下载即可。

</details>

## 支持与反馈

> 最近有点忙，回复可能不够及时。有问题请提交 [Issue](https://gitea.com/suiying1120/suiyingcode/issues)，过段时间我会统一处理，感谢理解与支持。

- **支持项目**：如果 suiyingcode 对你有帮助，欢迎在 [Gitea 仓库](https://gitea.com/suiying1120/suiyingcode) 点一个 Star。
- **Bug 反馈 / 建议**：前往 [Issues](https://gitea.com/suiying1120/suiyingcode/issues)，反馈问题时建议附上复现步骤、设备型号与系统版本。
- **贡献代码**：欢迎提交 [Pull Request](https://gitea.com/suiying1120/suiyingcode/pulls)。

## 致谢

- [OpenCode](https://github.com/anomalyco/opencode) — 终端 AI 编码工具，本项目的核心灵感来源。
- [Termux](https://github.com/termux/termux-app) — Android 终端模拟器，提供终端组件与 PRoot 方案。
- [Kelivo](https://github.com/Chevey339/kelivo) — 跨平台 LLM 聊天客户端，AI 对话界面设计参考。

## 免责声明

suiyingcode 按「现状」提供，仅供学习、研究与合法的软件开发用途。严禁将本软件用于任何违法或侵权用途，包括但不限于未经授权入侵、破解、逆向工程他人软件或系统，绕过技术保护措施，窃取或泄露他人数据，传播恶意代码等侵害他人合法权益的行为。

使用者应自行承担使用本软件的全部风险与责任；对于使用者因使用或无法使用本软件而产生的任何损失，以及其利用本软件实施的任何行为及后果，作者与贡献者均不承担任何责任。

若不同意上述声明，请立即停止使用并卸载本软件。

## 开源协议

本项目基于 [GPL-3.0](LICENSE) 协议开源。
