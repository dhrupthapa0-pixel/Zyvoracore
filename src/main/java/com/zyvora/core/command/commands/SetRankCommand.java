package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Set Rank Command
 *
 * Sets a player's rank (Admin only).
 */
public class SetRankCommand extends BaseCommand {

    public SetRankCommand(ZyvoraCore plugin) {
        super(plugin, "setrank", "Set a player's rank", "/setrank <player> <rank>", "zyvora.command.admin.setrank", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length < 2) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement set rank logic
        sendSuccess(sender, "Set " + args[0] + "'s rank to " + args[1]);
        return true;
    }
}
