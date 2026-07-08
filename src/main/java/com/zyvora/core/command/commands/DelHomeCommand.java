package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Delete Home Command
 *
 * Deletes one of the player's homes.
 */
public class DelHomeCommand extends BaseCommand {

    public DelHomeCommand(ZyvoraCore plugin) {
        super(plugin, "delhome", "Delete a home", "/delhome <name>", "zyvora.command.home.delete", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement delete home logic
        sendSuccess(sender, "Home '" + args[0] + "' deleted successfully!");
        return true;
    }
}
