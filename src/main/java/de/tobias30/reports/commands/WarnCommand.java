package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.util.CommandHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public final class WarnCommand implements CommandExecutor {

    private final PunishmentManager punishmentManager;

    public WarnCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.warn")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /warn <player> <reason>", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer target = CommandHelper.resolveOfflinePlayer(args[0]);
        String targetName = target.getName() != null ? target.getName() : args[0];
        String reason = CommandHelper.joinArguments(args, 1);

        punishmentManager.addWarning(target.getUniqueId(), targetName, reason, CommandHelper.senderName(sender));

        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(targetName + " wurde verwarnt.", NamedTextColor.GREEN)));
        return true;
    }
}
