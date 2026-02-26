package de.tobias30.reports.models;

public record PunishmentEntry(String playerName, String reason, String source, long createdAt, long expiresAt) {

    public boolean permanent() {
        return expiresAt < 0;
    }

    public boolean expired(long now) {
        return !permanent() && now >= expiresAt;
    }
}
