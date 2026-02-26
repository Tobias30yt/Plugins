package de.tobias30.reports.commands;

import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.models.HistoryEntry;
import de.tobias30.reports.util.CommandHelper;
import de.tobias30.reports.util.DurationParser;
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

public final class HistoryCommand implements CommandExecutor {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final PunishmentManager punishmentManager;

    public HistoryCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.history")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /history <player>", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer target = CommandHelper.resolveOfflinePlayer(args[0]);
        String targetName = target.getName() != null ? target.getName() : args[0];
        List<HistoryEntry> history = punishmentManager.getHistory(target.getUniqueId());

        sender.sendMessage(Component.text("[Reports] History fuer " + targetName + ": " + history.size(), NamedTextColor.GOLD));
        if (history.isEmpty()) {
            return true;
        }

        int shown = Math.min(15, history.size());
        for (int i = 0; i < shown; i++) {
            HistoryEntry entry = history.get(i);
            String time = FORMATTER.format(Instant.ofEpochMilli(entry.timestamp()));
            StringBuilder line = new StringBuilder()
                    .append("#").append(i + 1)
                    .append(" [").append(time).append("] ")
                    .append(entry.action())
                    .append(" - ")
                    .append(entry.reason())
                    .append(" (von ").append(entry.source()).append(")");

            if (entry.expiresAt() > 0L) {
                line.append(" [rest: ")
                        .append(DurationParser.formatRemaining(Math.max(0L, entry.expiresAt() - System.currentTimeMillis())))
                        .append("]");
            }

            sender.sendMessage(Component.text(line.toString(), NamedTextColor.YELLOW));
        }

        if (history.size() > shown) {
            sender.sendMessage(Component.text("... und " + (history.size() - shown) + " weitere.", NamedTextColor.GRAY));
        }

        return true;
    }
}
