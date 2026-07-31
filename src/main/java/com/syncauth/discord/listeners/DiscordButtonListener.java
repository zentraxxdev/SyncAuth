package com.syncauth.discord.listeners;

import com.syncauth.SyncAuthPlugin;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.modals.Modal;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class DiscordButtonListener extends ListenerAdapter {

    private final SyncAuthPlugin plugin;

    public DiscordButtonListener(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        String buttonId = event.getComponentId();

        if (buttonId.startsWith("syncauth:dm_verify:")) {
            String uuidStr = buttonId.substring("syncauth:dm_verify:".length());
            try {
                UUID playerUuid = UUID.fromString(uuidStr);
                Player player = Bukkit.getPlayer(playerUuid);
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

                String code = plugin.getCodeManager().get2FACode(player.getUniqueId());
                if (code == null) {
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

            } catch (Exception e) {
                event.reply("❌ Verification request failed.").setEphemeral(true).queue();
            }
            return;
        }

        if (buttonId.equals("syncauth:link")) {
            TextInput codeInput = TextInput.create("code", plugin.getConfigManager().getButtonLinkLabel(), TextInputStyle.SHORT)
                    .setPlaceholder("Enter 6-digit code")
                    .setMinLength(6)
                    .setMaxLength(6)
                    .setRequired(true)
                    .build();

            Modal modal = Modal.create("syncauth:modal_link", plugin.getConfigManager().getButtonLinkLabel())
                    .addActionRow(codeInput)
                    .build();

            event.replyModal(modal).queue();

        } else if (buttonId.equals("syncauth:toggle_2fa")) {
            String discordId = event.getUser().getId();

            plugin.getDatabaseManager().getUserDataByDiscordId(discordId).thenAccept(userData -> {
                if (userData == null) {
                    event.reply(plugin.getConfigManager().getRawMessage("2fa-must-link"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                boolean newState = !userData.isTwoFactorEnabled();
                userData.setTwoFactorEnabled(newState);

                plugin.getDatabaseManager().saveUserData(userData).thenRun(() -> {
                    String msgPath = newState ? "2fa-enabled" : "2fa-disabled";
                    event.reply(plugin.getConfigManager().getRawMessage(msgPath))
                            .setEphemeral(true)
                            .queue();

                    final String statusText = newState ? "ENABLED" : "DISABLED";
                    plugin.getDiscordBotManager().sendAuditLog(
                            "audit-2fa-toggle-title",
                            "audit-2fa-toggle-desc",
                            text -> text.replace("%user%", event.getUser().getAsTag()).replace("%status%", statusText),
                            userData.getMinecraftUuid(),
                            newState ? 0x3498DB : 0xE67E22
                    );
                });
            });

        } else if (buttonId.equals("syncauth:login_2fa")) {
            String discordId = event.getUser().getId();

            plugin.getDatabaseManager().getUserDataByDiscordId(discordId).thenAccept(userData -> {
                if (userData == null) {
                    event.reply(plugin.getConfigManager().getRawMessage("2fa-must-link"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                if (!userData.isTwoFactorEnabled()) {
                    event.reply("❌ " + plugin.getConfigManager().getRawMessage("2fa-must-link"))
                            .setEphemeral(true)
                            .queue();
                    return;
                }

                TextInput codeInput = TextInput.create("code", plugin.getConfigManager().getButtonLogin2faLabel(), TextInputStyle.SHORT)
                        .setPlaceholder("Enter 6-digit code")
                        .setMinLength(6)
                        .setMaxLength(6)
                        .setRequired(true)
                        .build();

                Modal modal = Modal.create("syncauth:modal_login_2fa", plugin.getConfigManager().getButtonLogin2faLabel())
                        .addActionRow(codeInput)
                        .build();

                event.replyModal(modal).queue();
            });
        }
    }
}
