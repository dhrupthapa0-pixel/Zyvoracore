package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Warn Command
 *
 * Warns a player.
 */
public class WarnCommand extends BaseCommand {

    public WarnCommand(ZyvoraCore plugin) {
        super(plugin, "warn", "Warn a player", "/warn <player> [reason]", "zyvora.command.admin.warn", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement warn logic
        sendSuccess(sender, "Warned " + args[0]);
        return true;
    }
}
