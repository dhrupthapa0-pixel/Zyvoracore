package com.zyvora.core.home;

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
 * Homes GUI
 *
 * Displays a player's homes in an inventory GUI.
 */
public class HomesGUI extends BaseGUI {

    private final HomeManager homeManager;
    private List<HomeManager.PlayerHome> homes;

    /**
     * Create a new homes GUI.
     *
     * @param plugin The plugin instance
     * @param player The player
     * @param homeManager The home manager
     */
    public HomesGUI(ZyvoraCore plugin, Player player, HomeManager homeManager) {
        super(plugin, player, "&b&lYour Homes", 3);
        this.homeManager = homeManager;
        this.homes = new ArrayList<>();
    }

    @Override
    protected void build() {
        // Load homes asynchronously
        this.homeManager.getHomes(this.player, homes -> {
            this.homes = homes;
            populateHomes();
        });
    }

    /**
     * Populate the GUI with home items.
     */
    private void populateHomes() {
        int slot = 0;
        for (HomeManager.PlayerHome home : this.homes) {
            if (slot >= this.rows * 9) break;

            ItemStack item = createHomeItem(home);
            this.setItem(slot, new GUIItem(item, event -> {
                // Teleport to home
                Location location = home.toLocation();
                if (location != null) {
                    this.player.teleport(location);
                    this.player.sendMessage(ColorUtil.colorize("&aTeleported to home: &6" + home.getName()));
                    this.close();
                } else {
                    this.player.sendMessage(ColorUtil.colorize("&cWorld not found for home: " + home.getName()));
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
     * Create an item stack for a home.
     *
     * @param home The home
     * @return The item stack
     */
    private ItemStack createHomeItem(HomeManager.PlayerHome home) {
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize("&6" + home.getName()));

            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.colorize("&7World: &f" + home.getWorld()));
            lore.add(ColorUtil.colorize("&7X: &f" + String.format("%.2f", home.getX())));
            lore.add(ColorUtil.colorize("&7Y: &f" + String.format("%.2f", home.getY())));
            lore.add(ColorUtil.colorize("&7Z: &f" + String.format("%.2f", home.getZ())));
            lore.add("");
            lore.add(ColorUtil.colorize("&eClick to teleport"));

            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }
}
