package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Warp Command
 *
 * Teleports a player to a named warp point.
 */
public class WarpCommand extends BaseCommand {

    public WarpCommand(ZyvoraCore plugin) {
        super(plugin, "warp", "Teleport to a warp point", "/warp <name>", "zyvora.command.warp", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement warp teleportation
        sendSuccess(sender, "Teleporting to warp: " + args[0]);
        return true;
    }
}
