package com.syncauth.discord.listeners;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.database.models.UserData;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class DiscordModalListener extends ListenerAdapter {

    private final SyncAuthPlugin plugin;

    public DiscordModalListener(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onModalInteraction(@NotNull ModalInteractionEvent event) {
        String modalId = event.getModalId();
        String discordId = event.getUser().getId();
        String tag = event.getUser().getAsTag();

        if (modalId.equals("syncauth:modal_link")) {
            String code = event.getValue("code") != null ? event.getValue("code").getAsString().trim() : "";

            UUID playerUuid = plugin.getCodeManager().validateAndConsumeLinkCode(code);
            if (playerUuid == null) {
                event.reply(plugin.getConfigManager().getRawMessage("link-code-invalid"))
                        .setEphemeral(true)
                        .queue();
                return;
            }

            // Check if Discord user is already linked
            plugin.getDatabaseManager().getUserDataByDiscordId(discordId).thenAccept(existingData -> {
                if (existingData != null) {
                    event.reply("❌ " + plugin.getConfigManager().getRawMessage("link-already-linked"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                UserData newUserData = new UserData(playerUuid, discordId, false, System.currentTimeMillis());
                plugin.getDatabaseManager().saveUserData(newUserData).thenRun(() -> {
                    event.reply("✅ " + plugin.getConfigManager().getRawMessage("link-success").replace("%discord_user%", tag))
                            .setEphemeral(true)
                            .queue();

                    // Audit Log
                    plugin.getDiscordBotManager().sendAuditLog(
                            "audit-link-title",
                            "audit-link-desc",
                            text -> text.replace("%user%", tag).replace("%uuid%", playerUuid.toString()),
                            playerUuid,
                            0x3498DB
                    );

                    // Sync LuckPerms ranks & Discord Nickname
                    plugin.getRoleSyncManager().syncRolesForPlayer(playerUuid, discordId);

                    // Notify online player & Give Rewards
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        Player player = Bukkit.getPlayer(playerUuid);
                        if (player != null && player.isOnline()) {
                            String msg = plugin.getConfigManager().getMessage("link-success")
                                    .replace("%discord_user%", tag);
                            player.sendMessage(msg);

                            // Execute Link Rewards if enabled
                            if (plugin.getConfigManager().isRewardsEnabled()) {
                                List<String> commands = plugin.getConfigManager().getRewardCommands();
                                for (String cmd : commands) {
                                    String formattedCmd = cmd.replace("%player%", player.getName());
                                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), formattedCmd);
                                }
                                player.sendMessage(plugin.getConfigManager().getRewardMessage());
                            }
                        }
                    });
                });
            });

        } else if (modalId.equals("syncauth:modal_login_2fa")) {
            String code = event.getValue("code") != null ? event.getValue("code").getAsString().trim() : "";

            plugin.getDatabaseManager().getUserDataByDiscordId(discordId).thenAccept(userData -> {
                if (userData == null) {
                    event.reply(plugin.getConfigManager().getRawMessage("2fa-must-link"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                Player player = Bukkit.getPlayer(userData.getMinecraftUuid());
                if (player == null || !player.isOnline()) {
                    event.reply("❌ " + plugin.getConfigManager().getRawMessage("player-not-found"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                if (!plugin.getAuthManager().isPending2FA(player.getUniqueId())) {
                    event.reply("❌ " + plugin.getConfigManager().getRawMessage("2fa-not-required"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                boolean success = plugin.getAuthManager().process2FAVerification(player, code);
                if (success) {
                    event.reply("✅ " + plugin.getConfigManager().getRawMessage("2fa-success"))
                            .setEphemeral(true)
                            .queue();
                } else {
                    event.reply(plugin.getConfigManager().getRawMessage("2fa-invalid-code"))
                            .setEphemeral(true)
                            .queue();
                }
            });
        }
    }
}
