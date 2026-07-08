package com.zyvora.core.command;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.commands.*;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

import java.util.HashMap;
import java.util.Map;

/**
 * Command Manager
 *
 * Manages all plugin commands and their execution.
 * Provides a centralized system for registering and handling commands.
 *
 * @author Zyvora Development Team
 * @version 1.0.0
 */
public class CommandManager {

    private final ZyvoraCore plugin;
    private final Map<String, BaseCommand> commands;

    /**
     * Create a new command manager.
     *
     * @param plugin The plugin instance
     */
    public CommandManager(ZyvoraCore plugin) {
        this.plugin = plugin;
        this.commands = new HashMap<>();
    }

    /**
     * Register all plugin commands.
     */
    public void registerCommands() {
        // Register general commands
        registerCommand(new SpawnCommand(this.plugin));
        registerCommand(new WarpCommand(this.plugin));
        registerCommand(new HomeCommand(this.plugin));
        registerCommand(new SetHomeCommand(this.plugin));
        registerCommand(new DelHomeCommand(this.plugin));
        registerCommand(new HomesCommand(this.plugin));

        // Register economy commands
        registerCommand(new BalanceCommand(this.plugin));
        registerCommand(new PayCommand(this.plugin));
        registerCommand(new BankCommand(this.plugin));

        // Register social commands
        registerCommand(new FriendCommand(this.plugin));
        registerCommand(new IgnoreCommand(this.plugin));
        registerCommand(new TPACommand(this.plugin));
        registerCommand(new TPAcceptCommand(this.plugin));
        registerCommand(new TPDenyCommand(this.plugin));
        registerCommand(new MailCommand(this.plugin));

        // Register shop commands
        registerCommand(new ShopCommand(this.plugin));
        registerCommand(new AuctionCommand(this.plugin));

        // Register admin commands
        registerCommand(new SetRankCommand(this.plugin));
        registerCommand(new BanCommand(this.plugin));
        registerCommand(new TempBanCommand(this.plugin));
        registerCommand(new MuteCommand(this.plugin));
        registerCommand(new TempMuteCommand(this.plugin));
        registerCommand(new KickCommand(this.plugin));
        registerCommand(new WarnCommand(this.plugin));
        registerCommand(new UnbanCommand(this.plugin));
        registerCommand(new UnmuteCommand(this.plugin));

        ZyvoraCore.getLogger().info("✓ Registered " + this.commands.size() + " commands");
    }

    /**
     * Register a single command.
     *
     * @param command The command to register
     */
    private void registerCommand(BaseCommand command) {
        PluginCommand pluginCommand = this.plugin.getCommand(command.getName());
        if (pluginCommand != null) {
            pluginCommand.setExecutor((CommandExecutor) command);
            if (command instanceof TabCompleter) {
                pluginCommand.setTabCompleter((TabCompleter) command);
            }
            this.commands.put(command.getName(), command);
        } else {
            ZyvoraCore.getLogger().warning("Command not found in plugin.yml: " + command.getName());
        }
    }

    /**
     * Get a registered command.
     *
     * @param name The command name
     * @return The BaseCommand, or null if not found
     */
    public BaseCommand getCommand(String name) {
        return this.commands.get(name.toLowerCase());
    }

    /**
     * Get all registered commands.
     *
     * @return Map of command names to BaseCommand objects
     */
    public Map<String, BaseCommand> getAllCommands() {
        return new HashMap<>(this.commands);
    }
}
