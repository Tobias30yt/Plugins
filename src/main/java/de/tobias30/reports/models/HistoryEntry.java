package de.tobias30.reports.models;

public record HistoryEntry(String playerName, String action, String reason, String source, long timestamp, long expiresAt) {
}
