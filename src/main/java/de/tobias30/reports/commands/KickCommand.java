package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.util.CommandHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class KickCommand implements CommandExecutor {

    private final PunishmentManager punishmentManager;

    public KickCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.kick")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /kick <player> <reason>", NamedTextColor.RED)));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Spieler ist nicht online.", NamedTextColor.RED)));
            return true;
        }

        String reason = CommandHelper.joinArguments(args, 1);
        target.kick(Component.text("Du wurdest gekickt.\nGrund: " + reason, NamedTextColor.RED));
        punishmentManager.addKickHistory(target.getUniqueId(), target.getName(), reason, CommandHelper.senderName(sender));

        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(target.getName() + " wurde gekickt.", NamedTextColor.GREEN)));
        return true;
    }
}
