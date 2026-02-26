package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

public final class TablistManager implements Listener {

    private final Reports plugin;
    private BukkitTask updateTask;

    public TablistManager(Reports plugin) {
        this.plugin = plugin;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        // Update every 2 seconds (40 ticks)
        this.updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateTablistForAll, 0L, 40L);
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        // Clear tablist for all online players on shutdown
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setPlayerListHeader("");
            player.setPlayerListFooter("");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Update for all to reflect new player count
        // Run it on the next tick to make sure the player is fully online
        Bukkit.getScheduler().runTask(plugin, this::updateTablistForAll);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Update for all to reflect new player count
        Bukkit.getScheduler().runTask(plugin, this::updateTablistForAll);
    }

    private void updateTablistForAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Component header = createHeader(player);
            Component footer = createFooter(player);
            player.setPlayerListHeader(LegacyComponentSerializer.legacySection().serialize(header));
            player.setPlayerListFooter(LegacyComponentSerializer.legacySection().serialize(footer));
        }
    }

    private Component createHeader(Player player) {
        return Component.text()
                .append(Component.text("\n", NamedTextColor.GRAY))
                .append(Component.text("Midnite", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD))
                .append(Component.text("SMP", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD))
                .append(Component.text("\n\n", NamedTextColor.GRAY))
                .append(Component.text("Willkommen, ", NamedTextColor.GRAY))
                .append(Component.text(player.getName(), NamedTextColor.AQUA))
                .append(Component.text("\n", NamedTextColor.GRAY))
                .build();
    }

    private Component createFooter(Player player) {
        int onlinePlayers = Bukkit.getOnlinePlayers().size();
        int maxPlayers = Bukkit.getMaxPlayers();
        int ping = player.getPing();

        return Component.text()
                .append(Component.text("\n", NamedTextColor.GRAY))
                .append(Component.text("Online: ", NamedTextColor.GRAY))
                .append(Component.text(onlinePlayers, NamedTextColor.AQUA))
                .append(Component.text("/", NamedTextColor.DARK_GRAY))
                .append(Component.text(maxPlayers, NamedTextColor.AQUA))
                .append(Component.text("   ", NamedTextColor.DARK_GRAY))
                .append(Component.text("Ping: ", NamedTextColor.GRAY))
                .append(Component.text(ping + "ms", ping < 60 ? NamedTextColor.GREEN : (ping < 150 ? NamedTextColor.YELLOW : NamedTextColor.RED)))
                .append(Component.text("\n\n", NamedTextColor.GRAY))
                .append(Component.text("Discord: ", NamedTextColor.BLUE))
                .append(Component.text("discord.gg/jf83c8yUNX", NamedTextColor.WHITE))
                .append(Component.text("\n", NamedTextColor.GRAY))
                .build();
    }
}