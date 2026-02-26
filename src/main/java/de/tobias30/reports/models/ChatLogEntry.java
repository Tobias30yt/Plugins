package de.tobias30.reports.models;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChatLogEntry(LocalDateTime timestamp, UUID playerUuid, String playerName, String content, boolean command) {

    public String displayName() {
        return command ? content : "Message";
    }
}
