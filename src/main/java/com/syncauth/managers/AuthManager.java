package com.syncauth.managers;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.database.models.UserData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthManager {

    private final SyncAuthPlugin plugin;
    private final Set<UUID> pending2FASessions = ConcurrentHashMap.newKeySet();

    public AuthManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isPending2FA(UUID uuid) {
        return pending2FASessions.contains(uuid);
    }

    public void setPending2FA(UUID uuid, boolean pending) {
        if (pending) {
            pending2FASessions.add(uuid);
        } else {
            pending2FASessions.remove(uuid);
            plugin.getCodeManager().remove2FACode(uuid);
        }
    }

    public void removePending(UUID uuid) {
        pending2FASessions.remove(uuid);
        plugin.getCodeManager().remove2FACode(uuid);
    }

    public boolean checkIpPersistence(Player player, UserData userData) {
        int rememberDays = plugin.getConfigManager().getRememberIpDays();
        if (rememberDays <= 0) {
            return false;
        }

        String currentIp = player.getAddress() != null ? player.getAddress().getAddress().getHostAddress() : "";
        if (currentIp.isEmpty()) {
            return false;
        }

        String lastIp = userData.getLastIp();
        long lastLogin = userData.getLastLoginTimestamp();
        long maxDiffMs = rememberDays * 24L * 60L * 60L * 1000L;

        if (currentIp.equals(lastIp) && (System.currentTimeMillis() - lastLogin) <= maxDiffMs) {
            // Update last login timestamp
            userData.setLastLoginTimestamp(System.currentTimeMillis());
            plugin.getDatabaseManager().saveUserData(userData);

            player.sendMessage(plugin.getConfigManager().getMessage("2fa-ip-remembered"));
            plugin.getDiscordBotManager().sendAuditLog(
                    "audit-2fa-ip-title",
                    "audit-2fa-ip-desc",
                    text -> text.replace("%player%", player.getName()).replace("%ip%", currentIp),
                    player.getUniqueId(),
                    0x2ECC71
            );
            return true;
        }

        return false;
    }

    public boolean process2FAVerification(Player player, String code) {
        if (!isPending2FA(player.getUniqueId())) {
            return false;
        }

        String playerIp = player.getAddress() != null ? player.getAddress().getAddress().getHostAddress() : "";

        if (plugin.getCodeManager().validate2FACode(player.getUniqueId(), code)) {
            setPending2FA(player.getUniqueId(), false);

            // Update IP and timestamp
            plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
                if (userData != null) {
                    userData.setLastIp(playerIp);
                    userData.setLastLoginTimestamp(System.currentTimeMillis());
                    plugin.getDatabaseManager().saveUserData(userData);
                }
            });

            // Execute on main thread
            Bukkit.getScheduler().runTask(plugin, () -> {
                player.sendTitle(
                        plugin.getConfigManager().getRawMessage("2fa-success"),
                        "",
                        10, 70, 20
                );
                player.sendMessage(plugin.getConfigManager().getMessage("2fa-success"));
            });

            // Send Audit Log
            plugin.getDiscordBotManager().sendAuditLog(
                    "audit-2fa-success-title",
                    "audit-2fa-success-desc",
                    text -> text.replace("%player%", player.getName()).replace("%ip%", playerIp),
                    player.getUniqueId(),
                    0x2ECC71
            );

            return true;
        } else {
            // Send failed Audit Log
            plugin.getDiscordBotManager().sendAuditLog(
                    "audit-2fa-failed-title",
                    "audit-2fa-failed-desc",
                    text -> text.replace("%player%", player.getName()).replace("%ip%", playerIp),
                    player.getUniqueId(),
                    0xE74C3C
            );
            return false;
        }
    }
}
