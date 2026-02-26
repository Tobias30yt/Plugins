package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.models.WarningEntry;
import de.tobias30.reports.util.CommandHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class WarningsCommand implements CommandExecutor {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final PunishmentManager punishmentManager;

    public WarningsCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.warnings")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /warnings <player>", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer target = CommandHelper.resolveOfflinePlayer(args[0]);
        String targetName = target.getName() != null ? target.getName() : args[0];
        List<WarningEntry> warnings = punishmentManager.getWarnings(target.getUniqueId());

        sender.sendMessage(Component.text("[Reports] Warnings fuer " + targetName + ": " + warnings.size(), NamedTextColor.GOLD));
        if (warnings.isEmpty()) {
            return true;
        }

        int shown = Math.min(10, warnings.size());
        for (int i = 0; i < shown; i++) {
            WarningEntry entry = warnings.get(i);
            String time = FORMATTER.format(Instant.ofEpochMilli(entry.timestamp()));
            sender.sendMessage(Component.text("#" + (i + 1) + " [" + time + "] ", NamedTextColor.YELLOW)
                    .append(Component.text(entry.reason(), NamedTextColor.WHITE))
                    .append(Component.text(" (von " + entry.source() + ")", NamedTextColor.GRAY)));
        }

        if (warnings.size() > shown) {
            sender.sendMessage(Component.text("... und " + (warnings.size() - shown) + " weitere.", NamedTextColor.GRAY));
        }

        return true;
    }
}
