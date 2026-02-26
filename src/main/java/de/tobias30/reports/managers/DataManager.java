package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.ReportEntry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class DataManager {

    private final Reports plugin;
    private final File dataFile;
    private final Object lock = new Object();

    private final Map<UUID, List<ReportEntry>> reports = new HashMap<>();
    private final Map<UUID, Long> adminLastSeen = new HashMap<>();

    public DataManager(Reports plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "reports.yml");
        load();
    }

    public void load() {
        synchronized (lock) {
            reports.clear();
            adminLastSeen.clear();

            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Konnte Plugin-Ordner nicht erstellen.");
            }

            if (!dataFile.exists()) {
                try {
                    if (!dataFile.createNewFile()) {
                        plugin.getLogger().warning("reports.yml konnte nicht erstellt werden.");
                    }
                } catch (IOException e) {
                    plugin.getLogger().log(Level.SEVERE, "Fehler beim Erstellen von reports.yml", e);
                    return;
                }
            }

            YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);

            ConfigurationSection reportsSection = config.getConfigurationSection("reports");
            if (reportsSection != null) {
                for (String key : reportsSection.getKeys(false)) {
                    UUID reportedUuid;
                    try {
                        reportedUuid = UUID.fromString(key);
                    } catch (IllegalArgumentException ignored) {
                        continue;
                    }

                    List<Map<?, ?>> mapList = reportsSection.getMapList(key);
                    List<ReportEntry> entryList = new ArrayList<>();

                    for (Map<?, ?> map : mapList) {
                        Object reporterRaw = map.get("reporter");
                        Object reasonRaw = map.get("reason");
                        Object timestampRaw = map.get("timestamp");

                        if (!(reporterRaw instanceof String reporterString) || !(reasonRaw instanceof String reason)) {
                            continue;
                        }

                        long timestamp;
                        if (timestampRaw instanceof Number number) {
                            timestamp = number.longValue();
                        } else {
                            continue;
                        }

                        try {
                            UUID reporterUuid = UUID.fromString(reporterString);
                            entryList.add(new ReportEntry(reporterUuid, reason, timestamp));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }

                    entryList.sort((a, b) -> Long.compare(b.timestamp(), a.timestamp()));
                    reports.put(reportedUuid, entryList);
                }
            }

            ConfigurationSection lastSeenSection = config.getConfigurationSection("adminLastSeen");
            if (lastSeenSection != null) {
                for (String key : lastSeenSection.getKeys(false)) {
                    try {
                        UUID adminUuid = UUID.fromString(key);
                        long timestamp = lastSeenSection.getLong(key);
                        adminLastSeen.put(adminUuid, timestamp);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }
    }

    public void addReport(UUID reportedUuid, ReportEntry entry) {
        synchronized (lock) {
            reports.computeIfAbsent(reportedUuid, ignored -> new ArrayList<>()).add(entry);
            reports.get(reportedUuid).sort((a, b) -> Long.compare(b.timestamp(), a.timestamp()));
        }
        saveAsync();
    }

    public List<ReportEntry> getReports(UUID reportedUuid) {
        synchronized (lock) {
            List<ReportEntry> entries = reports.getOrDefault(reportedUuid, List.of());
            return List.copyOf(entries);
        }
    }

    public boolean deleteReport(UUID reportedUuid, int index) {
        synchronized (lock) {
            List<ReportEntry> entries = reports.get(reportedUuid);
            if (entries == null || index < 0 || index >= entries.size()) {
                return false;
            }

            entries.remove(index);
            if (entries.isEmpty()) {
                reports.remove(reportedUuid);
            }
        }
        saveAsync();
        return true;
    }

    public Set<UUID> getReportedPlayers() {
        synchronized (lock) {
            return new LinkedHashSet<>(reports.keySet());
        }
    }

    public int countNewReportsSince(long timestamp) {
        synchronized (lock) {
            int count = 0;
            for (List<ReportEntry> entries : reports.values()) {
                for (ReportEntry entry : entries) {
                    if (entry.timestamp() > timestamp) {
                        count++;
                    }
                }
            }
            return count;
        }
    }

    public long getAdminLastSeen(UUID adminUuid) {
        synchronized (lock) {
            return adminLastSeen.getOrDefault(adminUuid, 0L);
        }
    }

    public void setAdminLastSeen(UUID adminUuid, long timestamp) {
        synchronized (lock) {
            adminLastSeen.put(adminUuid, timestamp);
        }
        saveAsync();
    }

    public void saveAsync() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::saveNow);
    }

    public void saveNow() {
        synchronized (lock) {
            YamlConfiguration config = new YamlConfiguration();

            for (Map.Entry<UUID, List<ReportEntry>> reportEntry : reports.entrySet()) {
                String path = "reports." + reportEntry.getKey();
                List<Map<String, Object>> mapList = new ArrayList<>();

                for (ReportEntry entry : reportEntry.getValue()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("reporter", entry.reporter().toString());
                    map.put("reason", entry.reason());
                    map.put("timestamp", entry.timestamp());
                    mapList.add(map);
                }

                config.set(path, mapList);
            }

            for (Map.Entry<UUID, Long> seenEntry : adminLastSeen.entrySet()) {
                config.set("adminLastSeen." + seenEntry.getKey(), seenEntry.getValue());
            }

            try {
                config.save(dataFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Fehler beim Speichern von reports.yml", e);
            }
        }
    }
}
