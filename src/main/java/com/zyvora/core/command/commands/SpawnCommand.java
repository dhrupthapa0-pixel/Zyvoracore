package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Spawn Command
 *
 * Teleports a player to the server spawn point.
 */
public class SpawnCommand extends BaseCommand {

    public SpawnCommand(ZyvoraCore plugin) {
        super(plugin, "spawn", "Teleport to server spawn", "/spawn", "zyvora.command.spawn", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement spawn teleportation
        sendSuccess(sender, "Teleporting to spawn...");
        return true;
    }
}
