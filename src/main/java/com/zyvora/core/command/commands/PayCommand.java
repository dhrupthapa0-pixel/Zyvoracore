package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Pay Command
 *
 * Sends money to another player.
 */
public class PayCommand extends BaseCommand {

    public PayCommand(ZyvoraCore plugin) {
        super(plugin, "pay", "Pay another player", "/pay <player> <amount>", "zyvora.command.pay", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length < 2) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement pay logic
        sendSuccess(sender, "Paid $" + args[1] + " to " + args[0]);
        return true;
    }
}
