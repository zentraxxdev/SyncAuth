package com.syncauth.gui;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.database.models.UserData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GuiManager {

    private final SyncAuthPlugin plugin;

    public GuiManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public void openMenu(Player player) {
        String title = plugin.getConfigManager().getGuiTitle();
        Inventory inv = Bukkit.createInventory(new SyncAuthMenuHolder(), 27, title);

        // Fill background with gray stained glass panes
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        plugin.getDatabaseManager().getUserData(player.getUniqueId()).thenAccept(userData -> {
            boolean isLinked = (userData != null);
            boolean is2FA = (userData != null && userData.isTwoFactorEnabled());
            String discordId = isLinked ? userData.getDiscordId() : "";

            // Slot 11: Link Item (Emerald)
            ItemStack linkItem = createItem(
                    Material.EMERALD,
                    plugin.getConfigManager().getGuiLinkName(),
                    plugin.getConfigManager().getGuiLinkLore()
            );
            inv.setItem(11, linkItem);

            // Slot 13: Status Item (Paper)
            List<String> statusLore = new ArrayList<>();
            if (isLinked) {
                statusLore.add(plugin.getConfigManager().getGuiStatusLinked());
                statusLore.add("§7• Discord ID: §e" + discordId);
            } else {
                statusLore.add(plugin.getConfigManager().getGuiStatusUnlinked());
            }
            ItemStack statusItem = createItem(
                    Material.PAPER,
                    plugin.getConfigManager().getGuiStatusName(),
                    statusLore
            );
            inv.setItem(13, statusItem);

            // Slot 15: 2FA Toggle Item (Iron Bars)
            List<String> twoFaLore;
            if (!isLinked) {
                twoFaLore = plugin.getConfigManager().getGui2faLockedLore();
            } else if (is2FA) {
                twoFaLore = plugin.getConfigManager().getGui2faActiveLore();
            } else {
                twoFaLore = plugin.getConfigManager().getGui2faInactiveLore();
            }
            ItemStack twoFaItem = createItem(
                    Material.IRON_BARS,
                    plugin.getConfigManager().getGui2faName(),
                    twoFaLore
            );
            inv.setItem(15, twoFaItem);

            // Open inventory on main thread
            Bukkit.getScheduler().runTask(plugin, () -> player.openInventory(inv));
        });
    }

    private ItemStack createItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createItem(Material material, String name, String... loreLines) {
        return createItem(material, name, List.of(loreLines));
    }
}
