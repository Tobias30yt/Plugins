package de.tobias30.reports.managers;

import de.tobias30.reports.models.ReportEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class ReportManager {

    public static final List<String> REPORT_REASONS = List.of(
            "⚔️ Cheating / Hacking",
            "🚀 Fly Hack",
            "💥 Kill Aura",
            "👁️ X-Ray",
            "🖱️ AutoClicker",
            "🔧 Bug Abuse",
            "📦 Duping",
            "🔨 Griefing",
            "🏘️ Base Zerstörung",
            "💬 Spam",
            "📢 Werbung",
            "😡 Beleidigung",
            "🤍 Rassismus",
            "☠️ Drohungen",
            "💳 Echtgeldhandel",
            "👤 Account Sharing",
            "⏰ AFK Farming",
            "❌ Unangemessener Name",
            "🎨 Unangemessener Skin",
            "👥 Teaming",
            "🤖 Bot-ähnliches Verhalten",
            "🎮 Sonstiges"
    );

    private final DataManager dataManager;

    public ReportManager(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public void submitReport(Player reporter, UUID reportedUuid, String reason) {
        ReportEntry entry = new ReportEntry(reporter.getUniqueId(), reason, System.currentTimeMillis());
        dataManager.addReport(reportedUuid, entry);

        reporter.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text("Report erfolgreich gesendet: ", NamedTextColor.GREEN))
                .append(Component.text(reason, NamedTextColor.YELLOW)));
        reporter.playSound(reporter.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
    }

    public List<ReportEntry> getReportsFor(UUID reportedUuid) {
        return dataManager.getReports(reportedUuid);
    }

    public boolean deleteReport(UUID reportedUuid, int index) {
        return dataManager.deleteReport(reportedUuid, index);
    }

    public List<ReportSummary> getSummaries() {
        List<ReportSummary> summaries = new ArrayList<>();

        for (UUID reportedUuid : dataManager.getReportedPlayers()) {
            List<ReportEntry> entries = dataManager.getReports(reportedUuid);
            if (entries.isEmpty()) {
                continue;
            }

            ReportEntry latest = entries.getFirst();
            summaries.add(new ReportSummary(reportedUuid, entries.size(), latest.reason(), latest.timestamp()));
        }

        summaries.sort(Comparator.comparingLong(ReportSummary::lastTimestamp).reversed());
        return summaries;
    }

    public int getNewReportsForAdmin(UUID adminUuid) {
        long lastSeen = dataManager.getAdminLastSeen(adminUuid);
        return dataManager.countNewReportsSince(lastSeen);
    }

    public void markAdminSeenNow(UUID adminUuid) {
        dataManager.setAdminLastSeen(adminUuid, System.currentTimeMillis());
    }

    public void saveNow() {
        dataManager.saveNow();
    }

    public record ReportSummary(UUID reportedUuid, int reportCount, String latestReason, long lastTimestamp) {
    }
}
