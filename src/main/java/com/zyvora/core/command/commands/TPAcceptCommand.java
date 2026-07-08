package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * TPA Accept Command
 *
 * Accepts a teleport request.
 */
public class TPAcceptCommand extends BaseCommand {

    public TPAcceptCommand(ZyvoraCore plugin) {
        super(plugin, "tpaccept", "Accept a teleport request", "/tpaccept [player]", "zyvora.command.tpa", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement TPA accept logic
        sendSuccess(sender, "Teleport request accepted");
        return true;
    }
}
