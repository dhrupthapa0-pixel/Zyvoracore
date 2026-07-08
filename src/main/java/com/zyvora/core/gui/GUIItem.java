package com.zyvora.core.gui;

import com.zyvora.core.util.ColorUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * GUI Item
 *
 * Represents a clickable item in a GUI with an associated action.
 */
public class GUIItem {

    private final ItemStack itemStack;
    private final GUIClickListener clickListener;

    /**
     * Create a new GUI item.
     *
     * @param itemStack The item to display
     * @param clickListener The listener to handle clicks
     */
    public GUIItem(ItemStack itemStack, GUIClickListener clickListener) {
        this.itemStack = itemStack;
        this.clickListener = clickListener;
    }

    /**
     * Get the item stack.
     *
     * @return The ItemStack
     */
    public ItemStack getItemStack() {
        return this.itemStack;
    }

    /**
     * Handle a click event.
     *
     * @param event The inventory click event
     */
    public void handleClick(InventoryClickEvent event) {
        if (this.clickListener != null) {
            this.clickListener.onClick(event);
        }
    }

    /**
     * Listener interface for GUI item clicks.
     */
    @FunctionalInterface
    public interface GUIClickListener {
        void onClick(InventoryClickEvent event);
    }
}
