package com.zyvora.core.social.mail;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.database.DatabaseManager;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mail Manager
 *
 * Manages player-to-player mail/messaging system.
 * Provides sending, receiving, and reading messages.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class MailManager {

    private final ZyvoraCore plugin;
    private final DatabaseManager databaseManager;
    private final Map<String, List<MailMessage>> mailCache;
    private final Object cacheLock = new Object();

    private int maxMailPerPlayer;
    private int messageCharLimit;

    /**
     * Create a new mail manager.
     *
     * @param plugin The plugin instance
     * @param databaseManager The database manager
     */
    public MailManager(ZyvoraCore plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.mailCache = new HashMap<>();
    }

    /**
     * Initialize the mail manager.
     */
    public void initialize() {
        loadConfig();
        createMailTables();
    }

    /**
     * Load configuration.
     */
    private void loadConfig() {
        var config = this.plugin.getConfigManager().getMainConfig();
        this.maxMailPerPlayer = config.getInt("social.max-mail-per-player", 100);
        this.messageCharLimit = config.getInt("social.message-char-limit", 500);
    }

    /**
     * Create mail-related database tables.
     */
    private void createMailTables() {
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "CREATE TABLE IF NOT EXISTS mail (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                             "sender_uuid VARCHAR(36) NOT NULL, " +
                             "recipient_uuid VARCHAR(36) NOT NULL, " +
                             "subject VARCHAR(128) NOT NULL, " +
                             "message TEXT NOT NULL, " +
                             "is_read BOOLEAN DEFAULT FALSE, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "FOREIGN KEY(sender_uuid) REFERENCES players(uuid), " +
                             "FOREIGN KEY(recipient_uuid) REFERENCES players(uuid)" +
                             ")")) {
                    statement.executeUpdate();
                    ZyvoraCore.getLogger().info("✓ Mail tables created");
                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to create mail tables:");
                    e.printStackTrace();
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Send a mail message.
     *
     * @param sender The sender
     * @param recipientUuid The recipient UUID
     * @param subject The subject
     * @param message The message
     * @param callback The callback to handle the result
     */
    public void sendMail(Player sender, UUID recipientUuid, String subject, String message, SendMailCallback callback) {
        if (message.length() > this.messageCharLimit) {
            callback.onComplete(false, "Message exceeds character limit (" + this.messageCharLimit + ")");
            return;
        }

        String senderUuid = sender.getUniqueId().toString();
        String recipientUuidStr = recipientUuid.toString();

        if (senderUuid.equals(recipientUuidStr)) {
            callback.onComplete(false, "You cannot send mail to yourself");
            return;
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement countStatement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM mail WHERE recipient_uuid = ?");
                     PreparedStatement insertStatement = connection.prepareStatement(
                             "INSERT INTO mail (sender_uuid, recipient_uuid, subject, message) VALUES (?, ?, ?, ?)")) {

                    countStatement.setString(1, recipientUuidStr);
                    ResultSet resultSet = countStatement.executeQuery();

                    if (resultSet.next() && resultSet.getInt("count") >= maxMailPerPlayer) {
                        callback.onComplete(false, "Recipient's mailbox is full");
                        return;
                    }

                    insertStatement.setString(1, senderUuid);
                    insertStatement.setString(2, recipientUuidStr);
                    insertStatement.setString(3, subject);
                    insertStatement.setString(4, message);
                    insertStatement.executeUpdate();

                    synchronized (cacheLock) {
                        mailCache.remove(recipientUuidStr); // Invalidate recipient's cache
                    }

                    callback.onComplete(true, "Mail sent successfully!");

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to send mail:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get unread mail count for a player.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getUnreadCount(Player player, GetUnreadCountCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT COUNT(*) as count FROM mail WHERE recipient_uuid = ? AND is_read = FALSE")) {

                    statement.setString(1, playerUuid);
                    ResultSet resultSet = statement.executeQuery();

                    int count = 0;
                    if (resultSet.next()) {
                        count = resultSet.getInt("count");
                    }

                    callback.onComplete(count);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get unread count:");
                    e.printStackTrace();
                    callback.onComplete(0);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Get all mail for a player.
     *
     * @param player The player
     * @param callback The callback to handle the result
     */
    public void getMail(Player player, GetMailCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        // Check cache first
        synchronized (this.cacheLock) {
            if (this.mailCache.containsKey(playerUuid)) {
                callback.onComplete(new ArrayList<>(this.mailCache.get(playerUuid)));
                return;
            }
        }

        // Load from database
        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT id, sender_uuid, subject, is_read, created_at FROM mail WHERE recipient_uuid = ? ORDER BY created_at DESC LIMIT ?")) {

                    statement.setString(1, playerUuid);
                    statement.setInt(2, maxMailPerPlayer);
                    ResultSet resultSet = statement.executeQuery();

                    List<MailMessage> messages = new ArrayList<>();
                    while (resultSet.next()) {
                        messages.add(new MailMessage(
                                resultSet.getInt("id"),
                                resultSet.getString("sender_uuid"),
                                resultSet.getString("subject"),
                                resultSet.getBoolean("is_read"),
                                resultSet.getTimestamp("created_at").toLocalDateTime()
                        ));
                    }

                    synchronized (cacheLock) {
                        mailCache.put(playerUuid, messages);
                    }

                    callback.onComplete(messages);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to get mail:");
                    e.printStackTrace();
                    callback.onComplete(new ArrayList<>());
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Mark a mail as read.
     *
     * @param player The player
     * @param mailId The mail ID
     * @param callback The callback to handle the result
     */
    public void markAsRead(Player player, int mailId, MarkAsReadCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "UPDATE mail SET is_read = TRUE WHERE id = ? AND recipient_uuid = ?")) {

                    statement.setInt(1, mailId);
                    statement.setString(2, playerUuid);
                    statement.executeUpdate();

                    synchronized (cacheLock) {
                        mailCache.remove(playerUuid); // Invalidate cache
                    }

                    callback.onComplete(true);

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to mark mail as read:");
                    e.printStackTrace();
                    callback.onComplete(false);
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Delete a mail message.
     *
     * @param player The player
     * @param mailId The mail ID
     * @param callback The callback to handle the result
     */
    public void deleteMail(Player player, int mailId, DeleteMailCallback callback) {
        String playerUuid = player.getUniqueId().toString();

        new BukkitRunnable() {
            @Override
            public void run() {
                try (Connection connection = databaseManager.getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "DELETE FROM mail WHERE id = ? AND recipient_uuid = ?")) {

                    statement.setInt(1, mailId);
                    statement.setString(2, playerUuid);
                    int deleted = statement.executeUpdate();

                    if (deleted > 0) {
                        synchronized (cacheLock) {
                            mailCache.remove(playerUuid); // Invalidate cache
                        }
                        callback.onComplete(true, "Mail deleted");
                    } else {
                        callback.onComplete(false, "Mail not found");
                    }

                } catch (SQLException e) {
                    ZyvoraCore.getLogger().error("Failed to delete mail:");
                    e.printStackTrace();
                    callback.onComplete(false, "Database error");
                }
            }
        }.runTaskAsynchronously(this.plugin);
    }

    /**
     * Clear the mail cache.
     */
    public void clearCache() {
        synchronized (this.cacheLock) {
            this.mailCache.clear();
        }
    }

    /**
     * Get the message character limit.
     *
     * @return The character limit
     */
    public int getMessageCharLimit() {
        return this.messageCharLimit;
    }

    /**
     * Mail message data class.
     */
    public static class MailMessage {
        private final int id;
        private final String senderUuid;
        private final String subject;
        private final boolean isRead;
        private final LocalDateTime createdAt;

        public MailMessage(int id, String senderUuid, String subject, boolean isRead, LocalDateTime createdAt) {
            this.id = id;
            this.senderUuid = senderUuid;
            this.subject = subject;
            this.isRead = isRead;
            this.createdAt = createdAt;
        }

        public int getId() {
            return id;
        }

        public String getSenderUuid() {
            return senderUuid;
        }

        public String getSubject() {
            return subject;
        }

        public boolean isRead() {
            return isRead;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    /**
     * Callback for sending mail.
     */
    public interface SendMailCallback {
        void onComplete(boolean success, String message);
    }

    /**
     * Callback for getting unread count.
     */
    public interface GetUnreadCountCallback {
        void onComplete(int count);
    }

    /**
     * Callback for getting mail.
     */
    public interface GetMailCallback {
        void onComplete(List<MailMessage> messages);
    }

    /**
     * Callback for marking as read.
     */
    public interface MarkAsReadCallback {
        void onComplete(boolean success);
    }

    /**
     * Callback for deleting mail.
     */
    public interface DeleteMailCallback {
        void onComplete(boolean success, String message);
    }
}
