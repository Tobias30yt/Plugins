package de.tobias30.reports.commands;

import de.tobias30.reports.managers.AdminGuiManager;
import de.tobias30.reports.util.CommandHelper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class AdminBMenuCommand implements CommandExecutor {

    private final AdminGuiManager adminGuiManager;

    public AdminBMenuCommand(AdminGuiManager adminGuiManager) {
        this.adminGuiManager = adminGuiManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            return true;
        }

        if (!CommandHelper.hasPermission(sender, "reports.adminmenu")) {
            CommandHelper.sendNoPermission(sender);
            return true;
        }

        adminGuiManager.openAdminBMenu(player);
        return true;
    }
}
