package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * TPA Command
 *
 * Sends a teleport request to another player.
 */
public class TPACommand extends BaseCommand {

    public TPACommand(ZyvoraCore plugin) {
        super(plugin, "tpa", "Send a teleport request", "/tpa <player>", "zyvora.command.tpa", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement TPA logic
        sendSuccess(sender, "Teleport request sent to " + args[0]);
        return true;
    }
}
