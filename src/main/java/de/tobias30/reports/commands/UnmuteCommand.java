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

public final class UnmuteCommand implements CommandExecutor {

    private final PunishmentManager punishmentManager;

    public UnmuteCommand(PunishmentManager punishmentManager) {
        this.punishmentManager = punishmentManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!CommandHelper.hasPermission(sender, "reports.punish.unmute")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text("Verwendung: /unmute <player>", NamedTextColor.RED)));
            return true;
        }

        OfflinePlayer offlinePlayer = CommandHelper.resolveOfflinePlayer(args[0]);
        String targetName = offlinePlayer.getName() != null ? offlinePlayer.getName() : args[0];

        boolean removed = punishmentManager.unmute(offlinePlayer.getUniqueId(), CommandHelper.senderName(sender));
        if (!removed) {
            sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                    .append(Component.text(targetName + " ist nicht gemutet.", NamedTextColor.RED)));
            return true;
        }

        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(targetName + " wurde entmutet.", NamedTextColor.GREEN)));
        return true;
    }
}

