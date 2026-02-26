package de.tobias30.reports.commands;

import de.tobias30.reports.managers.AnvilSearchManager;
import de.tobias30.reports.managers.TeamGuiManager;
import de.tobias30.reports.managers.TeamManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeamCommand implements CommandExecutor {

    private static final Component PREFIX = Component.text("[Teams] ", NamedTextColor.AQUA);

    private final TeamManager teamManager;
    private final TeamGuiManager teamGuiManager;
    private final AnvilSearchManager anvilSearchManager;

    public TeamCommand(TeamManager teamManager, TeamGuiManager teamGuiManager, AnvilSearchManager anvilSearchManager) {
        this.teamManager = teamManager;
        this.teamGuiManager = teamGuiManager;
        this.anvilSearchManager = anvilSearchManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Nur Spieler können diesen Befehl ausführen!", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            teamGuiManager.openTeamMenu(player);
            return true;
        }

        String subcommand = args[0].toLowerCase();

        switch (subcommand) {
            case "create" -> handleCreate(player, args);
            case "leave" -> handleLeave(player, args);
            case "delete" -> handleDelete(player, args);
            case "info" -> handleInfo(player, args);
            case "anvil" -> handleAnvil(player, args);
            default -> player.sendMessage(PREFIX.append(Component.text("Unbekannter Befehl!", NamedTextColor.RED)));
        }

        return true;
    }

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Verwendung: /team create <name>", NamedTextColor.YELLOW)));
            return;
        }

        String teamName = args[1];

        if (teamManager.createTeam(player.getUniqueId(), teamName)) {
            player.sendMessage(PREFIX.append(Component.text("Team '" + teamName + "' erfolgreich erstellt!", NamedTextColor.GREEN)));
            teamGuiManager.openTeamMenu(player);
        } else {
            player.sendMessage(PREFIX.append(Component.text("Team konnte nicht erstellt werden! (Name bereits vergeben oder ungültig)", NamedTextColor.RED)));
        }
    }

    private void handleLeave(Player player, String[] args) {
        if (teamManager.leaveTeam(player.getUniqueId())) {
            player.sendMessage(PREFIX.append(Component.text("Du hast das Team verlassen!", NamedTextColor.GREEN)));
        } else {
            player.sendMessage(PREFIX.append(Component.text("Du bist in keinem Team oder bist der Anführer!", NamedTextColor.RED)));
        }
    }

    private void handleDelete(Player player, String[] args) {
        if (teamManager.deleteTeam(player.getUniqueId())) {
            player.sendMessage(PREFIX.append(Component.text("Team erfolgreich gelöscht!", NamedTextColor.GREEN)));
        } else {
            player.sendMessage(PREFIX.append(Component.text("Du kannst dieses Team nicht löschen!", NamedTextColor.RED)));
        }
    }

    private void handleInfo(Player player, String[] args) {
        var team = teamManager.getPlayerTeamEntry(player.getUniqueId());
        if (team == null) {
            player.sendMessage(PREFIX.append(Component.text("Du bist in keinem Team!", NamedTextColor.RED)));
            return;
        }

        teamGuiManager.openTeamOverview(player, team);
    }

    private void handleAnvil(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(PREFIX.append(Component.text("Verwendung: /team anvil <create|search>", NamedTextColor.YELLOW)));
            return;
        }

        String type = args[1].toLowerCase();
        
        if ("create".equals(type)) {
            anvilSearchManager.openAnvilForTeamName(player);
        } else if ("search".equals(type)) {
            anvilSearchManager.openAnvilForSearch(player);
        } else {
            player.sendMessage(PREFIX.append(Component.text("Ungültiger Anvil-Typ!", NamedTextColor.RED)));
        }
    }
}
