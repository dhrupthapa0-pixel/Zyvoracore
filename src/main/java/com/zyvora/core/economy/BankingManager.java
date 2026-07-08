package com.zyvora.core.economy;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Banking Manager
 *
 * Manages player bank accounts with interest calculations.
 * Handles deposits, withdrawals, and interest payouts.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class BankingManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final EconomyManager economyManager;
    private final Map<String, Double> bankBalanceCache;
    private final Object cacheLock = new Object();

    private double interestRate;
    private int interestIntervalHours;

    /**
     * Create a new banking manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     * @param economyManager The economy manager
     */
    public BankingManager(ZyvoraCore plugin, DatabaseManager databaseManager, EconomyManager economyManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.economyManager = economyManager;
        this.bankBalanceCache = new HashMap<>();
    }

    /**
     * Initialize the banking manager.
     */
    public void initialize() {
        loadConfig();
        createBankingTables();
        startInterestScheduler();
    }

    /**
     * Load banking configuration.
     */
    private void loadConfig() {
        FileConfiguration economyConfig = this.plugin.getConfigManager().getEconomy();
        this.interestRate = economyConfig.getDouble("economy.banking.interest-rate", 0.05);
        this.interestIntervalHours = economyConfig.getInt("economy.banking.interest-interval-hours", 24);
    }

    /**
     * Create banking-related database tables.
     */
    private void createBankingTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS bank_interest_log (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "player_uuid VARCHAR(36) NOT NULL, " +
                             "amount DOUBLE NOT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "FOREIGN KEY(player_uuid) REFERENCES players(uuid)" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Banking tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create banking tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get a player's bank balance.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getBankBalance(Player player, BankBalanceCallback callback) {
        String uuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.bankBalanceCache.containsKey(uuid)) {
                callback.onComplete(this.bankBalanceCache.get(uuid));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT bank_balance FROM players WHERE uuid = ?")) {

                    statement.setString(1, uuid);
                    ResultSet resultSet = statement.executeQuery();

                    double bankBalance = 0.0;
                    if (resultSet.next()) {
                        bankBalance = resultSet.getDouble("bank_balance");
                    }

                    synchronized (cacheLock) {
                        bankBalanceCache.put(uuid, bankBalance);
                    }

                    callback.onComplete(bankBalance);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get bank balance for player: " + player.getName());
                    e.printStackTrace();
                    callback.onComplete(0.0);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Deposit money into a player's bank account.
     *
     * @param player The player
     * @param amount The amount to deposit
     * @param callback The callback to handle the result
     */
    public void deposit(Player player, double amount, DepositCallback callback) {
        if (amount <= 0) {
            callback.onComplete(false, "Invalid amount");
            return;
        }

        String uuid = player.getUniqueId().toString();

        // First, remove from player's main balance
        this.economyManager.removeBalance(player, amount, "Bank Deposit", success -> {
            if (!success) {
                callback.onComplete(false, "Insufficient funds");
                return;
            }

            // Add to bank balance
            new BukkitRunnable() {
                @Override
                public void run() {
                    try (Connection connection = databaseManager.getConnection();
                         PreparedStatement statement = connection.prepareStatement(
                                 "UPDATE players SET bank_balance = bank_balance + ? WHERE uuid = ?")) {

                        statement.setDouble(1, amount);
                        statement.setString(2, uuid);
                        statement.executeUpdate();

                        synchronized (cacheLock) {
                            double currentBankBalance = bankBalanceCache.getOrDefault(uuid, 0.0);
                            bankBalanceCache.put(uuid, currentBankBalance + amount);
                        }

                        callback.onComplete(true, "Deposited " + economyManager.formatBalance(amount));

                    } catch (SQLException e) {
                        ZyvoraCore.getLogger().error("Failed to deposit into bank:");
                        e.printStackTrace();
                        callback.onComplete(false, "Transaction error");
                    }
                }
            }.runTaskAsynchronously(plugin);
        });
    }

    /**
     * Withdraw money from a player's bank account.
     *
     * @param player The player
     * @param amount The amount to withdraw
     * @param callback The callback to handle the result
     */
    public void withdraw(Player player, double amount, WithdrawCallback callback) {
        if (amount <= 0) {
            callback.onComplete(false, "Invalid amount");
            return;
        }

        String uuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE players SET bank_balance = bank_balance - ? WHERE uuid = ? AND bank_balance >= ?")) {

                    statement.setDouble(1, amount);
                    statement.setString(2, uuid);
                    statement.setDouble(3, amount);
                    int updated = statement.executeUpdate();

                    if (updated > 0) {
                        // Add to player's main balance
                        economyManager.addBalance(player, amount, "Bank Withdrawal");

                        synchronized (cacheLock) {
                            double currentBankBalance = bankBalanceCache.getOrDefault(uuid, 0.0);
                            bankBalanceCache.put(uuid, currentBankBalance - amount);
                        }

                        callback.onComplete(true, "Withdrew " + economyManager.formatBalance(amount));
                    } else {
                        callback.onComplete(false, "Insufficient bank balance");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to withdraw from bank:");
                    e.printStackTrace();
                    callback.onComplete(false, "Transaction error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Start the interest payment scheduler.
     */
    private void startInterestScheduler() {
        long intervalTicks = this.interestIntervalHours * 60L * 60L * 20L; // Convert hours to ticks

        new BukkitRunnable() {
            @Override
            public void run() {
                payInterest();
            }
        }.runTaskTimerAsynchronously(this.plugin, intervalTicks, intervalTicks);
    }

    /**
     * Pay interest to all players with bank balances.
     */
    private void payInterest() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT uuid, bank_balance FROM players WHERE bank_balance > 0")) {

                    ResultSet resultSet = statement.executeQuery();
                    int playersWithInterest = 0;

                    while (resultSet.next()) {
                        String uuid = resultSet.getString("uuid");
                        double bankBalance = resultSet.getDouble("bank_balance");
                        double interestAmount = bankBalance * (interestRate / 100.0);

                        if (interestAmount > 0) {
                            addBankInterest(connection, uuid, interestAmount);
                            playersWithInterest++;
                        }
                    }

                    ZyvoraCore.getLogger().info("✓ Paid interest to " + playersWithInterest + " players");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to pay interest:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Add interest amount to a player's bank account.
     *
     * @param connection The database connection
     * @param playerUuid The player UUID
     * @param amount The interest amount
     * @throws SQLException if the query fails
     */
    private void addBankInterest(Connection connection, String playerUuid, double amount) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE players SET bank_balance = bank_balance + ? WHERE uuid = ?")) {

            statement.setDouble(1, amount);
            statement.setString(2, playerUuid);
            statement.executeUpdate();

            // Log interest payment
            try (PreparedStatement logStatement = connection.prepareStatement(
                    "INSERT INTO bank_interest_log (player_uuid, amount) VALUES (?, ?)")) {

                logStatement.setString(1, playerUuid);
                logStatement.setDouble(2, amount);
                logStatement.executeUpdate();
            }
        }
    }

    /**
     * Clear the bank balance cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.bankBalanceCache.clear();
        }
    }

    /**
     * Get the interest rate.
     *
     * @return The interest rate
     */
    public double getInterestRate() {
        return this.interestRate;
    }

    /**
     * Callback interface for bank balance retrieval.
     */
    public interface BankBalanceCallback {
        void onComplete(double balance);
    }

    /**
     * Callback interface for deposits.
     */
    public interface DepositCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback interface for withdrawals.
     */
    public interface WithdrawCallback {
        void onComplete(boolean success, String message);
    }
}
