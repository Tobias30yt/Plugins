package de.tobias30.reports.models;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TeamEntry {
    private final String name;
    private final UUID leader;
    private final Set<UUID> members;
    private final long createdAt;
    private String description;
    private int wins;

    public TeamEntry(String name, UUID leader) {
        this.name = name;
        this.leader = leader;
        this.members = new HashSet<>();
        this.members.add(leader);
        this.createdAt = System.currentTimeMillis();
        this.description = "Keine Beschreibung";
        this.wins = 0;
    }

    public String getName() {
        return name;
    }

    public UUID getLeader() {
        return leader;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getWins() {
        return wins;
    }

    public void addWin() {
        this.wins++;
    }

    public int getMemberCount() {
        return members.size();
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid);
    }

    public boolean isLeader(UUID uuid) {
        return leader.equals(uuid);
    }

    public void addMember(UUID uuid) {
        members.add(uuid);
    }

    public void removeMember(UUID uuid) {
        if (!leader.equals(uuid)) {
            members.remove(uuid);
        }
    }
}
