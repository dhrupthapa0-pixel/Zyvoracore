package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Shop Command
 *
 * Opens the main shop GUI.
 */
public class ShopCommand extends BaseCommand {

    public ShopCommand(ZyvoraCore plugin) {
        super(plugin, "shop", "Access the main shop", "/shop", "zyvora.command.shop", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null) return false;

        // TODO: Implement shop GUI
        sendSuccess(sender, "Opening shop...");
        return true;
    }
}
