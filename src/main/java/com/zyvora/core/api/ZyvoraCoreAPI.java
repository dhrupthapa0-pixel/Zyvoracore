package com.zyvora.core.api;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import com.zyvora.core.permission.PermissionManager;
import com.zyvora.core.rank.RankManager;
import org.bukkit.entity.Player;

/**
 * ZyvoraCore Public API
 *
 * Provides external access to core plugin functionality for developers.
 * Allows third-party plugins to integrate with ZyvoraCore.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class ZyvoraCoreAPI {

    private final ZyvoraCore plugin;

    /**
     * Create a new ZyvoraCore API instance.
     *
     * @param plugin The plugin instance
     */
    public ZyvoraCoreAPI(ZyvoraCore plugin) {
        this.plugin = plugin;
    }

    /**
     * Get the database manager.
     *
     * @return The DatabaseManager instance
     */
    public DatabaseManager getDatabaseManager() {
        return this.plugin.getDatabaseManager();
    }

    /**
     * Get the permission manager.
     *
     * @return The PermissionManager instance
     */
    public PermissionManager getPermissionManager() {
        return this.plugin.getPermissionManager();
    }

    /**
     * Get the rank manager.
     *
     * @return The RankManager instance
     */
    public RankManager getRankManager() {
        return this.plugin.getRankManager();
    }

    /**
     * Check if a player has a permission.
     *
     * @param player The player
     * @param permission The permission node
     * @return True if the player has the permission
     */
    public boolean hasPermission(Player player, String permission) {
        return this.plugin.getPermissionManager().hasPermission(player, permission);
    }

    /**
     * Get a player's rank.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getPlayerRank(Player player, RankManager.RankCallback callback) {
        this.plugin.getRankManager().getPlayerRank(player, callback);
    }

    /**
     * Set a player's rank.
     *
     * @param player The player
     * @param rankName The rank name
     */
    public void setPlayerRank(Player player, String rankName) {
        this.plugin.getRankManager().setPlayerRank(player, rankName);
    }
}
