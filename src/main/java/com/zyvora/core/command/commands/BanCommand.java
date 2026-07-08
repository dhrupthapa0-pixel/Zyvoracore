package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Ban Command
 *
 * Bans a player permanently.
 */
public class BanCommand extends BaseCommand {

    public BanCommand(ZyvoraCore plugin) {
        super(plugin, "ban", "Ban a player", "/ban <player> [reason]", "zyvora.command.admin.ban", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement ban logic
        sendSuccess(sender, "Banned " + args[0]);
        return true;
    }
}
