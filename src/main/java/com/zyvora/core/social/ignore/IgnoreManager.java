package com.zyvora.core.social.ignore;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ignore Manager
 *
 * Manages player ignore lists to block communication from other players.
 * Provides adding, removing, and checking ignore status.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class IgnoreManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, List<String>> ignoreCache;
    private final Object cacheLock = new Object();

    private int maxIgnores;

    /**
     * Create a new ignore manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public IgnoreManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.ignoreCache = new HashMap<>();
    }

    /**
     * Initialize the ignore manager.
     */
    public void initialize() {
        loadConfig();
        createIgnoreTables();
    }

    /**
     * Load configuration.
     */
    private void loadConfig() {
        var config = this.plugin.getConfigManager().getMainConfig();
        this.maxIgnores = config.getInt("social.max-ignores", 100);
    }

    /**
     * Create ignore-related database tables.
     */
    private void createIgnoreTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS ignore_list (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "player_uuid VARCHAR(36) NOT NULL, " +
                             "ignored_uuid VARCHAR(36) NOT NULL, " +
                             "reason VARCHAR(256), " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "UNIQUE(player_uuid, ignored_uuid), " +
                             "FOREIGN KEY(player_uuid) REFERENCES players(uuid), " +
                             "FOREIGN KEY(ignored_uuid) REFERENCES players(uuid)" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Ignore tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create ignore tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Ignore a player.
     *
     * @param player The player
     * @param ignoredUuid The UUID of the player to ignore
     * @param reason The reason (optional)
     * @param callback The callback to handle the result
     */
    public void ignorePlayer(Player player, UUID ignoredUuid, String reason, IgnorePlayerCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String ignoredUuidStr = ignoredUuid.toString();

        if (playerUuid.equals(ignoredUuidStr)) {
            callback.onComplete(false, "You cannot ignore yourself");
            return;
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement countStatement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM ignore_list WHERE player_uuid = ?");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO ignore_list (player_uuid, ignored_uuid, reason) VALUES (?, ?, ?)")) {

                    countStatement.setString(1, playerUuid);
                    ResultSet resultSet = countStatement.executeQuery();

                    if (resultSet.next() && resultSet.getInt("count") >= maxIgnores) {
                        callback.onComplete(false, "You have reached the maximum ignore list size (" + maxIgnores + ")");
                        return;
                    }

                    insertStatement.setString(1, playerUuid);
                    insertStatement.setString(2, ignoredUuidStr);
                    insertStatement.setString(3, reason);
                    insertStatement.executeUpdate();

                    synchronized (cacheLock) {
                        ignoreCache.computeIfAbsent(playerUuid, k -> new ArrayList<>())
                                .add(ignoredUuidStr);
                    }

                    callback.onComplete(true, "Player ignored successfully!");

                } catch (SQLException e) {
                    if (e.getMessage().contains("UNIQUE constraint failed")) {
                        callback.onComplete(false, "This player is already ignored");
                    } else {
                        ZyvoraCore.getLogger().error("Failed to ignore player:");
                        e.printStackTrace();
                        callback.onComplete(false, "Database error");
                    }
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Unignore a player.
     *
     * @param player The player
     * @param ignoredUuid The UUID of the player to unignore
     * @param callback The callback to handle the result
     */
    public void unignorePlayer(Player player, UUID ignoredUuid, UnignorePlayerCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String ignoredUuidStr = ignoredUuid.toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM ignore_list WHERE player_uuid = ? AND ignored_uuid = ?")) {

                    statement.setString(1, playerUuid);
                    statement.setString(2, ignoredUuidStr);
                    int deleted = statement.executeUpdate();

                    if (deleted > 0) {
                        synchronized (cacheLock) {
                            List<String> ignores = ignoreCache.get(playerUuid);
                            if (ignores != null) {
                                ignores.remove(ignoredUuidStr);
                            }
                        }
                        callback.onComplete(true, "Player unignored successfully!");
                    } else {
                        callback.onComplete(false, "Player not in ignore list");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to unignore player:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Check if a player is ignored.
     *
     * @param player The player
     * @param checkedUuid The UUID of the player to check
     * @param callback The callback to handle the result
     */
    public void isIgnored(Player player, UUID checkedUuid, IsIgnoredCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String checkedUuidStr = checkedUuid.toString();

        // Check cache first
        synchronized (this.cacheLock) {
            List<String> ignores = this.ignoreCache.get(playerUuid);
            if (ignores != null) {
                callback.onComplete(ignores.contains(checkedUuidStr));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM ignore_list WHERE player_uuid = ? AND ignored_uuid = ?")) {

                    statement.setString(1, playerUuid);
                    statement.setString(2, checkedUuidStr);
                    ResultSet resultSet = statement.executeQuery();

                    boolean isIgnored = false;
                    if (resultSet.next() && resultSet.getInt("count") > 0) {
                        isIgnored = true;
                    }

                    callback.onComplete(isIgnored);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to check ignore status:");
                    e.printStackTrace();
                    callback.onComplete(false);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a player's ignore list.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getIgnoreList(Player player, GetIgnoreListCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.ignoreCache.containsKey(playerUuid)) {
                callback.onComplete(new ArrayList<>(this.ignoreCache.get(playerUuid)));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT ignored_uuid FROM ignore_list WHERE player_uuid = ? ORDER BY created_at DESC")) {

                    statement.setString(1, playerUuid);
                    ResultSet resultSet = statement.executeQuery();

                    List<String> ignores = new ArrayList<>();
                    while (resultSet.next()) {
                        ignores.add(resultSet.getString("ignored_uuid"));
                    }

                    synchronized (cacheLock) {
                        ignoreCache.put(playerUuid, ignores);
                    }

                    callback.onComplete(ignores);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get ignore list:");
                    e.printStackTrace();
                    callback.onComplete(new ArrayList<>());
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Clear the ignore cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.ignoreCache.clear();
        }
    }

    /**
     * Get the maximum ignores.
     *
     * @return The maximum ignores
     */
    public int getMaxIgnores() {
        return this.maxIgnores;
    }

    /**
     * Callback for ignoring a player.
     */
    public interface IgnorePlayerCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for unignoring a player.
     */
    public interface UnignorePlayerCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for checking ignore status.
     */
    public interface IsIgnoredCallback {
        void onComplete(boolean isIgnored);
    }

    /**
     * Callback for getting ignore list.
     */
    public interface GetIgnoreListCallback {
        void onComplete(List<String> ignores);
    }
}
