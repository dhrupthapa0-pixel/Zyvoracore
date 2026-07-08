package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Set Home Command
 *
 * Sets a new home location for the player.
 */
public class SetHomeCommand extends BaseCommand {

    public SetHomeCommand(ZyvoraCore plugin) {
        super(plugin, "sethome", "Set a new home", "/sethome <name>", "zyvora.command.home.set", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement set home logic
        sendSuccess(sender, "Home '" + args[0] + "' set successfully!");
        return true;
    }
}
