package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.TeamEntry;
import de.tobias30.reports.models.TeamInvitation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class TeamGuiManager {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final Component PREFIX = Component.text("[Teams] ", NamedTextColor.AQUA);

    private final Reports plugin;
    private final TeamManager teamManager;
    private final AnvilSearchManager anvilSearchManager;

    private final NamespacedKey keyTeamName;
    private final NamespacedKey keyPlayerName;

    public TeamGuiManager(Reports plugin, TeamManager teamManager, AnvilSearchManager anvilSearchManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.anvilSearchManager = anvilSearchManager;
        this.keyTeamName = new NamespacedKey(plugin, "team_name");
        this.keyPlayerName = new NamespacedKey(plugin, "team_player");
    }

    public void openTeamMenu(Player player) {
        Inventory inventory = Bukkit.createInventory(new SimpleHolder("team_menu"), 27, 
            Component.text("⚔ Team-Menü", NamedTextColor.AQUA).decoration(TextDecoration.BOLD, true));

        TeamEntry playerTeam = teamManager.getPlayerTeamEntry(player.getUniqueId());
        Set<TeamInvitation> invitations = teamManager.getPlayerInvitations(player.getUniqueId());

        if (playerTeam != null) {
            inventory.setItem(10, createTeamButton(playerTeam));
        } else {
            inventory.setItem(10, createButton(Material.CRAFTING_TABLE, "➕ Team erstellen", NamedTextColor.GREEN, "Nutze: /team anvil create"));
        }

        inventory.setItem(12, createButton(Material.COMPASS, "🔍 Teams durchsuchen", NamedTextColor.YELLOW, "Mit Anvil-GUI"));
        inventory.setItem(14, createButton(Material.BELL, "📬 Einladungen (" + invitations.size() + ")", NamedTextColor.GOLD));
        inventory.setItem(16, createButton(Material.DIAMOND_BLOCK, "🏆 Ranking", NamedTextColor.LIGHT_PURPLE));

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openBrowseTeams(Player player, int page) {
        List<TeamEntry> teamsToShow = teamManager.getAllTeams().stream()
                .filter(t -> !t.isMember(player.getUniqueId()))
                .toList();

        int pageSize = 45;
        int maxPage = Math.max(0, (teamsToShow.size() - 1) / pageSize);
        int currentPage = Math.max(0, Math.min(page, maxPage));

        Inventory inventory = Bukkit.createInventory(new PagedHolder("browse_teams", currentPage), 54,
            Component.text("🔍 Teams (Seite " + (currentPage + 1) + ")", NamedTextColor.YELLOW));

        int start = currentPage * pageSize;
        int end = Math.min(start + pageSize, teamsToShow.size());

        for (int i = start; i < end; i++) {
            inventory.setItem(i - start, createTeamListItem(teamsToShow.get(i)));
        }

        if (currentPage > 0) {
            inventory.setItem(45, createButton(Material.ARROW, "⬅ Zurück", NamedTextColor.YELLOW));
        }
        
        inventory.setItem(46, createButton(Material.ANVIL, "🔨 Suchen", NamedTextColor.LIGHT_PURPLE));

        if (currentPage < maxPage) {
            inventory.setItem(53, createButton(Material.ARROW, "Weiter ➡", NamedTextColor.YELLOW));
        }

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openSearchResults(Player player, String searchTerm) {
        List<TeamEntry> results = teamManager.getAllTeams().stream()
                .filter(t -> !t.isMember(player.getUniqueId()))
                .filter(t -> t.getName().toLowerCase().contains(searchTerm.toLowerCase()))
                .toList();

        Inventory inventory = Bukkit.createInventory(new SimpleHolder("search_results"), 54,
            Component.text("🔎 Suchergebnisse: " + searchTerm, NamedTextColor.GOLD));

        if (results.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            ItemMeta meta = empty.getItemMeta();
            meta.displayName(Component.text("Keine Teams gefunden", NamedTextColor.RED));
            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        } else {
            for (int i = 0; i < Math.min(results.size(), 45); i++) {
                inventory.setItem(i, createTeamListItem(results.get(i)));
            }
        }

        inventory.setItem(45, createButton(Material.ARROW, "⬅ Zurück", NamedTextColor.YELLOW));
        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openInvitations(Player player) {
        Set<TeamInvitation> invitations = teamManager.getPlayerInvitations(player.getUniqueId());
        Inventory inventory = Bukkit.createInventory(new SimpleHolder("invitations"), Math.max(27, ((invitations.size() + 8) / 9) * 9),
            Component.text("📬 Einladungen", NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true));

        if (invitations.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            ItemMeta meta = empty.getItemMeta();
            meta.displayName(Component.text("Keine Einladungen", NamedTextColor.GRAY));
            empty.setItemMeta(meta);
            inventory.setItem(13, empty);
        } else {
            int slot = 0;
            for (TeamInvitation inv : invitations) {
                ItemStack item = new ItemStack(Material.PAPER);
                ItemMeta meta = item.getItemMeta();
                meta.displayName(Component.text(inv.teamName(), NamedTextColor.YELLOW).decoration(TextDecoration.BOLD, true));
                meta.lore(Arrays.asList(
                        Component.text("Von: " + Bukkit.getOfflinePlayer(inv.from()).getName(), NamedTextColor.WHITE),
                        Component.text("", NamedTextColor.GRAY),
                        Component.text("LINKS: Akzeptieren | RECHTS: Ablehnen", NamedTextColor.AQUA)
                ));
                meta.getPersistentDataContainer().set(keyTeamName, PersistentDataType.STRING, inv.teamName());
                item.setItemMeta(meta);
                inventory.setItem(slot++, item);
            }
        }

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openRankings(Player player) {
        List<TeamEntry> top = teamManager.getTopTeams();
        Inventory inventory = Bukkit.createInventory(new SimpleHolder("rankings"), 54,
            Component.text("🏆 Team Ranking", NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.BOLD, true));

        int rank = 1;
        for (TeamEntry team : top) {
            ItemStack item = new ItemStack(getRankMaterial(rank));
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text("#" + rank + " " + team.getName(), getRankColor(rank)).decoration(TextDecoration.BOLD, true));
            meta.lore(Arrays.asList(
                    Component.text("Siege: " + team.getWins(), NamedTextColor.YELLOW),
                    Component.text("Mitglieder: " + team.getMemberCount() + "/10", NamedTextColor.WHITE),
                    Component.text("Anführer: " + Bukkit.getOfflinePlayer(team.getLeader()).getName(), NamedTextColor.GRAY)
            ));
            meta.getPersistentDataContainer().set(keyTeamName, PersistentDataType.STRING, team.getName());
            item.setItemMeta(meta);
            inventory.setItem(rank - 1, item);
            rank++;
        }

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openTeamOverview(Player player, TeamEntry team) {
        Inventory inventory = Bukkit.createInventory(new SimpleHolder("team_overview_" + team.getName()), 54,
            Component.text("👥 " + team.getName(), NamedTextColor.AQUA).decoration(TextDecoration.BOLD, true));

        ItemStack info = new ItemStack(Material.NAME_TAG);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.displayName(Component.text("Team-Informationen", NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true));
        infoMeta.lore(Arrays.asList(
                Component.text("Mitglieder: " + team.getMemberCount() + "/10", NamedTextColor.WHITE),
                Component.text("Siege: " + team.getWins(), NamedTextColor.YELLOW),
                Component.text("Gegründet: " + formatTime(team.getCreatedAt()), NamedTextColor.GRAY)
        ));
        info.setItemMeta(infoMeta);
        inventory.setItem(4, info);

        int slot = 9;
        for (UUID memberId : team.getMembers()) {
            if (slot >= 45) break;
            String name = Bukkit.getOfflinePlayer(memberId).getName();
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta headMeta = head.getItemMeta();
            String prefix = team.isLeader(memberId) ? "👑 " : "👤 ";
            headMeta.displayName(Component.text(prefix + name, team.isLeader(memberId) ? NamedTextColor.GOLD : NamedTextColor.WHITE));
            headMeta.lore(List.of(Component.text(team.isLeader(memberId) ? "Anführer" : "Mitglied", NamedTextColor.GRAY)));
            head.setItemMeta(headMeta);
            inventory.setItem(slot++, head);
        }

        if (team.isLeader(player.getUniqueId()) && team.getMemberCount() < 10) {
            inventory.setItem(45, createButton(Material.OAK_SIGN, "➕ Einladen", NamedTextColor.GREEN));
        }

        if (team.isMember(player.getUniqueId()) && !team.isLeader(player.getUniqueId())) {
            inventory.setItem(47, createButton(Material.BARRIER, "❌ Verlassen", NamedTextColor.RED));
        }

        if (team.isLeader(player.getUniqueId())) {
            inventory.setItem(51, createButton(Material.TNT, "💣 Auflösen", NamedTextColor.RED));
        }

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void openPlayerSelection(Player player, TeamEntry team) {
        Inventory inventory = Bukkit.createInventory(new SimpleHolder("invite_player_" + team.getName()), 54,
            Component.text("👤 Spieler einladen", NamedTextColor.GREEN));

        int slot = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!team.isMember(online.getUniqueId()) && !online.equals(player)) {
                ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                ItemMeta meta = head.getItemMeta();
                meta.displayName(Component.text(online.getName(), NamedTextColor.YELLOW));
                meta.lore(List.of(Component.text("KLICK zum Einladen", NamedTextColor.GREEN)));
                meta.getPersistentDataContainer().set(keyPlayerName, PersistentDataType.STRING, online.getUniqueId().toString());
                meta.getPersistentDataContainer().set(keyTeamName, PersistentDataType.STRING, team.getName());
                head.setItemMeta(meta);
                if (slot < 45) inventory.setItem(slot++, head);
            }
        }

        fillPanes(inventory);
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || !(event.getClickedInventory().getHolder() instanceof SimpleHolder || event.getClickedInventory().getHolder() instanceof PagedHolder)) return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir() || clicked.getItemMeta() == null) return;

        String type = null;
        if (event.getClickedInventory().getHolder() instanceof SimpleHolder holder) {
            type = holder.type;
        } else if (event.getClickedInventory().getHolder() instanceof PagedHolder holder) {
            type = holder.type;
        }

        if (type == null) return;

        switch (type) {
            case "team_menu" -> handleTeamMenu(player, clicked);
            case "browse_teams" -> handleBrowseTeams(player, clicked, event.getClickedInventory().getHolder());
            case "search_results" -> handleSearchResults(player, clicked);
            case "invitations" -> handleInvitations(player, clicked, event.isLeftClick());
            case "rankings" -> handleRankings(player, clicked);
            default -> {
                if (type.startsWith("team_overview_")) {
                    handleTeamOverview(player, clicked, type);
                } else if (type.startsWith("invite_player_")) {
                    handlePlayerInvite(player, clicked, type);
                }
            }
        }
    }

    private void handleTeamMenu(Player player, ItemStack clicked) {
        if (clicked.getType() == Material.COMPASS) {
            openBrowseTeams(player, 0);
        } else if (clicked.getType() == Material.BELL) {
            openInvitations(player);
        } else if (clicked.getType() == Material.DIAMOND_BLOCK) {
            openRankings(player);
        } else if (clicked.getType() == Material.SHIELD) {
            TeamEntry playerTeam = teamManager.getPlayerTeamEntry(player.getUniqueId());
            if (playerTeam != null) {
                openTeamOverview(player, playerTeam);
            }
        }
    }

    private void handleBrowseTeams(Player player, ItemStack clicked, InventoryHolder holder) {
        if (clicked.getType() == Material.ARROW) {
            if (clicked.getItemMeta().getDisplayName().contains("Zurück")) {
                int page = ((PagedHolder) holder).page - 1;
                openBrowseTeams(player, page);
            } else if (clicked.getItemMeta().getDisplayName().contains("Weiter")) {
                int page = ((PagedHolder) holder).page + 1;
                openBrowseTeams(player, page);
            }
        } else if (clicked.getType() == Material.ANVIL) {
            player.closeInventory();
            anvilSearchManager.openAnvilForSearch(player);
        } else {
            String teamName = getString(clicked.getItemMeta(), keyTeamName);
            if (teamName != null) {
                TeamEntry team = teamManager.getTeam(teamName);
                if (team != null) openTeamOverview(player, team);
            }
        }
    }

    private void handleSearchResults(Player player, ItemStack clicked) {
        if (clicked.getType() == Material.ARROW) {
            openBrowseTeams(player, 0);
        } else {
            String teamName = getString(clicked.getItemMeta(), keyTeamName);
            if (teamName != null) {
                TeamEntry team = teamManager.getTeam(teamName);
                if (team != null) openTeamOverview(player, team);
            }
        }
    }

    private void handleInvitations(Player player, ItemStack clicked, boolean isLeftClick) {
        String teamName = getString(clicked.getItemMeta(), keyTeamName);
        if (teamName != null) {
            if (isLeftClick) {
                if (teamManager.acceptInvitation(player.getUniqueId(), teamName)) {
                    player.sendMessage(PREFIX.append(Component.text("Du bist dem Team beigetreten!", NamedTextColor.GREEN)));
                    openTeamMenu(player);
                }
            } else {
                teamManager.declineInvitation(player.getUniqueId(), teamName);
                openInvitations(player);
            }
        }
    }

    private void handleRankings(Player player, ItemStack clicked) {
        String teamName = getString(clicked.getItemMeta(), keyTeamName);
        if (teamName != null) {
            TeamEntry team = teamManager.getTeam(teamName);
            if (team != null) openTeamOverview(player, team);
        }
    }

    private void handleTeamOverview(Player player, ItemStack clicked, String inventoryType) {
        String teamName = inventoryType.substring("team_overview_".length());
        TeamEntry team = teamManager.getTeam(teamName);
        if (team == null) return;

        if (clicked.getType() == Material.OAK_SIGN) {
            openPlayerSelection(player, team);
        } else if (clicked.getType() == Material.BARRIER) {
            if (teamManager.leaveTeam(player.getUniqueId())) {
                player.sendMessage(PREFIX.append(Component.text("Du hast das Team verlassen!", NamedTextColor.YELLOW)));
                openTeamMenu(player);
            }
        } else if (clicked.getType() == Material.TNT) {
            if (team.isLeader(player.getUniqueId())) {
                teamManager.deleteTeam(player.getUniqueId());
                player.sendMessage(PREFIX.append(Component.text("Das Team wurde aufgelöst!", NamedTextColor.RED)));
                openTeamMenu(player);
            }
        }
    }

    private void handlePlayerInvite(Player player, ItemStack clicked, String inventoryType) {
        String teamName = inventoryType.substring("invite_player_".length());
        TeamEntry team = teamManager.getTeam(teamName);
        if (team == null || !team.isLeader(player.getUniqueId())) return;

        String playerIdStr = getString(clicked.getItemMeta(), keyPlayerName);
        if (playerIdStr == null) return;

        try {
            UUID targetId = UUID.fromString(playerIdStr);
            if (teamManager.sendInvitation(teamName, player.getUniqueId(), targetId)) {
                String targetName = Bukkit.getOfflinePlayer(targetId).getName();
                player.sendMessage(PREFIX.append(Component.text("Einladung an " + targetName + " gesendet!", NamedTextColor.GREEN)));
                openPlayerSelection(player, team);
            }
        } catch (IllegalArgumentException e) {
            player.sendMessage(PREFIX.append(Component.text("Fehler beim Laden des Spielers!", NamedTextColor.RED)));
        }
    }

    // Helper methods
    private ItemStack createButton(Material material, String name, NamedTextColor color, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, color).decoration(TextDecoration.BOLD, true));
        if (lore.length > 0) {
            meta.lore(Arrays.stream(lore).map(l -> Component.text(l, NamedTextColor.GRAY)).toList());
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createTeamButton(TeamEntry team) {
        ItemStack item = new ItemStack(Material.SHIELD);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Mein Team", NamedTextColor.AQUA).decoration(TextDecoration.BOLD, true));
        meta.lore(Arrays.asList(
                Component.text(team.getName(), NamedTextColor.YELLOW),
                Component.text("Mitglieder: " + team.getMemberCount() + "/10", NamedTextColor.WHITE),
                Component.text("Siege: " + team.getWins(), NamedTextColor.GOLD)
        ));
        meta.getPersistentDataContainer().set(keyTeamName, PersistentDataType.STRING, team.getName());
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createTeamListItem(TeamEntry team) {
        ItemStack item = new ItemStack(Material.OAK_SIGN);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(team.getName(), NamedTextColor.YELLOW).decoration(TextDecoration.BOLD, true));
        meta.lore(Arrays.asList(
                Component.text("Mitglieder: " + team.getMemberCount() + "/10", NamedTextColor.WHITE),
                Component.text("Siege: " + team.getWins(), NamedTextColor.GOLD),
                Component.text("Anführer: " + Bukkit.getOfflinePlayer(team.getLeader()).getName(), NamedTextColor.GRAY)
        ));
        meta.getPersistentDataContainer().set(keyTeamName, PersistentDataType.STRING, team.getName());
        item.setItemMeta(meta);
        return item;
    }

    private Material getRankMaterial(int rank) {
        return switch (rank) {
            case 1 -> Material.GOLD_BLOCK;
            case 2 -> Material.IRON_BLOCK;
            case 3 -> Material.COPPER_BLOCK;
            default -> Material.STONE;
        };
    }

    private NamedTextColor getRankColor(int rank) {
        return switch (rank) {
            case 1 -> NamedTextColor.GOLD;
            case 2 -> NamedTextColor.WHITE;
            case 3 -> NamedTextColor.BLUE;
            default -> NamedTextColor.GRAY;
        };
    }

    private void fillPanes(Inventory inventory) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.text(""));
        pane.setItemMeta(meta);

        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null || inventory.getItem(i).getType().isAir()) {
                inventory.setItem(i, pane);
            }
        }
    }

    private String formatTime(long timestamp) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault()).format(TIME_FORMATTER);
    }

    private String getString(ItemMeta meta, NamespacedKey key) {
        return meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    // Simple holders
    private static class SimpleHolder implements InventoryHolder {
        final String type;
        SimpleHolder(String type) { this.type = type; }
        @Override public Inventory getInventory() { return null; }
    }

    private static class PagedHolder implements InventoryHolder {
        final String type;
        final int page;
        PagedHolder(String type, int page) { this.type = type; this.page = page; }
        @Override public Inventory getInventory() { return null; }
    }
}
