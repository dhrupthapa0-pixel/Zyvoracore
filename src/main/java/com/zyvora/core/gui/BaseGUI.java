package com.zyvora.core.gui;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Base GUI Class
 *
 * Abstract base class for creating inventory-based GUIs.
 * Handles item placement, click events, and GUI lifecycle.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public abstract class BaseGUI implements Listener {

    protected final ZyvoraCore plugin;
    protected final Player player;
    protected final String title;
    protected final int rows;
    protected Inventory inventory;
    protected Map<Integer, GUIItem> items;

    /**
     * Create a new base GUI.
     *
     * @param plugin The plugin instance
     * @param player The player viewing the GUI
     * @param title The GUI title
     * @param rows The number of rows (must be 1-6)
     */
    public BaseGUI(ZyvoraCore plugin, Player player, String title, int rows) {
        this.plugin = plugin;
        this.player = player;
        this.title = ColorUtil.colorize(title);
        this.rows = Math.max(1, Math.min(rows, 6)); // Clamp between 1 and 6
        this.items = new HashMap<>();
    }

    /**
     * Create and display the GUI.
     */
    public void open() {
        this.inventory = Bukkit.createInventory(null, this.rows * 9, this.title);
        build();
        populateInventory();
        this.player.openInventory(this.inventory);
        this.plugin.getServer().getPluginManager().registerEvents(this, this.plugin);
    }

    /**
     * Close the GUI.
     */
    public void close() {
        this.player.closeInventory();
    }

    /**
     * Build the GUI (to be implemented by subclasses).
     */
    protected abstract void build();

    /**
     * Add an item to the GUI.
     *
     * @param slot The inventory slot (0-53)
     * @param item The GUIItem to add
     */
    protected void setItem(int slot, GUIItem item) {
        if (slot < 0 || slot >= this.rows * 9) {
            ZyvoraCore.getLogger().warning("Invalid slot: " + slot);
            return;
        }
        this.items.put(slot, item);
    }

    /**
     * Populate the inventory with items.
     */
    private void populateInventory() {
        for (Map.Entry<Integer, GUIItem> entry : this.items.entrySet()) {
            this.inventory.setItem(entry.getKey(), entry.getValue().getItemStack());
        }
    }

    /**
     * Handle inventory click events.
     *
     * @param event The inventory click event
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getInventory().equals(this.inventory)) {
            return;
        }

        event.setCancelled(true);

        int slot = event.getRawSlot();
        GUIItem item = this.items.get(slot);

        if (item != null) {
            item.handleClick(event);
        }
    }

    /**
     * Get the inventory.
     *
     * @return The Inventory
     */
    public Inventory getInventory() {
        return this.inventory;
    }

    /**
     * Get the player viewing this GUI.
     *
     * @return The Player
     */
    public Player getPlayer() {
        return this.player;
    }
}
