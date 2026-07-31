package com.syncauth.commands;

import com.syncauth.SyncAuthPlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

public class SyncAuthAdminCommand implements CommandExecutor, TabCompleter {

    private final SyncAuthPlugin plugin;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    public SyncAuthAdminCommand(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {

        // Alias check: /hesapbilgi
        if (label.equalsIgnoreCase("hesapbilgi")) {
            OfflinePlayer targetPlayer = (sender instanceof Player p) ? p : null;
            if (args.length > 0) {
                if (!sender.hasPermission("syncauth.admin")) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                    return true;
                }
                targetPlayer = Bukkit.getOfflinePlayer(args[0]);
            }

            if (targetPlayer == null || (!targetPlayer.hasPlayedBefore() && !targetPlayer.isOnline())) {
                sender.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
                return true;
            }

            showAccountInfo(sender, targetPlayer);
            return true;
        }

        // Standard /syncauth admin command
        if (!sender.hasPermission("syncauth.admin")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("info")) {
            if (args.length < 2) {
                sender.sendMessage("§cKullanım: /syncauth info <oyuncu>");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            showAccountInfo(sender, target);
            return true;
        }

        if (sub.equals("sendpanel")) {
            String channelId = args.length > 1 ? args[1] : plugin.getConfigManager().getPanelChannelId();
            if (channelId == null || channelId.isEmpty() || channelId.equals("YOUR_CHANNEL_ID_HERE")) {
                sender.sendMessage("§cLütfen geçerli bir Discord Kanal ID'si girin veya config.yml dosyasında belirtin.");
                return true;
            }

            plugin.getDiscordBotManager().sendPanel(channelId);
            sender.sendMessage("§aDoğrulama embed paneli kanala gönderiliyor. Kanal ID: §e" + channelId);
            return true;
        }

        if (sub.equals("reload")) {
            plugin.getConfigManager().reloadConfig();
            plugin.getDiscordBotManager().shutdown();
            plugin.getDiscordBotManager().startBot();
            sender.sendMessage(plugin.getConfigManager().getMessage("reloaded"));
            return true;
        }

        if (sub.equals("admin") || sub.equals("unlink") || sub.equals("2fa") || sub.equals("nick")) {
            // Check sub arguments: /syncauth admin <2fa|unlink|nick> <player>
            String action = sub;
            int playerArgIndex = 1;

            if (sub.equals("admin") && args.length > 1) {
                action = args[1].toLowerCase();
                playerArgIndex = 2;
            }

            if (args.length <= playerArgIndex) {
                sender.sendMessage("§cKullanım: /syncauth admin <2fa|unlink|nick> <oyuncu>");
                return true;
            }

            String targetName = args[playerArgIndex];
            OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
            if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
                sender.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
                return true;
            }

            if (action.equals("unlink")) {
                plugin.getDatabaseManager().deleteUserData(target.getUniqueId()).thenAccept(success -> {
                    if (success) {
                        sender.sendMessage(plugin.getConfigManager().getMessage("unlinked-success")
                                .replace("%player%", targetName));
                    } else {
                        sender.sendMessage("§cOyuncunun bağlı bir Discord hesabı bulunamadı.");
                    }
                });
                return true;
            }

            if (action.equals("2fa")) {
                plugin.getDatabaseManager().getUserData(target.getUniqueId()).thenAccept(userData -> {
                    if (userData == null) {
                        sender.sendMessage("§cOyuncu henüz Discord hesabını bağlamamış.");
                        return;
                    }

                    boolean newState = !userData.isTwoFactorEnabled();
                    userData.setTwoFactorEnabled(newState);

                    plugin.getDatabaseManager().saveUserData(userData).thenRun(() -> {
                        String statusStr = newState ? "§aETKİNLEŞTİRİLDİ" : "§cDEVRE DİŞİ BIKARILDI";
                        sender.sendMessage("§e" + targetName + " §aoyuncusunun 2FA durumu: " + statusStr);
                    });
                });
                return true;
            }

            if (action.equals("nick")) {
                plugin.getDatabaseManager().getUserData(target.getUniqueId()).thenAccept(userData -> {
                    if (userData == null) {
                        sender.sendMessage("§cOyuncu henüz Discord hesabını bağlamamış.");
                        return;
                    }

                    plugin.getRoleSyncManager().syncRolesForPlayer(target.getUniqueId(), userData.getDiscordId());
                    sender.sendMessage("§e" + targetName + " §aoyuncusunun Discord takma adı (nickname) yenileniyor.");
                });
                return true;
            }
        }

        sendHelp(sender);
        return true;
    }

    private void showAccountInfo(CommandSender sender, OfflinePlayer target) {
        plugin.getDatabaseManager().getUserData(target.getUniqueId()).thenAccept(userData -> {
            sender.sendMessage("§b§m----------------------------------------------------");
            sender.sendMessage("  §f§l◆ OYUN CU HESAP BİLGİSİ ◆");
            sender.sendMessage("  §7Oyuncu: §e" + target.getName());

            if (userData == null) {
                sender.sendMessage("  §7Eşleşme Durumu: §c✘ EŞLEŞTİRİLMEDİ");
                sender.sendMessage("  §72FA Durumu: §cKİLİTLİ / PASİF");
            } else {
                sender.sendMessage("  §7Eşleşme Durumu: §a✔ EŞLEŞTİRİLDİ");
                sender.sendMessage("  §7Discord ID: §e" + userData.getDiscordId());
                sender.sendMessage("  §72FA Koruması: " + (userData.isTwoFactorEnabled() ? "§aETKİN" : "§cDEVRE DİŞİ"));
                sender.sendMessage("  §7Eşleşme Tarihi: §f" + dateFormat.format(new Date(userData.getCreatedAt())));

                if (sender.hasPermission("syncauth.admin")) {
                    String ip = userData.getLastIp();
                    sender.sendMessage("  §7Son IP Adresi: §f" + (ip != null && !ip.isEmpty() ? ip : "Bilinmiyor"));
                }
            }
            sender.sendMessage("§b§m----------------------------------------------------");
        });
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§b=== SyncAuth Admin Komutları ===");
        sender.sendMessage("§e/syncauth sendpanel [channel_id] §7- Doğrulama panelini Discord'a gönderir");
        sender.sendMessage("§e/syncauth reload §7- Konfigürasyon ve Discord botunu yeniler");
        sender.sendMessage("§e/syncauth info <oyuncu> §7- Oyuncunun hesap ve 2FA detaylarını gösterir");
        sender.sendMessage("§e/syncauth admin 2fa <oyuncu> §7- Oyuncunun 2FA durumunu sıfırlar/değiştirir");
        sender.sendMessage("§e/syncauth admin unlink <oyuncu> §7- Oyuncunun Discord bağını siler");
        sender.sendMessage("§e/syncauth admin nick <oyuncu> §7- Oyuncunun Discord takma adını yeniler");
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("syncauth.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            for (String sub : Arrays.asList("sendpanel", "reload", "info", "admin", "unlink", "2fa", "nick")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            List<String> completions = new ArrayList<>();
            for (String sub : Arrays.asList("2fa", "unlink", "nick")) {
                if (sub.startsWith(args[1].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }

        if ((args.length == 2 && Arrays.asList("info", "unlink", "2fa", "nick").contains(args[0].equalsIgnoreCase("admin") ? "" : args[0].toLowerCase())) || args.length == 3) {
            return null; // Bukkit default online player completion
        }

        return List.of();
    }
}
