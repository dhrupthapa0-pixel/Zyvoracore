package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Home Command
 *
 * Teleports a player to one of their homes.
 */
public class HomeCommand extends BaseCommand {

    public HomeCommand(ZyvoraCore plugin) {
        super(plugin, "home", "Teleport to a home", "/home <name>", "zyvora.command.home.use", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement home teleportation
        sendSuccess(sender, "Teleporting to home: " + args[0]);
        return true;
    }
}
