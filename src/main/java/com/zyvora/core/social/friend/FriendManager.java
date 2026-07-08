package com.zyvora.core.social.friend;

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
 * Friend Manager
 *
 * Manages player friendships with add, remove, and list functionality.
 * Provides asynchronous friend operations with caching.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class FriendManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, List<String>> friendCache;
    private final Object cacheLock = new Object();

    private int maxFriends;

    /**
     * Create a new friend manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public FriendManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.friendCache = new HashMap<>();
    }

    /**
     * Initialize the friend manager.
     */
    public void initialize() {
        loadConfig();
        createFriendTables();
    }

    /**
     * Load configuration.
     */
    private void loadConfig() {
        var config = this.plugin.getConfigManager().getMainConfig();
        this.maxFriends = config.getInt("social.max-friends", 50);
    }

    /**
     * Create friend-related database tables.
     */
    private void createFriendTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS friends (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "player_uuid VARCHAR(36) NOT NULL, " +
                             "friend_uuid VARCHAR(36) NOT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "UNIQUE(player_uuid, friend_uuid), " +
                             "FOREIGN KEY(player_uuid) REFERENCES players(uuid), " +
                             "FOREIGN KEY(friend_uuid) REFERENCES players(uuid)" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Friend tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create friend tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Add a friend.
     *
     * @param player The player
     * @param friendUuid The UUID of the friend
     * @param callback The callback to handle the result
     */
    public void addFriend(Player player, UUID friendUuid, AddFriendCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String friendUuidStr = friendUuid.toString();

        if (playerUuid.equals(friendUuidStr)) {
            callback.onComplete(false, "You cannot add yourself as a friend");
            return;
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement countStatement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM friends WHERE player_uuid = ?");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO friends (player_uuid, friend_uuid) VALUES (?, ?)")) {

                    countStatement.setString(1, playerUuid);
                    ResultSet resultSet = countStatement.executeQuery();

                    if (resultSet.next() && resultSet.getInt("count") >= maxFriends) {
                        callback.onComplete(false, "You have reached the maximum number of friends (" + maxFriends + ")");
                        return;
                    }

                    insertStatement.setString(1, playerUuid);
                    insertStatement.setString(2, friendUuidStr);
                    insertStatement.executeUpdate();

                    synchronized (cacheLock) {
                        friendCache.computeIfAbsent(playerUuid, k -> new ArrayList<>())
                                .add(friendUuidStr);
                    }

                    callback.onComplete(true, "Friend added successfully!");

                } catch (SQLException e) {
                    if (e.getMessage().contains("UNIQUE constraint failed")) {
                        callback.onComplete(false, "This player is already your friend");
                    } else {
                        ZyvoraCore.getLogger().error("Failed to add friend:");
                        e.printStackTrace();
                        callback.onComplete(false, "Database error");
                    }
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Remove a friend.
     *
     * @param player The player
     * @param friendUuid The UUID of the friend
     * @param callback The callback to handle the result
     */
    public void removeFriend(Player player, UUID friendUuid, RemoveFriendCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String friendUuidStr = friendUuid.toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM friends WHERE player_uuid = ? AND friend_uuid = ?")) {

                    statement.setString(1, playerUuid);
                    statement.setString(2, friendUuidStr);
                    int deleted = statement.executeUpdate();

                    if (deleted > 0) {
                        synchronized (cacheLock) {
                            List<String> friends = friendCache.get(playerUuid);
                            if (friends != null) {
                                friends.remove(friendUuidStr);
                            }
                        }
                        callback.onComplete(true, "Friend removed successfully!");
                    } else {
                        callback.onComplete(false, "Friend not found");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to remove friend:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Check if a player is a friend.
     *
     * @param player The player
     * @param friendUuid The UUID of the friend
     * @param callback The callback to handle the result
     */
    public void isFriend(Player player, UUID friendUuid, IsFriendCallback callback) {
        String playerUuid = player.getUniqueId().toString();
        String friendUuidStr = friendUuid.toString();

        // Check cache first
        synchronized (this.cacheLock) {
            List<String> friends = this.friendCache.get(playerUuid);
            if (friends != null) {
                callback.onComplete(friends.contains(friendUuidStr));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM friends WHERE player_uuid = ? AND friend_uuid = ?")) {

                    statement.setString(1, playerUuid);
                    statement.setString(2, friendUuidStr);
                    ResultSet resultSet = statement.executeQuery();

                    boolean isFriend = false;
                    if (resultSet.next() && resultSet.getInt("count") > 0) {
                        isFriend = true;
                    }

                    callback.onComplete(isFriend);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to check friend status:");
                    e.printStackTrace();
                    callback.onComplete(false);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a player's friends list.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getFriends(Player player, GetFriendsCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.friendCache.containsKey(playerUuid)) {
                callback.onComplete(new ArrayList<>(this.friendCache.get(playerUuid)));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT friend_uuid FROM friends WHERE player_uuid = ? ORDER BY created_at DESC")) {

                    statement.setString(1, playerUuid);
                    ResultSet resultSet = statement.executeQuery();

                    List<String> friends = new ArrayList<>();
                    while (resultSet.next()) {
                        friends.add(resultSet.getString("friend_uuid"));
                    }

                    synchronized (cacheLock) {
                        friendCache.put(playerUuid, friends);
                    }

                    callback.onComplete(friends);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get friends:");
                    e.printStackTrace();
                    callback.onComplete(new ArrayList<>());
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Clear the friend cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.friendCache.clear();
        }
    }

    /**
     * Get the maximum friends.
     *
     * @return The maximum friends
     */
    public int getMaxFriends() {
        return this.maxFriends;
    }

    /**
     * Callback for adding a friend.
     */
    public interface AddFriendCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for removing a friend.
     */
    public interface RemoveFriendCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for checking if a player is a friend.
     */
    public interface IsFriendCallback {
        void onComplete(boolean isFriend);
    }

    /**
     * Callback for getting friends list.
     */
    public interface GetFriendsCallback {
        void onComplete(List<String> friends);
    }
}
