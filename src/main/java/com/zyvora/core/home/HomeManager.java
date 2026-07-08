package com.zyvora.core.home;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import org.bukkit.Location;
import org.bukkit.World;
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

/**
 * Home Manager
 *
 * Manages player homes with creation, deletion, and teleportation.
 * Provides asynchronous home operations with caching.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class HomeManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, List<PlayerHome>> homeCache;
    private final Object cacheLock = new Object();

    private int maxHomesPerPlayer;

    /**
     * Create a new home manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public HomeManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.homeCache = new HashMap<>();
    }

    /**
     * Initialize the home manager.
     */
    public void initialize() {
        loadConfig();
    }

    /**
     * Load configuration.
     */
    private void loadConfig() {
        var config = this.plugin.getConfigManager().getMainConfig();
        this.maxHomesPerPlayer = config.getInt("performance.max-homes-per-player", 5);
    }

    /**
     * Create a new home for a player.
     *
     * @param player The player
     * @param homeName The name of the home
     * @param location The location of the home
     * @param callback The callback to handle the result
     */
    public void createHome(Player player, String homeName, Location location, CreateHomeCallback callback) {
        if (location == null || location.getWorld() == null) {
            callback.onComplete(false, "Invalid location");
            return;
        }

        String uuid = player.getUniqueId().toString();
        String homeLower = homeName.toLowerCase();
        String worldName = location.getWorld().getName();
        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();
        float yaw = location.getYaw();
        float pitch = location.getPitch();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement checkStatement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM homes WHERE player_uuid = ?");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO homes (player_uuid, name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {

                    checkStatement.setString(1, uuid);
                    ResultSet resultSet = checkStatement.executeQuery();

                    if (resultSet.next() && resultSet.getInt("count") >= maxHomesPerPlayer) {
                        callback.onComplete(false, "You have reached the maximum number of homes (" + maxHomesPerPlayer + ")");
                        return;
                    }

                    insertStatement.setString(1, uuid);
                    insertStatement.setString(2, homeLower);
                    insertStatement.setString(3, worldName);
                    insertStatement.setDouble(4, x);
                    insertStatement.setDouble(5, y);
                    insertStatement.setDouble(6, z);
                    insertStatement.setFloat(7, yaw);
                    insertStatement.setFloat(8, pitch);
                    insertStatement.executeUpdate();

                    synchronized (cacheLock) {
                        homeCache.computeIfAbsent(uuid, k -> new ArrayList<>())
                                .add(new PlayerHome(homeLower, worldName, x, y, z, yaw, pitch));
                    }

                    callback.onComplete(true, "Home '" + homeName + "' created successfully!");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create home:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Delete a home.
     *
     * @param player The player
     * @param homeName The name of the home
     * @param callback The callback to handle the result
     */
    public void deleteHome(Player player, String homeName, DeleteHomeCallback callback) {
        String uuid = player.getUniqueId().toString();
        String homeLower = homeName.toLowerCase();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM homes WHERE player_uuid = ? AND name = ?")) {

                    statement.setString(1, uuid);
                    statement.setString(2, homeLower);
                    int deleted = statement.executeUpdate();

                    if (deleted > 0) {
                        synchronized (cacheLock) {
                            List<PlayerHome> homes = homeCache.get(uuid);
                            if (homes != null) {
                                homes.removeIf(h -> h.getName().equalsIgnoreCase(homeName));
                            }
                        }
                        callback.onComplete(true, "Home '" + homeName + "' deleted successfully!");
                    } else {
                        callback.onComplete(false, "Home not found");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to delete home:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a player's home.
     *
     * @param player The player
     * @param homeName The name of the home
     * @param callback The callback to handle the result
     */
    public void getHome(Player player, String homeName, GetHomeCallback callback) {
        String uuid = player.getUniqueId().toString();
        String homeLower = homeName.toLowerCase();

        // Check cache first
        synchronized (this.cacheLock) {
            List<PlayerHome> homes = this.homeCache.get(uuid);
            if (homes != null) {
                PlayerHome home = homes.stream()
                        .filter(h -> h.getName().equalsIgnoreCase(homeName))
                        .findFirst()
                        .orElse(null);
                if (home != null) {
                    callback.onComplete(home);
                    return;
                }
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT name, world, x, y, z, yaw, pitch FROM homes WHERE player_uuid = ? AND name = ?")) {

                    statement.setString(1, uuid);
                    statement.setString(2, homeLower);
                    ResultSet resultSet = statement.executeQuery();

                    if (resultSet.next()) {
                        PlayerHome home = new PlayerHome(
                                resultSet.getString("name"),
                                resultSet.getString("world"),
                                resultSet.getDouble("x"),
                                resultSet.getDouble("y"),
                                resultSet.getDouble("z"),
                                resultSet.getFloat("yaw"),
                                resultSet.getFloat("pitch")
                        );
                        callback.onComplete(home);
                    } else {
                        callback.onComplete(null);
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get home:");
                    e.printStackTrace();
                    callback.onComplete(null);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get all homes for a player.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getHomes(Player player, GetHomesCallback callback) {
        String uuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.homeCache.containsKey(uuid)) {
                callback.onComplete(new ArrayList<>(this.homeCache.get(uuid)));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT name, world, x, y, z, yaw, pitch FROM homes WHERE player_uuid = ? ORDER BY name ASC")) {

                    statement.setString(1, uuid);
                    ResultSet resultSet = statement.executeQuery();

                    List<PlayerHome> homes = new ArrayList<>();
                    while (resultSet.next()) {
                        homes.add(new PlayerHome(
                                resultSet.getString("name"),
                                resultSet.getString("world"),
                                resultSet.getDouble("x"),
                                resultSet.getDouble("y"),
                                resultSet.getDouble("z"),
                                resultSet.getFloat("yaw"),
                                resultSet.getFloat("pitch")
                        ));
                    }

                    synchronized (cacheLock) {
                        homeCache.put(uuid, homes);
                    }

                    callback.onComplete(homes);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get homes:");
                    e.printStackTrace();
                    callback.onComplete(new ArrayList<>());
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Clear the home cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.homeCache.clear();
        }
    }

    /**
     * Get the maximum homes per player.
     *
     * @return The maximum homes
     */
    public int getMaxHomesPerPlayer() {
        return this.maxHomesPerPlayer;
    }

    /**
     * Player home data class.
     */
    public static class PlayerHome {
        private final String name;
        private final String world;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;

        public PlayerHome(String name, String world, double x, double y, double z, float yaw, float pitch) {
            this.name = name;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public String getName() {
            return name;
        }

        public String getWorld() {
            return world;
        }

        public Location toLocation() {
            World w = ZyvoraCore.getInstance().getServer().getWorld(this.world);
            if (w == null) return null;
            return new Location(w, this.x, this.y, this.z, this.yaw, this.pitch);
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getZ() {
            return z;
        }

        public float getYaw() {
            return yaw;
        }

        public float getPitch() {
            return pitch;
        }
    }

    /**
     * Callback for home creation.
     */
    public interface CreateHomeCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for home deletion.
     */
    public interface DeleteHomeCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for retrieving a home.
     */
    public interface GetHomeCallback {
        void onComplete(PlayerHome home);
    }

    /**
     * Callback for retrieving multiple homes.
     */
    public interface GetHomesCallback {
        void onComplete(List<PlayerHome> homes);
    }
}
