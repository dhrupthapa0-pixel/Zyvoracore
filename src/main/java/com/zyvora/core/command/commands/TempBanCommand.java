package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Temp Ban Command
 *
 * Temporarily bans a player.
 */
public class TempBanCommand extends BaseCommand {

    public TempBanCommand(ZyvoraCore plugin) {
        super(plugin, "tempban", "Temporarily ban a player", "/tempban <player> <duration> [reason]", "zyvora.command.admin.tempban", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length < 2) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement temp ban logic
        sendSuccess(sender, "Temporarily banned " + args[0]);
        return true;
    }
}
