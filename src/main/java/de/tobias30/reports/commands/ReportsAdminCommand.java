package de.tobias30.reports.commands;

import de.tobias30.reports.managers.GUIManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ReportsAdminCommand implements CommandExecutor {

    private final GUIManager guiManager;

    public ReportsAdminCommand(GUIManager guiManager) {
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            return true;
        }

        if (!player.hasPermission("reports.admin") && !player.isOp()) {
            player.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD).append(Component.text("Keine Berechtigung.", NamedTextColor.RED)));
            return true;
        }

        guiManager.openReportsOverview(player, 0);
        return true;
    }
}
