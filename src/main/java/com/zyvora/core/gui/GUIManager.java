package com.zyvora.core.gui;

import com.zyvora.core.ZyvoraCore;
import org.bukkit.entity.Player;

/**
 * GUI Manager
 *
 * Manages GUI instances and provides utilities for creating GUIs.
 */
public class GUIManager {

    private final ZyvoraCore plugin;

    /**
     * Create a new GUI manager.
     *
     * @param plugin The plugin instance
     */
    public GUIManager(ZyvoraCore plugin) {
        this.plugin = plugin;
    }

    /**
     * Get the plugin instance.
     *
     * @return The ZyvoraCore plugin
     */
    public ZyvoraCore getPlugin() {
        return this.plugin;
    }
}
