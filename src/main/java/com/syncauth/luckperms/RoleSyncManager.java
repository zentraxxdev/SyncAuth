package com.syncauth.luckperms;

import com.syncauth.SyncAuthPlugin;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.types.InheritanceNode;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class RoleSyncManager {

    private final SyncAuthPlugin plugin;
    private LuckPerms luckPerms;

    public RoleSyncManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
        initLuckPerms();
    }

    private void initLuckPerms() {
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                this.luckPerms = LuckPermsProvider.get();
                plugin.getLogger().info("LuckPerms API successfully hooked!");
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to hook into LuckPerms API: " + e.getMessage());
            }
        } else {
            plugin.getLogger().info("LuckPerms not detected. Rank synchronization will be disabled.");
        }
    }

    public void syncRolesForPlayer(UUID uuid, String discordId) {
        if (plugin.getDiscordBotManager() == null || !plugin.getDiscordBotManager().isReady()) {
            return;
        }

        Guild guild = plugin.getDiscordBotManager().getGuild();
        if (guild == null) {
            return;
        }

        guild.retrieveMemberById(discordId).queue(member -> {
            if (member == null) return;

            // 1. Sync Discord Nickname to Minecraft Username if enabled
            if (plugin.getConfigManager().isSyncNicknameEnabled()) {
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
                String mcName = offlinePlayer.getName();
                if (mcName != null && !mcName.isEmpty() && !mcName.equals(member.getNickname())) {
                    try {
                        guild.modifyNickname(member, mcName).queue(
                                success -> plugin.getLogger().info("Synced Discord nickname for " + discordId + " to: " + mcName),
                                error -> plugin.getLogger().fine("Could not modify nickname for " + discordId + ": " + error.getMessage())
                        );
                    } catch (Exception ignored) {}
                }
            }

            // 2. Sync LuckPerms Groups
            if (luckPerms == null || !plugin.getConfigManager().isRoleSyncEnabled()) {
                return;
            }

            Map<String, String> roleMappings = plugin.getConfigManager().getRoleMappings();
            if (roleMappings.isEmpty()) return;

            luckPerms.getUserManager().loadUser(uuid).thenAcceptAsync(user -> {
                if (user == null) return;

                boolean modified = false;

                for (Map.Entry<String, String> entry : roleMappings.entrySet()) {
                    String roleId = entry.getKey();
                    String groupName = entry.getValue();

                    boolean hasDiscordRole = member.getRoles().stream()
                            .anyMatch(role -> role.getId().equals(roleId));

                    InheritanceNode node = InheritanceNode.builder(groupName).build();

                    if (hasDiscordRole) {
                        if (!user.getNodes().contains(node)) {
                            user.data().add(node);
                            modified = true;
                            plugin.getLogger().info("Added LuckPerms group '" + groupName + "' to player " + uuid);
                        }
                    } else {
                        if (user.getNodes().contains(node)) {
                            user.data().remove(node);
                            modified = true;
                            plugin.getLogger().info("Removed LuckPerms group '" + groupName + "' from player " + uuid);
                        }
                    }
                }

                if (modified) {
                    luckPerms.getUserManager().saveUser(user);
                }
            });
        }, throwable -> {
            plugin.getLogger().log(Level.WARNING, "Failed to retrieve Discord member " + discordId + " for role/nick sync.");
        });
    }
}
