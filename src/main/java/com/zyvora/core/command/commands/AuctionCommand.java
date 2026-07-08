package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Auction Command
 *
 * Opens the auction house GUI.
 */
public class AuctionCommand extends BaseCommand {

    public AuctionCommand(ZyvoraCore plugin) {
        super(plugin, "auction", "Access the auction house", "/auction", "zyvora.command.auction", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement auction house GUI
        sendSuccess(sender, "Opening auction house...");
        return true;
    }
}
