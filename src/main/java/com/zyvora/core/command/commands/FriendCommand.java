package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Friend Command
 *
 * Manages player friendships.
 */
public class FriendCommand extends BaseCommand {

    public FriendCommand(ZyvoraCore plugin) {
        super(plugin, "friend", "Manage your friends", "/friend <add|remove|list> [player]", "zyvora.command.friend", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement friend logic
        sendSuccess(sender, "Friend command executed");
        return true;
    }
}
