package com.zyvora.core.rank;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Rank Manager
 *
 * Manages player ranks and rank assignments.
 * Handles rank hierarchy, prefixes, and suffixes.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class RankManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, Rank> rankCache;

    /**
     * Create a new rank manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public RankManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.rankCache = new HashMap<>();
    }

    /**
     * Initialize the rank manager.
     */
    public void initialize() {
        loadRanks();
    }

    /**
     * Load all ranks from the database.
     */
    private void loadRanks() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT name, display_name, prefix, suffix, weight FROM ranks")) {

                    ResultSet resultSet = statement.executeQuery();

                    while (resultSet.next()) {
                        String name = resultSet.getString("name");
                        String displayName = resultSet.getString("display_name");
                        String prefix = resultSet.getString("prefix");
                        String suffix = resultSet.getString("suffix");
                        int weight = resultSet.getInt("weight");

                        rankCache.put(name, new Rank(name, displayName, prefix, suffix, weight));
                    }

                    ZyvoraCore.getLogger().info("✓ Loaded " + rankCache.size() + " ranks");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to load ranks:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a rank by name.
     *
     * @param name The rank name
     * @return The Rank object, or null if not found
     */
    public Rank getRank(String name) {
        return this.rankCache.get(name.toLowerCase());
    }

    /**
     * Get a player's current rank.
     *
     * @param player The player
     * @param callback The callback to execute with the rank
     */
    public void getPlayerRank(Player player, RankCallback callback) {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT rank FROM players WHERE uuid = ?")) {

                    statement.setString(1, player.getUniqueId().toString());
                    ResultSet resultSet = statement.executeQuery();

                    if (resultSet.next()) {
                        String rankName = resultSet.getString("rank");
                        Rank rank = getRank(rankName);
                        callback.onComplete(rank);
                    } else {
                        callback.onComplete(getRank("player"));
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get player rank:");
                    e.printStackTrace();
                    callback.onComplete(getRank("player"));
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Set a player's rank.
     *
     * @param player The player
     * @param rankName The rank name
     */
    public void setPlayerRank(Player player, String rankName) {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE players SET rank = ? WHERE uuid = ?")) {

                    statement.setString(1, rankName.toLowerCase());
                    statement.setString(2, player.getUniqueId().toString());
                    statement.executeUpdate();

                    ZyvoraCore.getLogger().info(player.getName() + " rank set to " + rankName);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to set player rank:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Create a new rank.
     *
     * @param name The rank name
     * @param displayName The display name
     * @param prefix The prefix
     * @param suffix The suffix
     * @param weight The weight/priority
     */
    public void createRank(String name, String displayName, String prefix, String suffix, int weight) {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "INSERT OR REPLACE INTO ranks (name, display_name, prefix, suffix, weight) VALUES (?, ?, ?, ?, ?)")) {

                    statement.setString(1, name.toLowerCase());
                    statement.setString(2, displayName);
                    statement.setString(3, prefix);
                    statement.setString(4, suffix);
                    statement.setInt(5, weight);
                    statement.executeUpdate();

                    rankCache.put(name.toLowerCase(), new Rank(name, displayName, prefix, suffix, weight));
                    ZyvoraCore.getLogger().info("Rank '" + name + "' created successfully");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create rank:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Delete a rank.
     *
     * @param name The rank name
     */
    public void deleteRank(String name) {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM ranks WHERE name = ?")) {

                    statement.setString(1, name.toLowerCase());
                    statement.executeUpdate();

                    rankCache.remove(name.toLowerCase());
                    ZyvoraCore.getLogger().info("Rank '" + name + "' deleted");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to delete rank:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get all cached ranks.
     *
     * @return Map of rank names to Rank objects
     */
    public Map<String, Rank> getAllRanks() {
        return new HashMap<>(this.rankCache);
    }

    /**
     * Clear the rank cache.
     */
    public void clearCache() {
        this.rankCache.clear();
    }

    /**
     * Rank data class.
     */
    public static class Rank {
        private final String name;
        private final String displayName;
        private final String prefix;
        private final String suffix;
        private final int weight;

        public Rank(String name, String displayName, String prefix, String suffix, int weight) {
            this.name = name;
            this.displayName = displayName;
            this.prefix = prefix;
            this.suffix = suffix;
            this.weight = weight;
        }

        public String getName() {
            return name;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getPrefix() {
            return prefix;
        }

        public String getSuffix() {
            return suffix;
        }

        public int getWeight() {
            return weight;
        }
    }

    /**
     * Callback interface for asynchronous rank retrieval.
     */
    public interface RankCallback {
        void onComplete(Rank rank);
    }
}
