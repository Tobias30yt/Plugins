package de.tobias30.reports.models;

import java.util.UUID;

public record TeamInvitation(String teamName, UUID from, UUID to, long timestamp) {
}
