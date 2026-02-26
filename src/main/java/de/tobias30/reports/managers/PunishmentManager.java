package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.HistoryEntry;
import de.tobias30.reports.models.PunishmentEntry;
import de.tobias30.reports.models.WarningEntry;
import de.tobias30.reports.util.DurationParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class PunishmentManager {

    private final Reports plugin;
    private final File punishmentsFile;
    private final Object lock = new Object();

    private final Map<UUID, PunishmentEntry> bans = new HashMap<>();
    private final Map<UUID, PunishmentEntry> mutes = new HashMap<>();
    private final Map<UUID, List<HistoryEntry>> history = new HashMap<>();
    private final Map<UUID, List<WarningEntry>> warnings = new HashMap<>();

    public PunishmentManager(Reports plugin) {
        this.plugin = plugin;
        this.punishmentsFile = new File(plugin.getDataFolder(), "punishments.yml");
        load();
    }

    public PunishmentEntry ban(UUID targetUuid, String playerName, String reason, String source, long expiresAt) {
        PunishmentEntry entry = new PunishmentEntry(playerName, reason, source, System.currentTimeMillis(), expiresAt);
        synchronized (lock) {
            bans.put(targetUuid, entry);
            addHistoryInternal(targetUuid, new HistoryEntry(
                    playerName,
                    entry.permanent() ? "BAN" : "TEMPBAN",
                    reason,
                    source,
                    entry.createdAt(),
                    expiresAt
            ));
        }
        saveAsync();
        return entry;
    }

    public PunishmentEntry mute(UUID targetUuid, String playerName, String reason, String source, long expiresAt) {
        PunishmentEntry entry = new PunishmentEntry(playerName, reason, source, System.currentTimeMillis(), expiresAt);
        synchronized (lock) {
            mutes.put(targetUuid, entry);
            addHistoryInternal(targetUuid, new HistoryEntry(
                    playerName,
                    entry.permanent() ? "MUTE" : "TEMPMUTE",
                    reason,
                    source,
                    entry.createdAt(),
                    expiresAt
            ));
        }
        saveAsync();
        return entry;
    }

    public boolean unban(UUID targetUuid) {
        return unban(targetUuid, "SYSTEM");
    }

    public boolean unban(UUID targetUuid, String source) {
        PunishmentEntry removedEntry;
        synchronized (lock) {
            removedEntry = bans.remove(targetUuid);
            if (removedEntry != null) {
                addHistoryInternal(targetUuid, new HistoryEntry(
                        removedEntry.playerName(),
                        "UNBAN",
                        removedEntry.reason(),
                        source,
                        System.currentTimeMillis(),
                        -1L
                ));
            }
        }

        if (removedEntry != null) {
            saveAsync();
            return true;
        }

        return false;
    }

    public boolean unmute(UUID targetUuid) {
        return unmute(targetUuid, "SYSTEM");
    }

    public boolean unmute(UUID targetUuid, String source) {
        PunishmentEntry removedEntry;
        synchronized (lock) {
            removedEntry = mutes.remove(targetUuid);
            if (removedEntry != null) {
                addHistoryInternal(targetUuid, new HistoryEntry(
                        removedEntry.playerName(),
                        "UNMUTE",
                        removedEntry.reason(),
                        source,
                        System.currentTimeMillis(),
                        -1L
                ));
            }
        }

        if (removedEntry != null) {
            saveAsync();
            return true;
        }

        return false;
    }

    public void addWarning(UUID targetUuid, String playerName, String reason, String source) {
        WarningEntry entry = new WarningEntry(playerName, reason, source, System.currentTimeMillis());
        synchronized (lock) {
            warnings.computeIfAbsent(targetUuid, ignored -> new ArrayList<>()).add(entry);
            addHistoryInternal(targetUuid, new HistoryEntry(playerName, "WARN", reason, source, entry.timestamp(), -1L));
        }
        saveAsync();
    }

    public void addKickHistory(UUID targetUuid, String playerName, String reason, String source) {
        synchronized (lock) {
            addHistoryInternal(targetUuid, new HistoryEntry(playerName, "KICK", reason, source, System.currentTimeMillis(), -1L));
        }
        saveAsync();
    }

    public List<HistoryEntry> getHistory(UUID targetUuid) {
        synchronized (lock) {
            List<HistoryEntry> entries = history.getOrDefault(targetUuid, List.of());
            List<HistoryEntry> copy = new ArrayList<>(entries);
            copy.sort(Comparator.comparingLong(HistoryEntry::timestamp).reversed());
            return copy;
        }
    }

    public List<WarningEntry> getWarnings(UUID targetUuid) {
        synchronized (lock) {
            List<WarningEntry> entries = warnings.getOrDefault(targetUuid, List.of());
            List<WarningEntry> copy = new ArrayList<>(entries);
            copy.sort(Comparator.comparingLong(WarningEntry::timestamp).reversed());
            return copy;
        }
    }

    public PunishmentEntry getActiveBan(UUID targetUuid) {
        return getActiveEntry(bans, targetUuid);
    }

    public PunishmentEntry getActiveMute(UUID targetUuid) {
        return getActiveEntry(mutes, targetUuid);
    }

    public Component createBanKickComponent(PunishmentEntry entry) {
        String timeText = entry.permanent()
                ? "Permanent"
                : DurationParser.formatRemaining(Math.max(0L, entry.expiresAt() - System.currentTimeMillis()));

        return Component.text("Du wurdest vom Server ausgeschlossen", NamedTextColor.RED)
                .append(Component.newline())
                .append(Component.text("Grund: ", NamedTextColor.GRAY).append(Component.text(entry.reason(), NamedTextColor.WHITE)))
                .append(Component.newline())
                .append(Component.text("Dauer: ", NamedTextColor.GRAY).append(Component.text(timeText, NamedTextColor.WHITE)))
                .append(Component.newline())
                .append(Component.text("Von: ", NamedTextColor.GRAY).append(Component.text(entry.source(), NamedTextColor.WHITE)));
    }

    public String createBanKickText(PunishmentEntry entry) {
        String timeText = entry.permanent()
                ? "Permanent"
                : DurationParser.formatRemaining(Math.max(0L, entry.expiresAt() - System.currentTimeMillis()));

        return "Du wurdest vom Server ausgeschlossen\n"
                + "Grund: " + entry.reason() + "\n"
                + "Dauer: " + timeText + "\n"
                + "Von: " + entry.source();
    }

    public String createMuteStatusText(PunishmentEntry entry) {
        String timeText = entry.permanent()
                ? "Permanent"
                : DurationParser.formatRemaining(Math.max(0L, entry.expiresAt() - System.currentTimeMillis()));

        return "Du bist stummgeschaltet. Grund: " + entry.reason() + " | Restzeit: " + timeText;
    }

    public void saveNow() {
        synchronized (lock) {
            YamlConfiguration config = new YamlConfiguration();
            saveActiveSection(config, "bans", bans);
            saveActiveSection(config, "mutes", mutes);
            saveWarningsSection(config);
            saveHistorySection(config);

            try {
                config.save(punishmentsFile);
            } catch (IOException exception) {
                plugin.getLogger().log(Level.SEVERE, "Fehler beim Speichern von punishments.yml", exception);
            }
        }
    }

    public void saveAsync() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::saveNow);
    }

    public void load() {
        synchronized (lock) {
            bans.clear();
            mutes.clear();
            history.clear();
            warnings.clear();

            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Konnte Plugin-Ordner nicht erstellen.");
            }

            if (!punishmentsFile.exists()) {
                try {
                    if (!punishmentsFile.createNewFile()) {
                        plugin.getLogger().warning("punishments.yml konnte nicht erstellt werden.");
                    }
                } catch (IOException exception) {
                    plugin.getLogger().log(Level.SEVERE, "Fehler beim Erstellen von punishments.yml", exception);
                    return;
                }
            }

            YamlConfiguration config = YamlConfiguration.loadConfiguration(punishmentsFile);
            loadActiveSection(config.getConfigurationSection("bans"), bans);
            loadActiveSection(config.getConfigurationSection("mutes"), mutes);
            loadWarningsSection(config.getConfigurationSection("warnings"));
            loadHistorySection(config.getConfigurationSection("history"));
        }
    }

    private PunishmentEntry getActiveEntry(Map<UUID, PunishmentEntry> map, UUID targetUuid) {
        PunishmentEntry entry;
        boolean removed = false;
        synchronized (lock) {
            entry = map.get(targetUuid);
            if (entry != null && entry.expired(System.currentTimeMillis())) {
                map.remove(targetUuid);
                entry = null;
                removed = true;
            }
        }

        if (removed) {
            saveAsync();
        }

        return entry;
    }

    private void addHistoryInternal(UUID targetUuid, HistoryEntry entry) {
        history.computeIfAbsent(targetUuid, ignored -> new ArrayList<>()).add(entry);
    }

    private void saveActiveSection(YamlConfiguration config, String rootPath, Map<UUID, PunishmentEntry> sourceMap) {
        for (Map.Entry<UUID, PunishmentEntry> mapEntry : sourceMap.entrySet()) {
            String base = rootPath + "." + mapEntry.getKey();
            PunishmentEntry entry = mapEntry.getValue();
            config.set(base + ".playerName", entry.playerName());
            config.set(base + ".reason", entry.reason());
            config.set(base + ".source", entry.source());
            config.set(base + ".createdAt", entry.createdAt());
            config.set(base + ".expiresAt", entry.expiresAt());
        }
    }

    private void loadActiveSection(ConfigurationSection section, Map<UUID, PunishmentEntry> targetMap) {
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            String base = key + ".";
            String playerName = section.getString(base + "playerName", "Unknown");
            String reason = section.getString(base + "reason", "Kein Grund angegeben");
            String source = section.getString(base + "source", "Unknown");
            long createdAt = section.getLong(base + "createdAt", System.currentTimeMillis());
            long expiresAt = section.getLong(base + "expiresAt", -1L);

            PunishmentEntry entry = new PunishmentEntry(playerName, reason, source, createdAt, expiresAt);
            if (!entry.expired(System.currentTimeMillis())) {
                targetMap.put(uuid, entry);
            }
        }
    }

    private void saveWarningsSection(YamlConfiguration config) {
        for (Map.Entry<UUID, List<WarningEntry>> mapEntry : warnings.entrySet()) {
            String base = "warnings." + mapEntry.getKey();
            List<Map<String, Object>> list = new ArrayList<>();
            for (WarningEntry entry : mapEntry.getValue()) {
                Map<String, Object> row = new HashMap<>();
                row.put("playerName", entry.playerName());
                row.put("reason", entry.reason());
                row.put("source", entry.source());
                row.put("timestamp", entry.timestamp());
                list.add(row);
            }
            config.set(base, list);
        }
    }

    private void saveHistorySection(YamlConfiguration config) {
        for (Map.Entry<UUID, List<HistoryEntry>> mapEntry : history.entrySet()) {
            String base = "history." + mapEntry.getKey();
            List<Map<String, Object>> list = new ArrayList<>();
            for (HistoryEntry entry : mapEntry.getValue()) {
                Map<String, Object> row = new HashMap<>();
                row.put("playerName", entry.playerName());
                row.put("action", entry.action());
                row.put("reason", entry.reason());
                row.put("source", entry.source());
                row.put("timestamp", entry.timestamp());
                row.put("expiresAt", entry.expiresAt());
                list.add(row);
            }
            config.set(base, list);
        }
    }

    private void loadWarningsSection(ConfigurationSection section) {
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            List<Map<?, ?>> mapList = section.getMapList(key);
            List<WarningEntry> entries = new ArrayList<>();
            for (Map<?, ?> row : mapList) {
                Object playerNameRaw = row.get("playerName");
                Object reasonRaw = row.get("reason");
                Object sourceRaw = row.get("source");
                Object timestampRaw = row.get("timestamp");
                if (!(playerNameRaw instanceof String playerName)
                        || !(reasonRaw instanceof String reason)
                        || !(sourceRaw instanceof String source)
                        || !(timestampRaw instanceof Number timestampNum)) {
                    continue;
                }

                entries.add(new WarningEntry(playerName, reason, source, timestampNum.longValue()));
            }

            if (!entries.isEmpty()) {
                warnings.put(uuid, entries);
            }
        }
    }

    private void loadHistorySection(ConfigurationSection section) {
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            List<Map<?, ?>> mapList = section.getMapList(key);
            List<HistoryEntry> entries = new ArrayList<>();
            for (Map<?, ?> row : mapList) {
                Object playerNameRaw = row.get("playerName");
                Object actionRaw = row.get("action");
                Object reasonRaw = row.get("reason");
                Object sourceRaw = row.get("source");
                Object timestampRaw = row.get("timestamp");
                Object expiresRaw = row.get("expiresAt");

                if (!(playerNameRaw instanceof String playerName)
                        || !(actionRaw instanceof String action)
                        || !(reasonRaw instanceof String reason)
                        || !(sourceRaw instanceof String source)
                        || !(timestampRaw instanceof Number timestampNum)) {
                    continue;
                }

                long expiresAt = expiresRaw instanceof Number expiresNum ? expiresNum.longValue() : -1L;
                entries.add(new HistoryEntry(playerName, action, reason, source, timestampNum.longValue(), expiresAt));
            }

            if (!entries.isEmpty()) {
                history.put(uuid, entries);
            }
        }
    }
}
