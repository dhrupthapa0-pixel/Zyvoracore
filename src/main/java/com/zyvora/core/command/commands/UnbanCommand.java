package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Unban Command
 *
 * Unbans a player.
 */
public class UnbanCommand extends BaseCommand {

    public UnbanCommand(ZyvoraCore plugin) {
        super(plugin, "unban", "Unban a player", "/unban <player>", "zyvora.command.admin.unban", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement unban logic
        sendSuccess(sender, "Unbanned " + args[0]);
        return true;
    }
}
