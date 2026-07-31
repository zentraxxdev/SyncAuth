package com.syncauth.discord.embed;

import com.syncauth.config.ConfigManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;

import java.awt.Color;

public class PanelEmbedBuilder {

    public static MessageCreateData buildPanelMessage(ConfigManager config) {
        EmbedBuilder embed = new EmbedBuilder();
        embed.setTitle(config.getEmbedTitle());
        embed.setDescription(config.getEmbedDescription());

        try {
            embed.setColor(Color.decode(config.getEmbedColor()));
        } catch (NumberFormatException e) {
            embed.setColor(Color.decode("#5865F2"));
        }

        String thumb = config.getEmbedThumbnailUrl();
        if (thumb != null && !thumb.trim().isEmpty()) {
            embed.setThumbnail(thumb);
        }

        embed.setFooter(config.getEmbedFooterText());

        Button linkBtn = Button.primary("syncauth:link", config.getButtonLinkLabel())
                .withEmoji(Emoji.fromUnicode("🔗"));
        Button toggle2faBtn = Button.secondary("syncauth:toggle_2fa", config.getButtonToggle2faLabel())
                .withEmoji(Emoji.fromUnicode("🔐"));
        Button login2faBtn = Button.success("syncauth:login_2fa", config.getButtonLogin2faLabel())
                .withEmoji(Emoji.fromUnicode("✅"));

        return new MessageCreateBuilder()
                .setEmbeds(embed.build())
                .setActionRow(linkBtn, toggle2faBtn, login2faBtn)
                .build();
    }
}
