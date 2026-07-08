package com.zyvora.core.command;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.util.ColorUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Base Command Class
 *
 * Abstract base class for all commands.
 * Provides common functionality for command handling.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public abstract class BaseCommand implements CommandExecutor, TabCompleter {

    protected final ZyvoraCore plugin;
    protected final String name;
    protected final String description;
    protected final String usage;
    protected final String permission;
    protected final boolean playerOnly;

    /**
     * Create a new base command.
     *
     * @param plugin The plugin instance
     * @param name The command name
     * @param description The command description
     * @param usage The command usage
     * @param permission The required permission
     * @param playerOnly Whether the command is player-only
     */
    public BaseCommand(ZyvoraCore plugin, String name, String description, String usage, String permission, boolean playerOnly) {
        this.plugin = plugin;
        this.name = name;
        this.description = description;
        this.usage = usage;
        this.permission = permission;
        this.playerOnly = playerOnly;
    }

    /**
     * Execute the command.
     *
     * @param sender The command sender
     * @param command The command object
     * @param label The command label
     * @param args The command arguments
     * @return True if the command was executed
     */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Check if command is player-only
        if (this.playerOnly && !(sender instanceof Player)) {
            sender.sendMessage(ColorUtil.colorize("&cThis command can only be used by players."));
            return true;
        }

        // Check permissions
        if (!this.permission.isEmpty() && !sender.hasPermission(this.permission)) {
            String noPermMsg = this.plugin.getConfigManager().getMessages().getString("messages.general.no-permission", "&cYou don't have permission.");
            sender.sendMessage(ColorUtil.colorize(noPermMsg));
            return true;
        }

        // Execute the command
        Player player = this.playerOnly ? (Player) sender : null;
        return execute(sender, player, args);
    }

    /**
     * Abstract method to be implemented by subclasses.
     *
     * @param sender The command sender
     * @param player The player (null if not a player command)
     * @param args The command arguments
     * @return True if the command was executed
     */
    protected abstract boolean execute(CommandSender sender, Player player, String[] args);

    /**
     * Tab completion.
     *
     * @param sender The command sender
     * @param command The command
     * @param alias The command alias
     * @param args The command arguments
     * @return List of tab completions
     */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<>();
    }

    /**
     * Send a message to a sender.
     *
     * @param sender The sender
     * @param message The message
     */
    protected void send(CommandSender sender, String message) {
        sender.sendMessage(ColorUtil.colorize(message));
    }

    /**
     * Send an error message.
     *
     * @param sender The sender
     * @param message The error message
     */
    protected void sendError(CommandSender sender, String message) {
        send(sender, "&c" + message);
    }

    /**
     * Send a success message.
     *
     * @param sender The sender
     * @param message The success message
     */
    protected void sendSuccess(CommandSender sender, String message) {
        send(sender, "&a" + message);
    }

    /**
     * Get the command name.
     *
     * @return The command name
     */
    public String getName() {
        return this.name;
    }

    /**
     * Get the command description.
     *
     * @return The description
     */
    public String getDescription() {
        return this.description;
    }

    /**
     * Get the command usage.
     *
     * @return The usage string
     */
    public String getUsage() {
        return this.usage;
    }

    /**
     * Get the required permission.
     *
     * @return The permission
     */
    public String getPermission() {
        return this.permission;
    }
}
