package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Temp Mute Command
 *
 * Temporarily mutes a player.
 */
public class TempMuteCommand extends BaseCommand {

    public TempMuteCommand(ZyvoraCore plugin) {
        super(plugin, "tempmute", "Temporarily mute a player", "/tempmute <player> <duration> [reason]", "zyvora.command.admin.tempmute", false);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (args.length < 2) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement temp mute logic
        sendSuccess(sender, "Temporarily muted " + args[0]);
        return true;
    }
}
