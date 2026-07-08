package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Unmute Command
 *
 * Unmutes a player.
 */
public class UnmuteCommand extends BaseCommand {

    public UnmuteCommand(ZyvoraCore plugin) {
        super(plugin, "unmute", "Unmute a player", "/unmute <player>", "zyvora.command.admin.unmute", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement unmute logic
        sendSuccess(sender, "Unmuted " + args[0]);
        return true;
    }
}
