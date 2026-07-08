package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * TPA Deny Command
 *
 * Denies a teleport request.
 */
public class TPDenyCommand extends BaseCommand {

    public TPDenyCommand(ZyvoraCore plugin) {
        super(plugin, "tpdeny", "Deny a teleport request", "/tpdeny [player]", "zyvora.command.tpa", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement TPA deny logic
        sendSuccess(sender, "Teleport request denied");
        return true;
    }
}
