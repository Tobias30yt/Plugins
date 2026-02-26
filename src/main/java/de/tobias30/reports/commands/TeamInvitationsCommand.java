package de.tobias30.reports.commands;

import de.tobias30.reports.managers.TeamGuiManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeamInvitationsCommand implements CommandExecutor {

    private final TeamGuiManager teamGuiManager;

    public TeamInvitationsCommand(TeamGuiManager teamGuiManager) {
        this.teamGuiManager = teamGuiManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Nur Spieler können diesen Befehl ausführen!", NamedTextColor.RED));
            return true;
        }

        teamGuiManager.openInvitations(player);
        return true;
    }
}
