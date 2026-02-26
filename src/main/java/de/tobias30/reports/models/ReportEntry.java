package de.tobias30.reports.models;

import java.util.UUID;

public record ReportEntry(UUID reporter, String reason, long timestamp) {
}
