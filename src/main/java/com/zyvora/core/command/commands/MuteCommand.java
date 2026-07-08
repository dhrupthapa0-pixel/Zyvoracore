package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Mute Command
 *
 * Permanently mutes a player.
 */
public class MuteCommand extends BaseCommand {

    public MuteCommand(ZyvoraCore plugin) {
        super(plugin, "mute", "Mute a player", "/mute <player> [reason]", "zyvora.command.admin.mute", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement mute logic
        sendSuccess(sender, "Muted " + args[0]);
        return true;
    }
}
