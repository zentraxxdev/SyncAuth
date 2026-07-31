package com.syncauth.listeners;

import com.syncauth.SyncAuthPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinQuitListener implements Listener {

    private final SyncAuthPlugin plugin;

    public PlayerJoinQuitListener(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Update Discord Bot Presence Status
        plugin.getDiscordBotManager().updateBotActivity();

        plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
            if (userData == null) {
                // Account is not linked & 2FA is not active -> Send warning message from config
                Bukkit.getScheduler().runTask(plugin, () -> {
                    String warningMsg = plugin.getConfigManager().getRawMessage("join-security-warning");
                    player.sendMessage("");
                    player.sendMessage(warningMsg);
                    player.sendMessage("");
                });
                return;
            }

            // Sync LuckPerms ranks & Discord Nickname on join
            plugin.getRoleSyncManager().syncRolesForPlayer(player.getUniqueId(), userData.getDiscordId());

            // Handle 2FA verification requirement
            if (userData.isTwoFactorEnabled()) {
                // 1. Check IP persistence (Same IP within X days auto-authenticates)
                if (plugin.getAuthManager().checkIpPersistence(player, userData)) {
                    return;
                }

                // 2. Otherwise require 2FA authentication
                plugin.getAuthManager().setPending2FA(player.getUniqueId(), true);
                String code = plugin.getCodeManager().generate2FACode(player.getUniqueId());

                // Execute titles and messages on main Bukkit thread
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (plugin.getConfigManager().isTitleOnJoinEnabled()) {
                        player.sendTitle(
                                plugin.getConfigManager().getTitleOnJoin(),
                                plugin.getConfigManager().getSubtitleOnJoin(),
                                10, 100, 20
                        );
                    }

                    String prompt = plugin.getConfigManager().getMessage("2fa-login-code-prompt")
                            .replace("%code%", code);
                    player.sendMessage(prompt);
                });

                // Send 1-Click Verification DM on Discord
                plugin.getDiscordBotManager().sendDirectMessageVerify(userData.getDiscordId(), player.getUniqueId(), code);
            }
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getAuthManager().removePending(event.getPlayer().getUniqueId());

        // Update Bot status delayed by 1 second for accuracy
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getDiscordBotManager().updateBotActivity();
        }, 20L);
    }
}
