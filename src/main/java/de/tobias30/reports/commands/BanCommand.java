package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.models.PunishmentEntry;
import de.tobias30.reports.util.CommandHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public final class BanCommand implements CommandExecutor {

    private final PunishmentManager punishmentManager;

    public BanCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.ban")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /ban <player> <reason>", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer offlinePlayer = CommandHelper.resolveOfflinePlayer(args[0]);
        UUID targetUuid = offlinePlayer.getUniqueId();
        String targetName = offlinePlayer.getName() != null ? offlinePlayer.getName() : args[0];
        String reason = CommandHelper.joinArguments(args, 1);

        PunishmentEntry entry = punishmentManager.ban(targetUuid, targetName, reason, CommandHelper.senderName(sender), -1L);

        Player onlineTarget = Bukkit.getPlayer(targetUuid);
        if (onlineTarget != null) {
            onlineTarget.kick(punishmentManager.createBanKickComponent(entry));
        }

        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(targetName + " wurde permanent gebannt.", NamedTextColor.GREEN)));
        return true;
    }
}
