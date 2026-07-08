package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Balance Command
 *
 * Displays the player's current balance.
 */
public class BalanceCommand extends BaseCommand {

    public BalanceCommand(ZyvoraCore plugin) {
        super(plugin, "balance", "Check your balance", "/balance [player]", "zyvora.command.balance", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement balance check logic
        sendSuccess(sender, "Your balance: $0.00");
        return true;
    }
}
