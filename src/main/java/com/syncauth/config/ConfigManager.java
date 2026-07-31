package com.syncauth.config;

import com.syncauth.SyncAuthPlugin;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {

    private final SyncAuthPlugin plugin;
    private FileConfiguration config;
    private String lang;

    public ConfigManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
        reloadConfig();
    }

    public void reloadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        this.lang = config.getString("language", "en").toLowerCase();
        if (!List.of("en", "tr", "de", "es", "fr").contains(this.lang)) {
            this.lang = "en";
        }
    }

    public String getLanguage() {
        return lang;
    }

    public String getBotToken() {
        return config.getString("discord.bot-token", "");
    }

    public String getGuildId() {
        return config.getString("discord.guild-id", "");
    }

    public String getPanelChannelId() {
        return config.getString("discord.panel-channel-id", "");
    }

    public String getAuditLogChannelId() {
        return config.getString("discord.audit-log-channel-id", "");
    }

    public String getBotActivity() {
        return config.getString("discord.bot-activity", "Playing: %online%/%max% Players");
    }

    public boolean isSyncNicknameEnabled() {
        return config.getBoolean("discord.sync-nickname", true);
    }

    public boolean isSendDmOnJoinEnabled() {
        return config.getBoolean("discord.send-dm-on-join", true);
    }

    public String getEmbedTitle() {
        return getRawMessage("panel-title");
    }

    public String getEmbedDescription() {
        return getRawMessage("panel-description");
    }

    public String getEmbedColor() {
        return config.getString("panel-embed.color", "#5865F2");
    }

    public String getEmbedThumbnailUrl() {
        return config.getString("panel-embed.thumbnail-url", "");
    }

    public String getEmbedFooterText() {
        return config.getString("panel-embed.footer-text", "SyncAuth");
    }

    public String getButtonLinkLabel() {
        return getRawMessage("button-link");
    }

    public String getButtonToggle2faLabel() {
        return getRawMessage("button-toggle-2fa");
    }

    public String getButtonLogin2faLabel() {
        return getRawMessage("button-login-2fa");
    }

    public String getGuiTitle() {
        return getRawMessage("gui-title");
    }

    public String getGuiLinkName() {
        return getRawMessage("gui-link-name");
    }

    public List<String> getGuiLinkLore() {
        return getRawListMessage("gui-link-lore");
    }

    public String getGuiStatusName() {
        return getRawMessage("gui-status-name");
    }

    public String getGuiStatusLinked() {
        return getRawMessage("gui-status-linked");
    }

    public String getGuiStatusUnlinked() {
        return getRawMessage("gui-status-unlinked");
    }

    public String getGui2faName() {
        return getRawMessage("gui-2fa-name");
    }

    public List<String> getGui2faLockedLore() {
        return getRawListMessage("gui-2fa-locked-lore");
    }

    public List<String> getGui2faActiveLore() {
        return getRawListMessage("gui-2fa-active-lore");
    }

    public List<String> getGui2faInactiveLore() {
        return getRawListMessage("gui-2fa-inactive-lore");
    }

    public boolean isRoleSyncEnabled() {
        return config.getBoolean("role-sync.enabled", true);
    }

    public Map<String, String> getRoleMappings() {
        Map<String, String> mappings = new HashMap<>();
        if (config.isConfigurationSection("role-sync.roles")) {
            for (String roleId : config.getConfigurationSection("role-sync.roles").getKeys(false)) {
                String group = config.getString("role-sync.roles." + roleId);
                if (group != null) {
                    mappings.put(roleId, group);
                }
            }
        }
        return mappings;
    }

    public int getCodeExpirationSeconds() {
        return config.getInt("security.code-expiration-seconds", 120);
    }

    public boolean isFreezePlayerEnabled() {
        return config.getBoolean("security.freeze-player", true);
    }

    public int getRememberIpDays() {
        return config.getInt("security.remember-ip-days", 7);
    }

    public boolean isTitleOnJoinEnabled() {
        return config.getBoolean("security.title-on-join.enabled", true);
    }

    public String getTitleOnJoin() {
        return formatColor(getRawMessage("title-on-join"));
    }

    public String getSubtitleOnJoin() {
        return formatColor(getRawMessage("subtitle-on-join"));
    }

    public int getChatReminderIntervalSeconds() {
        return config.getInt("security.chat-reminder-interval-seconds", 10);
    }

    public boolean isRewardsEnabled() {
        return config.getBoolean("rewards.enabled", true);
    }

    public List<String> getRewardCommands() {
        return config.getStringList("rewards.commands");
    }

    public String getRewardMessage() {
        return formatColor(config.getString("rewards.message", "&a&l[REWARD] &7Your account linking rewards have been granted!"));
    }

    public String getMessage(String path) {
        String msg = getRawMessage(path);
        String prefix = getRawMessage("prefix");
        return formatColor(prefix + msg);
    }

    public String getRawMessage(String path) {
        String fullPath = "messages." + lang + "." + path;
        String val = config.getString(fullPath, "");
        if (val.isEmpty()) {
            val = config.getString("messages.en." + path, "");
        }
        return formatColor(val);
    }

    public List<String> getRawListMessage(String path) {
        String fullPath = "messages." + lang + "." + path;
        List<String> list = config.getStringList(fullPath);
        if (list.isEmpty()) {
            list = config.getStringList("messages.en." + path);
        }
        List<String> formatted = new ArrayList<>();
        for (String s : list) {
            formatted.add(formatColor(s));
        }
        return formatted;
    }

    private String formatColor(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
