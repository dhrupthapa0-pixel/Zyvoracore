package com.zyvora.core.warp;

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
 * Warp Manager
 *
 * Manages server warps with creation, deletion, and teleportation.
 * Provides asynchronous warp operations with caching.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class WarpManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, Warp> warpCache;
    private final Object cacheLock = new Object();

    private int maxWarpsOnServer;

    /**
     * Create a new warp manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public WarpManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.warpCache = new HashMap<>();
    }

    /**
     * Initialize the warp manager.
     */
    public void initialize() {
        loadConfig();
        createWarpTables();
        loadWarps();
    }

    /**
     * Load configuration.
     */
    private void loadConfig() {
        var config = this.plugin.getConfigManager().getMainConfig();
        this.maxWarpsOnServer = config.getInt("performance.max-warps-on-server", 50);
    }

    /**
     * Create warp-related database tables.
     */
    private void createWarpTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS warps (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "name VARCHAR(64) UNIQUE NOT NULL, " +
                             "world VARCHAR(64) NOT NULL, " +
                             "x DOUBLE NOT NULL, " +
                             "y DOUBLE NOT NULL, " +
                             "z DOUBLE NOT NULL, " +
                             "yaw FLOAT NOT NULL DEFAULT 0, " +
                             "pitch FLOAT NOT NULL DEFAULT 0, " +
                             "created_by VARCHAR(36) NOT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Warp tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create warp tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Load all warps from database into cache.
     */
    private void loadWarps() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT name, world, x, y, z, yaw, pitch FROM warps")) {

                    ResultSet resultSet = statement.executeQuery();

                    while (resultSet.next()) {
                        String name = resultSet.getString("name");
                        Warp warp = new Warp(
                                name,
                                resultSet.getString("world"),
                                resultSet.getDouble("x"),
                                resultSet.getDouble("y"),
                                resultSet.getDouble("z"),
                                resultSet.getFloat("yaw"),
                                resultSet.getFloat("pitch")
                        );
                        synchronized (cacheLock) {
                            warpCache.put(name.toLowerCase(), warp);
                        }
                    }

                    ZyvoraCore.getLogger().info("✓ Loaded " + warpCache.size() + " warps");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to load warps:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Create a new warp.
     *
     * @param warpName The name of the warp
     * @param location The location of the warp
     * @param creator The UUID of the player creating the warp
     * @param callback The callback to handle the result
     */
    public void createWarp(String warpName, Location location, String creator, CreateWarpCallback callback) {
        if (location == null || location.getWorld() == null) {
            callback.onComplete(false, "Invalid location");
            return;
        }

        String warpLower = warpName.toLowerCase();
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
                             "SELECT COUNT(*) as count FROM warps");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO warps (name, world, x, y, z, yaw, pitch, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {

                    checkStatement.setString(1, warpLower);
                    ResultSet resultSet = checkStatement.executeQuery();

                    if (resultSet.next() && resultSet.getInt("count") >= maxWarpsOnServer) {
                        callback.onComplete(false, "Maximum warps reached (" + maxWarpsOnServer + ")");
                        return;
                    }

                    insertStatement.setString(1, warpLower);
                    insertStatement.setString(2, worldName);
                    insertStatement.setDouble(3, x);
                    insertStatement.setDouble(4, y);
                    insertStatement.setDouble(5, z);
                    insertStatement.setFloat(6, yaw);
                    insertStatement.setFloat(7, pitch);
                    insertStatement.setString(8, creator);
                    insertStatement.executeUpdate();

                    Warp warp = new Warp(warpLower, worldName, x, y, z, yaw, pitch);
                    synchronized (cacheLock) {
                        warpCache.put(warpLower, warp);
                    }

                    callback.onComplete(true, "Warp '" + warpName + "' created successfully!");

                } catch (SQLException e) {
                    if (e.getMessage().contains("UNIQUE constraint failed")) {
                        callback.onComplete(false, "Warp '" + warpName + "' already exists");
                    } else {
                        ZyvoraCore.getLogger().error("Failed to create warp:");
                        e.printStackTrace();
                        callback.onComplete(false, "Database error");
                    }
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Delete a warp.
     *
     * @param warpName The name of the warp
     * @param callback The callback to handle the result
     */
    public void deleteWarp(String warpName, DeleteWarpCallback callback) {
        String warpLower = warpName.toLowerCase();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM warps WHERE name = ?")) {

                    statement.setString(1, warpLower);
                    int deleted = statement.executeUpdate();

                    if (deleted > 0) {
                        synchronized (cacheLock) {
                            warpCache.remove(warpLower);
                        }
                        callback.onComplete(true, "Warp '" + warpName + "' deleted successfully!");
                    } else {
                        callback.onComplete(false, "Warp not found");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to delete warp:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a warp by name.
     *
     * @param warpName The name of the warp
     * @param callback The callback to handle the result
     */
    public void getWarp(String warpName, GetWarpCallback callback) {
        String warpLower = warpName.toLowerCase();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.warpCache.containsKey(warpLower)) {
                callback.onComplete(this.warpCache.get(warpLower));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT name, world, x, y, z, yaw, pitch FROM warps WHERE name = ?")) {

                    statement.setString(1, warpLower);
                    ResultSet resultSet = statement.executeQuery();

                    if (resultSet.next()) {
                        Warp warp = new Warp(
                                resultSet.getString("name"),
                                resultSet.getString("world"),
                                resultSet.getDouble("x"),
                                resultSet.getDouble("y"),
                                resultSet.getDouble("z"),
                                resultSet.getFloat("yaw"),
                                resultSet.getFloat("pitch")
                        );
                        callback.onComplete(warp);
                    } else {
                        callback.onComplete(null);
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get warp:");
                    e.printStackTrace();
                    callback.onComplete(null);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get all warps.
     *
     * @param callback The callback to handle the result
     */
    public void getWarps(GetWarpsCallback callback) {
        // Return from cache
        synchronized (this.cacheLock) {
            callback.onComplete(new ArrayList<>(this.warpCache.values()));
        }
    }

    /**
     * Clear the warp cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.warpCache.clear();
        }
    }

    /**
     * Get the maximum warps on server.
     *
     * @return The maximum warps
     */
    public int getMaxWarpsOnServer() {
        return this.maxWarpsOnServer;
    }

    /**
     * Warp data class.
     */
    public static class Warp {
        private final String name;
        private final String world;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;

        public Warp(String name, String world, double x, double y, double z, float yaw, float pitch) {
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
     * Callback for warp creation.
     */
    public interface CreateWarpCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for warp deletion.
     */
    public interface DeleteWarpCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for retrieving a warp.
     */
    public interface GetWarpCallback {
        void onComplete(Warp warp);
    }

    /**
     * Callback for retrieving multiple warps.
     */
    public interface GetWarpsCallback {
        void onComplete(List<Warp> warps);
    }
}
