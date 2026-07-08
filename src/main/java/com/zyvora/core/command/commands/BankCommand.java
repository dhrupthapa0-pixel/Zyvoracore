package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Bank Command
 *
 * Manages player bank accounts.
 */
public class BankCommand extends BaseCommand {

    public BankCommand(ZyvoraCore plugin) {
        super(plugin, "bank", "Access your bank account", "/bank [command]", "zyvora.command.bank", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement bank logic
        sendSuccess(sender, "Bank account access");
        return true;
    }
}
