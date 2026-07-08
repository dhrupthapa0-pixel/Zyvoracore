package com.zyvora.core.warp;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.gui.BaseGUI;
import com.zyvora.core.gui.GUIItem;
import com.zyvora.core.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Warps GUI
 *
 * Displays all server warps in an inventory GUI.
 */
public class WarpsGUI extends BaseGUI {

    private final WarpManager warpManager;
    private List<WarpManager.Warp> warps;

    /**
     * Create a new warps GUI.
     *
     * @param plugin The plugin instance
     * @param player The player
     * @param warpManager The warp manager
     */
    public WarpsGUI(ZyvoraCore plugin, Player player, WarpManager warpManager) {
        super(plugin, player, "&b&lServer Warps", 4);
        this.warpManager = warpManager;
        this.warps = new ArrayList<>();
    }

    @Override
    protected void build() {
        // Load warps asynchronously
        this.warpManager.getWarps(warps -> {
            this.warps = warps;
            populateWarps();
        });
    }

    /**
     * Populate the GUI with warp items.
     */
    private void populateWarps() {
        int slot = 0;
        for (WarpManager.Warp warp : this.warps) {
            if (slot >= this.rows * 9 - 1) break;

            ItemStack item = createWarpItem(warp);
            this.setItem(slot, new GUIItem(item, event -> {
                // Teleport to warp
                Location location = warp.toLocation();
                if (location != null) {
                    this.player.teleport(location);
                    this.player.sendMessage(ColorUtil.colorize("&aTeleported to warp: &6" + warp.getName()));
                    this.close();
                } else {
                    this.player.sendMessage(ColorUtil.colorize("&cWorld not found for warp: " + warp.getName()));
                }
            }));
            slot++;
        }

        // Add close button
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeItem.getItemMeta();
        if (closeMeta != null) {
            closeMeta.setDisplayName(ColorUtil.colorize("&cClose"));
            closeItem.setItemMeta(closeMeta);
        }
        this.setItem(this.rows * 9 - 1, new GUIItem(closeItem, event -> this.close()));
    }

    /**
     * Create an item stack for a warp.
     *
     * @param warp The warp
     * @return The item stack
     */
    private ItemStack createWarpItem(WarpManager.Warp warp) {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize("&6" + warp.getName()));

            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.colorize("&7World: &f" + warp.getWorld()));
            lore.add(ColorUtil.colorize("&7X: &f" + String.format("%.2f", warp.getX())));
            lore.add(ColorUtil.colorize("&7Y: &f" + String.format("%.2f", warp.getY())));
            lore.add(ColorUtil.colorize("&7Z: &f" + String.format("%.2f", warp.getZ())));
            lore.add("");
            lore.add(ColorUtil.colorize("&eClick to teleport"));

            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }
}
