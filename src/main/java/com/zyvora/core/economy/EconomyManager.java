package com.zyvora.core.economy;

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
 * Economy Manager
 *
 * Manages player balances, transactions, and economic operations.
 * Provides asynchronous balance management with proper error handling.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class EconomyManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, Double> balanceCache;
    private final Object cacheLock = new Object();

    private double startingBalance;
    private double maxBalance;
    private double transactionFeePercent;
    private String currencySymbol;

    /**
     * Create a new economy manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public EconomyManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.balanceCache = new HashMap<>();
    }

    /**
     * Initialize the economy manager.
     */
    public void initialize() {
        loadConfig();
        createEconomyTables();
    }

    /**
     * Load economy configuration.
     */
    private void loadConfig() {
        var economyConfig = this.plugin.getConfigManager().getEconomy();
        this.startingBalance = economyConfig.getDouble("economy.starting-balance", 1000.0);
        this.maxBalance = economyConfig.getDouble("economy.max-balance", 999999999.99);
        this.transactionFeePercent = economyConfig.getDouble("economy.transaction-fee-percent", 0.0);
        this.currencySymbol = economyConfig.getString("economy.currency-symbol", "$");
    }

    /**
     * Create economy-related database tables.
     */
    private void createEconomyTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS transactions (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "from_player_uuid VARCHAR(36), " +
                             "to_player_uuid VARCHAR(36) NOT NULL, " +
                             "amount DOUBLE NOT NULL, " +
                             "fee DOUBLE NOT NULL DEFAULT 0, " +
                             "type VARCHAR(32) NOT NULL, " +
                             "reason VARCHAR(256), " +
                             "status VARCHAR(32) NOT NULL DEFAULT 'completed', " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "FOREIGN KEY(to_player_uuid) REFERENCES players(uuid)" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Economy tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create economy tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a player's balance.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getBalance(Player player, BalanceCallback callback) {
        String uuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.balanceCache.containsKey(uuid)) {
                callback.onComplete(this.balanceCache.get(uuid));
                return;
            }
        }

        // Load from database asynchronously
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT balance FROM players WHERE uuid = ?")) {

                    statement.setString(1, uuid);
                    ResultSet resultSet = statement.executeQuery();

                    double balance = startingBalance;
                    if (resultSet.next()) {
                        balance = resultSet.getDouble("balance");
                    }

                    synchronized (cacheLock) {
                        balanceCache.put(uuid, balance);
                    }

                    callback.onComplete(balance);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get balance for player: " + player.getName());
                    e.printStackTrace();
                    callback.onComplete(startingBalance);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Set a player's balance.
     *
     * @param player The player
     * @param amount The new balance amount
     */
    public void setBalance(Player player, double amount) {
        if (amount < 0) {
            ZyvoraCore.getLogger().warning("Attempted to set negative balance for " + player.getName());
            return;
        }

        if (amount > this.maxBalance) {
            amount = this.maxBalance;
        }

        String uuid = player.getUniqueId().toString();
        final double finalAmount = amount;

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE players SET balance = ? WHERE uuid = ?")) {

                    statement.setDouble(1, finalAmount);
                    statement.setString(2, uuid);
                    statement.executeUpdate();

                    synchronized (cacheLock) {
                        balanceCache.put(uuid, finalAmount);
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to set balance for player: " + player.getName());
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Add money to a player's balance.
     *
     * @param player The player
     * @param amount The amount to add
     * @param reason The reason for the transaction
     */
    public void addBalance(Player player, double amount, String reason) {
        if (amount <= 0) {
            ZyvoraCore.getLogger().warning("Attempted to add non-positive amount to " + player.getName());
            return;
        }

        String uuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE players SET balance = MIN(balance + ?, ?) WHERE uuid = ?")) {

                    statement.setDouble(1, amount);
                    statement.setDouble(2, maxBalance);
                    statement.setString(3, uuid);
                    statement.executeUpdate();

                    // Log transaction
                    logTransaction(connection, null, uuid, amount, 0, "deposit", reason);

                    synchronized (cacheLock) {
                        double currentBalance = balanceCache.getOrDefault(uuid, startingBalance);
                        balanceCache.put(uuid, Math.min(currentBalance + amount, maxBalance));
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to add balance for player: " + player.getName());
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Remove money from a player's balance.
     *
     * @param player The player
     * @param amount The amount to remove
     * @param reason The reason for the transaction
     * @return True if successful
     */
    public void removeBalance(Player player, double amount, String reason, RemoveCallback callback) {
        if (amount <= 0) {
            ZyvoraCore.getLogger().warning("Attempted to remove non-positive amount from " + player.getName());
            callback.onComplete(false);
            return;
        }

        String uuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement checkStatement = connection.prepareStatement(
                             "SELECT balance FROM players WHERE uuid = ?");
                     PreparedStatement updateStatement = connection.prepareStatement(
                             "UPDATE players SET balance = balance - ? WHERE uuid = ? AND balance >= ?")) {

                    checkStatement.setString(1, uuid);
                    ResultSet resultSet = checkStatement.executeQuery();

                    if (!resultSet.next()) {
                        callback.onComplete(false);
                        return;
                    }

                    double currentBalance = resultSet.getDouble("balance");
                    if (currentBalance < amount) {
                        callback.onComplete(false);
                        return;
                    }

                    updateStatement.setDouble(1, amount);
                    updateStatement.setString(2, uuid);
                    updateStatement.setDouble(3, amount);
                    int updated = updateStatement.executeUpdate();

                    if (updated > 0) {
                        logTransaction(connection, uuid, null, amount, 0, "withdrawal", reason);
                        synchronized (cacheLock) {
                            balanceCache.put(uuid, currentBalance - amount);
                        }
                        callback.onComplete(true);
                    } else {
                        callback.onComplete(false);
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to remove balance for player: " + player.getName());
                    e.printStackTrace();
                    callback.onComplete(false);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Transfer money from one player to another.
     *
     * @param from The sender
     * @param to The receiver
     * @param amount The amount to transfer
     * @param callback The callback to handle the result
     */
    public void transfer(Player from, Player to, double amount, TransferCallback callback) {
        if (amount <= 0) {
            callback.onComplete(false, "Invalid amount");
            return;
        }

        if (from.equals(to)) {
            callback.onComplete(false, "Cannot transfer to yourself");
            return;
        }

        String fromUuid = from.getUniqueId().toString();
        String toUuid = to.getUniqueId().toString();
        double fee = amount * (this.transactionFeePercent / 100.0);
        double totalAmount = amount + fee;

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement checkStatement = connection.prepareStatement(
                             "SELECT balance FROM players WHERE uuid = ?");
                     PreparedStatement deductStatement = connection.prepareStatement(
                             "UPDATE players SET balance = balance - ? WHERE uuid = ? AND balance >= ?");
                     PreparedStatement addStatement = connection.prepareStatement(
                             "UPDATE players SET balance = MIN(balance + ?, ?) WHERE uuid = ?")) {

                    connection.setAutoCommit(false);

                    // Check sender balance
                    checkStatement.setString(1, fromUuid);
                    ResultSet resultSet = checkStatement.executeQuery();

                    if (!resultSet.next()) {
                        connection.rollback();
                        callback.onComplete(false, "Player not found");
                        return;
                    }

                    double fromBalance = resultSet.getDouble("balance");
                    if (fromBalance < totalAmount) {
                        connection.rollback();
                        callback.onComplete(false, "Insufficient funds");
                        return;
                    }

                    // Deduct from sender
                    deductStatement.setDouble(1, totalAmount);
                    deductStatement.setString(2, fromUuid);
                    deductStatement.setDouble(3, totalAmount);
                    int deducted = deductStatement.executeUpdate();

                    if (deducted == 0) {
                        connection.rollback();
                        callback.onComplete(false, "Failed to deduct from sender");
                        return;
                    }

                    // Add to receiver
                    addStatement.setDouble(1, amount);
                    addStatement.setDouble(2, maxBalance);
                    addStatement.setString(3, toUuid);
                    addStatement.executeUpdate();

                    // Log transaction
                    logTransaction(connection, fromUuid, toUuid, amount, fee, "transfer", "");

                    connection.commit();
                    connection.setAutoCommit(true);

                    // Update cache
                    synchronized (cacheLock) {
                        balanceCache.put(fromUuid, fromBalance - totalAmount);
                        double toBalance = balanceCache.getOrDefault(toUuid, startingBalance);
                        balanceCache.put(toUuid, Math.min(toBalance + amount, maxBalance));
                    }

                    callback.onComplete(true, "Transfer successful");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to transfer between players:");
                    e.printStackTrace();
                    callback.onComplete(false, "Transaction error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Log a transaction.
     *
     * @param connection The database connection
     * @param fromUuid The sender UUID (null for deposits)
     * @param toUuid The receiver UUID
     * @param amount The amount
     * @param fee The transaction fee
     * @param type The transaction type
     * @param reason The reason for the transaction
     * @throws SQLException if the query fails
     */
    private void logTransaction(Connection connection, String fromUuid, String toUuid, double amount, double fee, String type, String reason) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO transactions (from_player_uuid, to_player_uuid, amount, fee, type, reason, status) VALUES (?, ?, ?, ?, ?, ?, 'completed')")) {

            statement.setString(1, fromUuid);
            statement.setString(2, toUuid);
            statement.setDouble(3, amount);
            statement.setDouble(4, fee);
            statement.setString(5, type);
            statement.setString(6, reason);
            statement.executeUpdate();

        }
    }

    /**
     * Clear the balance cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.balanceCache.clear();
        }
    }

    /**
     * Format a balance amount with currency symbol.
     *
     * @param amount The amount to format
     * @return The formatted string
     */
    public String formatBalance(double amount) {
        return this.currencySymbol + String.format("%.2f", amount);
    }

    /**
     * Get the currency symbol.
     *
     * @return The currency symbol
     */
    public String getCurrencySymbol() {
        return this.currencySymbol;
    }

    /**
     * Get the starting balance.
     *
     * @return The starting balance
     */
    public double getStartingBalance() {
        return this.startingBalance;
    }

    /**
     * Get the maximum balance.
     *
     * @return The maximum balance
     */
    public double getMaxBalance() {
        return this.maxBalance;
    }

    /**
     * Callback interface for balance retrieval.
     */
    public interface BalanceCallback {
        void onComplete(double balance);
    }

    /**
     * Callback interface for balance removal.
     */
    public interface RemoveCallback {
        void onComplete(boolean success);
    }

    /**
     * Callback interface for transfers.
     */
    public interface TransferCallback {
        void onComplete(boolean success, String message);
    }
}
