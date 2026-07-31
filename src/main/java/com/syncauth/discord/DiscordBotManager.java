package com.syncauth.discord;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.discord.embed.PanelEmbedBuilder;
import com.syncauth.discord.listeners.DiscordButtonListener;
import com.syncauth.discord.listeners.DiscordModalListener;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import org.bukkit.Bukkit;

import java.awt.Color;
import java.time.Duration;
import java.util.UUID;
import java.util.logging.Level;

public class DiscordBotManager {

    private final SyncAuthPlugin plugin;
    private JDA jda;
    private boolean ready = false;

    public DiscordBotManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
        preloadJdaClasses();
        startBot();
    }

    private void preloadJdaClasses() {
        String[] classesToPreload = new String[]{
                "net.dv8tion.jda.internal.requests.WebSocketClient",
                "net.dv8tion.jda.internal.requests.WebSocketCode",
                "net.dv8tion.jda.internal.requests.Requester",
                "com.neovisionaries.ws.client.WebSocketThread",
                "com.neovisionaries.ws.client.ReadingThread",
                "com.neovisionaries.ws.client.ListenerManager",
                "com.neovisionaries.ws.client.WebSocketState"
        };
        for (String className : classesToPreload) {
            try {
                Class.forName(className);
            } catch (Throwable ignored) {}
        }
    }

    public void startBot() {
        String token = plugin.getConfigManager().getBotToken();
        if (token == null || token.trim().isEmpty() || token.equalsIgnoreCase("YOUR_BOT_TOKEN_HERE")) {
            plugin.getLogger().warning("Discord bot token is not configured in config.yml. Bot will not start.");
            return;
        }

        try {
            jda = JDABuilder.createDefault(token)
                    .enableIntents(GatewayIntent.GUILD_MEMBERS, GatewayIntent.DIRECT_MESSAGES)
                    .setMemberCachePolicy(MemberCachePolicy.ALL)
                    .setChunkingFilter(ChunkingFilter.ALL)
                    .addEventListeners(
                            new DiscordButtonListener(plugin),
                            new DiscordModalListener(plugin)
                    )
                    .build();

            jda.awaitReady();
            this.ready = true;
            plugin.getLogger().info("Discord Bot logged in successfully as: " + jda.getSelfUser().getAsTag());

            updateBotActivity();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            plugin.getLogger().log(Level.SEVERE, "JDA initialization interrupted", e);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error starting Discord Bot: " + e.getMessage(), e);
        }
    }

    public void updateBotActivity() {
        if (!ready || jda == null) return;
        String rawActivity = plugin.getConfigManager().getBotActivity();
        if (rawActivity == null || rawActivity.isEmpty()) return;

        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        String formattedText = rawActivity
                .replace("%online%", String.valueOf(online))
                .replace("%max%", String.valueOf(max));

        jda.getPresence().setActivity(Activity.playing(formattedText));
    }

    public void sendDirectMessageVerify(String discordId, UUID playerUuid, String code) {
        if (!ready || jda == null || !plugin.getConfigManager().isSendDmOnJoinEnabled()) return;

        jda.retrieveUserById(discordId).queue(user -> {
            if (user == null) return;

            String title = plugin.getConfigManager().getRawMessage("dm-verify-title");
            String desc = plugin.getConfigManager().getRawMessage("dm-verify-desc").replace("%code%", code);
            String btnLabel = plugin.getConfigManager().getRawMessage("dm-verify-button");

            EmbedBuilder embed = new EmbedBuilder();
            embed.setTitle(title);
            embed.setDescription(desc);
            embed.setColor(Color.decode("#5865F2"));
            embed.setThumbnail("https://mc-heads.net/avatar/" + playerUuid.toString());

            Button verifyBtn = Button.success("syncauth:dm_verify:" + playerUuid, btnLabel)
                    .withEmoji(Emoji.fromUnicode("✅"));

            user.openPrivateChannel().queue(channel -> {
                channel.sendMessageEmbeds(embed.build())
                        .setActionRow(verifyBtn)
                        .queue(
                                success -> plugin.getLogger().fine("Sent 2FA DM to Discord user: " + discordId),
                                error -> plugin.getLogger().fine("Could not send DM to user " + discordId + ": " + error.getMessage())
                        );
            });
        });
    }

    public void sendAuditLog(String titleKey, String descKey, MapPlaceholders placeholders, UUID playerUuid, int colorHex) {
        if (!ready || jda == null) return;
        String channelId = plugin.getConfigManager().getAuditLogChannelId();
        if (channelId == null || channelId.isEmpty() || channelId.equalsIgnoreCase("YOUR_LOG_CHANNEL_ID_HERE")) {
            return;
        }

        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) return;

        String title = plugin.getConfigManager().getRawMessage(titleKey);
        String desc = plugin.getConfigManager().getRawMessage(descKey);

        if (placeholders != null) {
            desc = placeholders.apply(desc);
        }

        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle(title);
        embed.setDescription(desc);
        embed.setColor(colorHex);

        if (playerUuid != null) {
            embed.setThumbnail("https://mc-heads.net/avatar/" + playerUuid.toString());
        }

        embed.setFooter(plugin.getConfigManager().getEmbedFooterText());

        channel.sendMessageEmbeds(embed.build()).queue(
                null,
                error -> plugin.getLogger().log(Level.WARNING, "Failed to send Audit Log: " + error.getMessage())
        );
    }

    @FunctionalInterface
    public interface MapPlaceholders {
        String apply(String input);
    }

    public void sendPanel(String channelId) {
        if (!ready || jda == null) {
            plugin.getLogger().warning("Cannot send verification panel because Discord Bot is not connected.");
            return;
        }

        TextChannel channel = jda.getTextChannelById(channelId);
        if (channel == null) {
            plugin.getLogger().warning("Channel ID not found: " + channelId);
            return;
        }

        channel.sendMessage(PanelEmbedBuilder.buildPanelMessage(plugin.getConfigManager())).queue(
                success -> plugin.getLogger().info("SyncAuth Panel sent successfully to channel: " + channel.getName()),
                error -> plugin.getLogger().log(Level.SEVERE, "Failed to send embed panel: " + error.getMessage(), error)
        );
    }

    public Guild getGuild() {
        if (!ready || jda == null) return null;
        String guildId = plugin.getConfigManager().getGuildId();
        if (guildId == null || guildId.isEmpty()) return null;
        return jda.getGuildById(guildId);
    }

    public boolean isReady() {
        return ready && jda != null && jda.getStatus() == JDA.Status.CONNECTED;
    }

    public void shutdown() {
        this.ready = false;
        if (jda != null) {
            try {
                jda.shutdown();
                if (!jda.awaitShutdown(Duration.ofSeconds(2))) {
                    jda.shutdownNow();
                }
                if (jda.getHttpClient() != null) {
                    jda.getHttpClient().connectionPool().evictAll();
                    jda.getHttpClient().dispatcher().executorService().shutdown();
                }
                plugin.getLogger().info("Discord bot shut down gracefully.");
            } catch (Exception e) {
                try {
                    jda.shutdownNow();
                } catch (Exception ignored) {}
                plugin.getLogger().log(Level.FINE, "Minor disconnect notice while shutting down Discord Bot.");
            }
        }
    }
}
