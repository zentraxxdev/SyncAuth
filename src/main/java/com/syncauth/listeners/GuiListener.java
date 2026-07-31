package com.syncauth.listeners;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.gui.SyncAuthMenuHolder;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class GuiListener implements Listener {

    private final SyncAuthPlugin plugin;

    public GuiListener(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory() != null && event.getInventory().getHolder() instanceof SyncAuthMenuHolder) {
            // Cancel all click actions inside or involving this GUI
            event.setCancelled(true);

            if (!(event.getWhoClicked() instanceof Player player)) {
                return;
            }

            // Only process click actions on the top inventory GUI items
            if (event.getClickedInventory() == null || !(event.getClickedInventory().getHolder() instanceof SyncAuthMenuHolder)) {
                return;
            }

            int slot = event.getSlot();

            // Slot 11: Emerald - Link Account
            if (slot == 11) {
                player.closeInventory();

                plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
                    if (userData != null) {
                        player.sendMessage(plugin.getConfigManager().getMessage("link-already-linked"));
                        return;
                    }

                    String code = plugin.getCodeManager().generateLinkCode(player.getUniqueId());
                    int seconds = plugin.getConfigManager().getCodeExpirationSeconds();

                    String codeMessage = plugin.getConfigManager().getRawMessage("link-code-message")
                            .replace("%code%", code)
                            .replace("%seconds%", String.valueOf(seconds));

                    player.sendMessage("");
                    player.sendMessage(codeMessage);
                    player.sendMessage("");

                    try {
                        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
                    } catch (Exception ignored) {}
                });
            }

            // Slot 15: Iron Bars - 2FA Toggle
            if (slot == 15) {
                plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
                    if (userData == null) {
                        player.closeInventory();
                        player.sendMessage(plugin.getConfigManager().getMessage("2fa-must-link"));
                        try {
                            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                        } catch (Exception ignored) {}
                        return;
                    }

                    boolean newState = !userData.isTwoFactorEnabled();
                    userData.setTwoFactorEnabled(newState);

                    plugin.getDatabaseManager().saveUserData(userData).thenRun(() -> {
                        String msgKey = newState ? "2fa-enabled" : "2fa-disabled";
                        player.sendMessage(plugin.getConfigManager().getMessage(msgKey));

                        // Refresh GUI menu
                        plugin.getGuiManager().openMenu(player);

                        try {
                            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
                        } catch (Exception ignored) {}
                    });
                });
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory() != null && event.getInventory().getHolder() instanceof SyncAuthMenuHolder) {
            event.setCancelled(true);
        }
    }
}
