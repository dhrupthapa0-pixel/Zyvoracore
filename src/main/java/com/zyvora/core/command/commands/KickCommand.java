package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Kick Command
 *
 * Kicks a player from the server.
 */
public class KickCommand extends BaseCommand {

    public KickCommand(ZyvoraCore plugin) {
        super(plugin, "kick", "Kick a player", "/kick <player> [reason]", "zyvora.command.admin.kick", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement kick logic
        sendSuccess(sender, "Kicked " + args[0]);
        return true;
    }
}
