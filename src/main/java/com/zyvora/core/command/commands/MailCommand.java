package com.zyvora.core.command.commands;

import com.zyvora.core.ZyvoraCore;
import com.zyvora.core.command.BaseCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Mail Command
 *
 * Manages player mail.
 */
public class MailCommand extends BaseCommand {

    public MailCommand(ZyvoraCore plugin) {
        super(plugin, "mail", "Manage your mail", "/mail <send|read|delete> [args]", "zyvora.command.mail", true);
    }

    @Override
    protected boolean execute(CommandSender sender, Player player, String[] args) {
        if (player == null || args.length == 0) {
            sendError(sender, "Usage: " + this.usage);
            return true;
        }

        // TODO: Implement mail logic
        sendSuccess(sender, "Mail command executed");
        return true;
    }
}
