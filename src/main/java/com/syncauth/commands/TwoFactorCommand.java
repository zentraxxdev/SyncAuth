package com.syncauth.commands;

import com.syncauth.SyncAuthPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TwoFactorCommand implements CommandExecutor, TabCompleter {

    private final SyncAuthPlugin plugin;

    public TwoFactorCommand(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be executed by players.");
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("verify")) {
            if (!plugin.getAuthManager().isPending2FA(player.getUniqueId())) {
                player.sendMessage(plugin.getConfigManager().getMessage("2fa-not-required"));
                return true;
            }

            if (args.length < 2) {
                player.sendMessage(plugin.getConfigManager().getMessage("2fa-invalid-code"));
                return true;
            }

            String code = args[1].trim();
            boolean success = plugin.getAuthManager().process2FAVerification(player, code);
            if (!success) {
                player.sendMessage(plugin.getConfigManager().getMessage("2fa-invalid-code"));
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("toggle")) {
            plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
                if (userData == null) {
                    player.sendMessage(plugin.getConfigManager().getMessage("2fa-must-link"));
                    return;
                }

                boolean newState = !userData.isTwoFactorEnabled();
                userData.setTwoFactorEnabled(newState);

                plugin.getDatabaseManager().saveUserData(userData).thenRun(() -> {
                    String msgKey = newState ? "2fa-enabled" : "2fa-disabled";
                    player.sendMessage(plugin.getConfigManager().getMessage(msgKey));
                });
            });
            return true;
        }

        // Status view
        plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
            if (userData == null) {
                player.sendMessage(plugin.getConfigManager().getMessage("2fa-must-link"));
                return;
            }

            String status = userData.isTwoFactorEnabled() ? "&aENABLED" : "&cDISABLED";
            player.sendMessage(plugin.getConfigManager().getMessage("prefix") +
                    "&72FA Status: " + status + " &7(Discord ID: &e" + userData.getDiscordId() + "&7)");
        });

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            for (String sub : Arrays.asList("verify", "toggle", "status")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        return List.of();
    }
}
