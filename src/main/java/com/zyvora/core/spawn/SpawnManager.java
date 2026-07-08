package com.zyvora.core.spawn;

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

/**
 * Spawn Manager
 *
 * Manages the server spawn point.
 * Handles spawn location persistence and retrieval.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class SpawnManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private Location cachedSpawn;
    private final Object spawnLock = new Object();

    /**
     * Create a new spawn manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public SpawnManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    /**
     * Initialize the spawn manager.
     */
    public void initialize() {
        createSpawnTable();
        loadSpawn();
    }

    /**
     * Create spawn-related database tables.
     */
    private void createSpawnTable() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS spawn (" +
                             "id INTEGER PRIMARY KEY CHECK (id = 1), " +
                             "world VARCHAR(64) NOT NULL, " +
                             "x DOUBLE NOT NULL, " +
                             "y DOUBLE NOT NULL, " +
                             "z DOUBLE NOT NULL, " +
                             "yaw FLOAT NOT NULL DEFAULT 0, " +
                             "pitch FLOAT NOT NULL DEFAULT 0" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Spawn table created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create spawn table:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Load spawn location from database.
     */
    private void loadSpawn() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT world, x, y, z, yaw, pitch FROM spawn WHERE id = 1")) {

                    ResultSet resultSet = statement.executeQuery();

                    if (resultSet.next()) {
                        World world = plugin.getServer().getWorld(resultSet.getString("world"));
                        if (world != null) {
                            synchronized (spawnLock) {
                                cachedSpawn = new Location(
                                        world,
                                        resultSet.getDouble("x"),
                                        resultSet.getDouble("y"),
                                        resultSet.getDouble("z"),
                                        resultSet.getFloat("yaw"),
                                        resultSet.getFloat("pitch")
                                );
                            }
                            ZyvoraCore.getLogger().info("✓ Spawn location loaded");
                        }
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to load spawn:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Set the server spawn location.
     *
     * @param location The spawn location
     * @param callback The callback to handle the result
     */
    public void setSpawn(Location location, SetSpawnCallback callback) {
        if (location == null || location.getWorld() == null) {
            callback.onComplete(false, "Invalid location");
            return;
        }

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
                     PreparedStatement deleteStatement = connection.prepareStatement("DELETE FROM spawn");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO spawn (id, world, x, y, z, yaw, pitch) VALUES (1, ?, ?, ?, ?, ?, ?)")) {

                    deleteStatement.executeUpdate();

                    insertStatement.setString(1, worldName);
                    insertStatement.setDouble(2, x);
                    insertStatement.setDouble(3, y);
                    insertStatement.setDouble(4, z);
                    insertStatement.setFloat(5, yaw);
                    insertStatement.setFloat(6, pitch);
                    insertStatement.executeUpdate();

                    synchronized (spawnLock) {
                        cachedSpawn = new Location(location.getWorld(), x, y, z, yaw, pitch);
                    }

                    callback.onComplete(true, "Spawn location set successfully!");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to set spawn:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get the server spawn location.
     *
     * @param callback The callback to handle the result
     */
    public void getSpawn(GetSpawnCallback callback) {
        synchronized (this.spawnLock) {
            if (this.cachedSpawn != null) {
                callback.onComplete(this.cachedSpawn);
                return;
            }
        }

        // Try to load from database if not cached
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT world, x, y, z, yaw, pitch FROM spawn WHERE id = 1")) {

                    ResultSet resultSet = statement.executeQuery();

                    if (resultSet.next()) {
                        World world = plugin.getServer().getWorld(resultSet.getString("world"));
                        if (world != null) {
                            Location spawn = new Location(
                                    world,
                                    resultSet.getDouble("x"),
                                    resultSet.getDouble("y"),
                                    resultSet.getDouble("z"),
                                    resultSet.getFloat("yaw"),
                                    resultSet.getFloat("pitch")
                            );
                            synchronized (spawnLock) {
                                cachedSpawn = spawn;
                            }
                            callback.onComplete(spawn);
                            return;
                        }
                    }

                    callback.onComplete(null);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get spawn:");
                    e.printStackTrace();
                    callback.onComplete(null);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Teleport a player to spawn.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void teleportToSpawn(Player player, TeleportSpawnCallback callback) {
        getSpawn(spawn -> {
            if (spawn != null) {
                player.teleport(spawn);
                callback.onComplete(true, "Teleported to spawn!");
            } else {
                callback.onComplete(false, "Spawn location not set");
            }
        });
    }

    /**
     * Get cached spawn location (returns null if not loaded).
     *
     * @return The cached spawn location, or null
     */
    public Location getCachedSpawn() {
        synchronized (this.spawnLock) {
            return this.cachedSpawn;
        }
    }

    /**
     * Callback for setting spawn.
     */
    public interface SetSpawnCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for getting spawn.
     */
    public interface GetSpawnCallback {
        void onComplete(Location spawn);
    }

    /**
     * Callback for teleporting to spawn.
     */
    public interface TeleportSpawnCallback {
        void onComplete(boolean success, String message);
    }
}
