package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Ignore Command
 *
 * Manages ignored players.
 */
public class IgnoreCommand extends BaseCommand {

    public IgnoreCommand(ZyvoraCore plugin) {
        super(plugin, "ignore", "Ignore a player", "/ignore <add|remove|list> [player]", "zyvora.command.ignore", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement ignore logic
        sendSuccess(sender, "Ignore command executed");
        return true;
    }
}
