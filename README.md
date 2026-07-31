# 🔐 SyncAuth - Minecraft <-> Discord Account Link & 2FA Synchronization Plugin

![Minecraft Version](https://img.shields.io/badge/Minecraft-1.20--1.21.4-brightgreen?style=for-the-badge&logo=minecraft)
![Java Version](https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk)
![Paper Compatible](https://img.shields.io/badge/PaperMC-Supported-blue?style=for-the-badge&logo=papermc)
![License](https://img.shields.io/badge/License-MIT-yellow?style=for-the-badge)

**SyncAuth** is a production-ready, enterprise-grade Minecraft plugin built for **Paper / Spigot 1.20 to 1.21.4** using **Java 21**, **JDA 5 (Java Discord API)**, **SQLite**, and **LuckPerms API**. It seamlessly connects your Minecraft server to Discord with interactive Embeds, Chest GUIs, 1-Click DM Verification, 2FA Security Locks, and Rank/Role Synchronization.

---

## ✨ Features

- **🌐 Multi-Language Support**: Complete built-in support for **English (`en`)**, **Turkish (`tr`)**, **German (`de`)**, **Spanish (`es`)**, and **French (`fr`)**.
- **📦 In-Game Chest GUI (`/link` / `/hesapesle`)**: Sleek 3-row interactive inventory menu to generate verification codes and toggle 2FA.
- **📩 Discord DM 1-Click Verification**: Automatically sends a Direct Message (DM) to players on join with a **`[✅ Verify Login]`** button.
- **🔗 Account Linking**: Secure 6-digit temporary verification codes with configurable expiration timers.
- **🛡️ 2FA Security & Player Freeze**: Cancels movement, chat, commands, item drops, and damage while pending 2FA authentication.
- **⚡ IP Persistence & Auto-Bypass**: Remembers recognized player IP addresses for X days (`remember-ip-days`) to prevent annoying prompts on every join.
- **👑 LuckPerms Role & Group Sync**: Grants or revokes Minecraft permission groups based on Discord server roles.
- **📛 Discord Nickname Synchronization**: Automatically updates Discord member nicknames to match their Minecraft username.
- **🎁 Configurable Link Rewards**: Executes console commands (money, crate keys, items) when a player links their account for the first time.
- **🚨 Audit Log Channel**: Real-time embed security logging to a dedicated Discord channel with player skin avatars (`https://mc-heads.net/avatar/{uuid}`).
- **🎮 Dynamic Bot Activity**: Live Discord presence status showing online player counts (`Playing: 15/100 Players`).

---

## 🌐 Supported Languages

Change the `language` option in `config.yml`:
- `language: "en"` — **English** (Default)
- `language: "tr"` — **Turkish**
- `language: "de"` — **German**
- `language: "es"` — **Spanish**
- `language: "fr"` — **French**

---

## 📜 Commands & Permissions

| Command | Aliases | Description | Permission |
| :--- | :--- | :--- | :--- |
| `/link` | `/hesapesle`, `/linkaccount` | Opens the Chest GUI menu or generates a linking code. | Everyone |
| `/2fa` | `/twofactor` | Manage 2FA status or verify via `/2fa verify <code>`. | Everyone |
| `/hesapbilgi` | `/syncauth info <player>` | Displays account linking details, 2FA status, and IP. | Everyone (`syncauth.admin` for IP) |
| `/syncauth sendpanel` | `/discordpanel` | Sends the interactive verification embed panel to Discord. | `syncauth.admin` |
| `/syncauth reload` | `/syncauthadmin` | Reloads `config.yml` and restarts the Discord Bot. | `syncauth.admin` |
| `/syncauth admin 2fa <player>` | - | Toggles or resets 2FA for a player. | `syncauth.admin` |
| `/syncauth admin unlink <player>` | - | Unlinks a player's Discord account. | `syncauth.admin` |
| `/syncauth admin nick <player>` | - | Force updates a player's Discord nickname. | `syncauth.admin` |

---

## ⚙️ Installation & Setup

1. Download **`SyncAuth-1.0.0.jar`** from the [Releases](https://github.com/YOUR_USERNAME/SyncAuth/releases) section.
2. Drop the jar into your server's **`plugins/`** directory.
3. Ensure **[LuckPerms](https://luckperms.net/)** is installed on your Paper server.
4. Start your server to generate **`plugins/SyncAuth/config.yml`**.
5. Configure your Discord Bot settings in `config.yml`:
   ```yaml
   discord:
     bot-token: "YOUR_BOT_TOKEN_HERE"
     guild-id: "YOUR_GUILD_ID_HERE"
     panel-channel-id: "YOUR_CHANNEL_ID_HERE"
     audit-log-channel-id: "YOUR_LOG_CHANNEL_ID_HERE"
   ```
6. Run `/syncauth sendpanel` in-game or from console to post the verification panel into Discord!

---

## 🛠️ Building from Source

Requirements: **Java 21 (JDK 21)** and **Maven 3.8+**.

```bash
git clone https://github.com/YOUR_USERNAME/SyncAuth.git
cd SyncAuth
mvn clean package
```
The compiled shaded jar will be located at `target/SyncAuth-1.0.0.jar`.

---

## 📄 License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.
