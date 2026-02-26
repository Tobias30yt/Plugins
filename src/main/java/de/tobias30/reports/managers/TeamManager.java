package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.TeamEntry;
import de.tobias30.reports.models.TeamInvitation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.*;
import java.util.*;

public final class TeamManager {

    private final Reports plugin;
    private final Map<String, TeamEntry> teams = new HashMap<>();
    private final Map<UUID, Set<TeamInvitation>> invitations = new HashMap<>();
    private final Map<UUID, String> playerTeams = new HashMap<>();

    private static final String TEAMS_FILE = "teams.dat";
    private static final int MAX_TEAM_NAME_LENGTH = 16;
    private static final int MAX_TEAM_SIZE = 10;

    public TeamManager(Reports plugin) {
        this.plugin = plugin;
        loadTeams();
    }

    // Team Creation
    public boolean createTeam(UUID leader, String teamName) {
        if (teamName.length() > MAX_TEAM_NAME_LENGTH || teamName.length() < 3) {
            return false;
        }

        if (teams.containsKey(teamName.toLowerCase())) {
            return false;
        }

        if (playerTeams.containsKey(leader)) {
            return false;
        }

        TeamEntry team = new TeamEntry(teamName, leader);
        teams.put(teamName.toLowerCase(), team);
        playerTeams.put(leader, teamName.toLowerCase());
        saveTeams();
        return true;
    }

    // Team Invitations
    public boolean sendInvitation(String teamName, UUID from, UUID to) {
        TeamEntry team = getTeam(teamName);
        if (team == null || !team.isLeader(from)) {
            return false;
        }

        if (team.getMemberCount() >= MAX_TEAM_SIZE) {
            return false;
        }

        if (playerTeams.containsKey(to)) {
            return false;
        }

        TeamInvitation invitation = new TeamInvitation(teamName, from, to, System.currentTimeMillis());
        invitations.computeIfAbsent(to, k -> new HashSet<>()).add(invitation);
        saveTeams();
        return true;
    }

    public boolean acceptInvitation(UUID player, String teamName) {
        TeamEntry team = getTeam(teamName);
        if (team == null) {
            return false;
        }

        Set<TeamInvitation> playerInvitations = invitations.getOrDefault(player, new HashSet<>());
        boolean found = playerInvitations.removeIf(inv -> inv.teamName().equalsIgnoreCase(teamName));

        if (!found) {
            return false;
        }

        if (team.getMemberCount() >= MAX_TEAM_SIZE) {
            return false;
        }

        team.addMember(player);
        playerTeams.put(player, teamName.toLowerCase());
        saveTeams();
        return true;
    }

    public boolean declineInvitation(UUID player, String teamName) {
        Set<TeamInvitation> playerInvitations = invitations.getOrDefault(player, new HashSet<>());
        return playerInvitations.removeIf(inv -> inv.teamName().equalsIgnoreCase(teamName));
    }

    // Team Management
    public boolean leaveTeam(UUID player) {
        String teamName = playerTeams.get(player);
        if (teamName == null) {
            return false;
        }

        TeamEntry team = teams.get(teamName);
        if (team == null) {
            return false;
        }

        if (team.isLeader(player)) {
            return false; // Leader cannot leave without transferring
        }

        team.removeMember(player);
        playerTeams.remove(player);
        saveTeams();
        return true;
    }

    public boolean kickMember(UUID leader, UUID member) {
        String teamName = playerTeams.get(leader);
        if (teamName == null) {
            return false;
        }

        TeamEntry team = teams.get(teamName);
        if (team == null || !team.isLeader(leader)) {
            return false;
        }

        team.removeMember(member);
        playerTeams.remove(member);
        saveTeams();
        return true;
    }

    public boolean deleteTeam(UUID leader) {
        String teamName = playerTeams.get(leader);
        if (teamName == null) {
            return false;
        }

        TeamEntry team = teams.get(teamName);
        if (team == null || !team.isLeader(leader)) {
            return false;
        }

        teams.remove(teamName);
        for (UUID member : team.getMembers()) {
            playerTeams.remove(member);
        }
        invitations.values().forEach(invs -> invs.removeIf(inv -> inv.teamName().equalsIgnoreCase(teamName)));
        saveTeams();
        return true;
    }

    // Getters
    public TeamEntry getTeam(String teamName) {
        return teams.get(teamName.toLowerCase());
    }

    public String getPlayerTeam(UUID player) {
        return playerTeams.get(player);
    }

    public TeamEntry getPlayerTeamEntry(UUID player) {
        String teamName = playerTeams.get(player);
        return teamName != null ? teams.get(teamName) : null;
    }

    public Set<TeamInvitation> getPlayerInvitations(UUID player) {
        return invitations.getOrDefault(player, new HashSet<>());
    }

    public Collection<TeamEntry> getAllTeams() {
        return teams.values();
    }

    public List<TeamEntry> getTopTeams() {
        return teams.values().stream()
                .sorted(Comparator.comparingInt(TeamEntry::getWins).reversed())
                .limit(10)
                .toList();
    }

    // Data Storage
    private void saveTeams() {
        File file = new File(plugin.getDataFolder(), TEAMS_FILE);
        file.getParentFile().mkdirs();

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(new HashMap<>(teams));
            oos.writeObject(new HashMap<>(playerTeams));
        } catch (IOException e) {
            plugin.getLogger().warning("Fehler beim Speichern von Teams: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void loadTeams() {
        File file = new File(plugin.getDataFolder(), TEAMS_FILE);
        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Map<String, TeamEntry> loadedTeams = (Map<String, TeamEntry>) ois.readObject();
            Map<UUID, String> loadedPlayerTeams = (Map<UUID, String>) ois.readObject();

            teams.putAll(loadedTeams);
            playerTeams.putAll(loadedPlayerTeams);
        } catch (IOException | ClassNotFoundException e) {
            plugin.getLogger().warning("Fehler beim Laden von Teams: " + e.getMessage());
        }
    }

    public void saveNow() {
        saveTeams();
    }
}
