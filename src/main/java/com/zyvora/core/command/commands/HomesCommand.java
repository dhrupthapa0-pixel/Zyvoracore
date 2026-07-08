package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Homes Command
 *
 * Lists all of the player's homes.
 */
public class HomesCommand extends BaseCommand {

    public HomesCommand(ZyvoraCore plugin) {
        super(plugin, "homes", "List your homes", "/homes", "zyvora.command.home.list", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement list homes logic
        sendSuccess(sender, "Your homes:");
        return true;
    }
}
