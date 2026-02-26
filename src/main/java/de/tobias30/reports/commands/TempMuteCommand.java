package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.util.CommandHelper;
import de.tobias30.reports.util.DurationParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.OptionalLong;
import java.util.UUID;

public final class TempMuteCommand implements CommandExecutor {

    private final PunishmentManager punishmentManager;

    public TempMuteCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.tempmute")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /tempmute <player> <time> <reason>", NamedTextColor.RED)));
            return true;
        }

        OptionalLong duration = DurationParser.parseToMillis(args[1]);
        if (duration.isEmpty()) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Ungueltige Zeit. Beispiel: 30m, 12h, 7d", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer offlinePlayer = CommandHelper.resolveOfflinePlayer(args[0]);
        UUID targetUuid = offlinePlayer.getUniqueId();
        String targetName = offlinePlayer.getName() != null ? offlinePlayer.getName() : args[0];
        String reason = CommandHelper.joinArguments(args, 2);

        long expiresAt = System.currentTimeMillis() + duration.getAsLong();
        punishmentManager.mute(targetUuid, targetName, reason, CommandHelper.senderName(sender), expiresAt);

        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(targetName + " wurde fuer " + DurationParser.formatRemaining(duration.getAsLong()) + " gemutet.", NamedTextColor.GREEN)));
        return true;
    }
}
