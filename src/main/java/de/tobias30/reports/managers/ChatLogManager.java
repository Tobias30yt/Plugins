package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.ChatLogEntry;
import org.bukkit.entity.Player;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatLogManager {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern LINE_PATTERN = Pattern.compile("^\\[(.+)] \\[(.+)] \\[(.*)]$");

    private final Reports plugin;
    private final File logFile;
    private final ExecutorService writerExecutor;

    private final List<ChatLogEntry> entries = new ArrayList<>();
    private final Object lock = new Object();

    public ChatLogManager(Reports plugin) {
        this.plugin = plugin;
        this.logFile = new File(plugin.getDataFolder(), "chatlog.txt");
        this.writerExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "reports-chatlog-writer");
            thread.setDaemon(true);
            return thread;
        });

        ensureLogFile();
        loadFromDisk();
    }

    public void logMessage(Player player, String message) {
        ChatLogEntry entry = new ChatLogEntry(LocalDateTime.now(), player.getUniqueId(), player.getName(), message, false);
        addEntry(entry);
    }

    public void logCommand(Player player, String command) {
        ChatLogEntry entry = new ChatLogEntry(LocalDateTime.now(), player.getUniqueId(), player.getName(), command, true);
        addEntry(entry);
    }

    public List<ChatLogEntry> getEntriesNewestFirst() {
        synchronized (lock) {
            List<ChatLogEntry> copy = new ArrayList<>(entries);
            copy.sort((a, b) -> b.timestamp().compareTo(a.timestamp()));
            return copy;
        }
    }

    public void shutdown() {
        writerExecutor.shutdown();
        try {
            if (!writerExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                writerExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void addEntry(ChatLogEntry entry) {
        synchronized (lock) {
            entries.add(entry);
        }

        String line = "[" + FORMATTER.format(entry.timestamp()) + "] [" + entry.playerName() + "] [" + entry.content() + "]";
        writerExecutor.submit(() -> appendLine(line));
    }

    private void ensureLogFile() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Konnte Plugin-Ordner nicht erstellen.");
        }

        if (!logFile.exists()) {
            try {
                if (!logFile.createNewFile()) {
                    plugin.getLogger().warning("chatlog.txt konnte nicht erstellt werden.");
                }
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Fehler beim Erstellen von chatlog.txt", e);
            }
        }
    }

    private void appendLine(String line) {
        try (BufferedWriter writer = Files.newBufferedWriter(
                logFile.toPath(),
                StandardOpenOption.APPEND,
                StandardOpenOption.CREATE
        )) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Fehler beim Schreiben in chatlog.txt", e);
        }
    }

    private void loadFromDisk() {
        try {
            List<String> lines = Files.readAllLines(logFile.toPath());
            for (String line : lines) {
                Matcher matcher = LINE_PATTERN.matcher(line);
                if (!matcher.matches()) {
                    continue;
                }

                LocalDateTime timestamp;
                try {
                    timestamp = LocalDateTime.parse(matcher.group(1), FORMATTER);
                } catch (DateTimeParseException ignored) {
                    continue;
                }

                String playerName = matcher.group(2);
                String content = matcher.group(3);
                boolean command = content.startsWith("/");
                entries.add(new ChatLogEntry(timestamp, null, playerName, content, command));
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Fehler beim Laden von chatlog.txt", e);
        }
    }
}
