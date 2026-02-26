package de.tobias30.reports.listeners;

import de.tobias30.reports.Reports;
import de.tobias30.reports.managers.AdminGuiManager;
import de.tobias30.reports.managers.AnvilSearchManager;
import de.tobias30.reports.managers.ChatLogManager;
import de.tobias30.reports.managers.GUIManager;
import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.managers.ReportManager;
import de.tobias30.reports.managers.TeamGuiManager;
import de.tobias30.reports.models.PunishmentEntry;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class EventListener implements Listener {

    private final Reports plugin;
    private final ReportManager reportManager;
    private final ChatLogManager chatLogManager;
    private final PunishmentManager punishmentManager;
    private final GUIManager guiManager;
    private final AdminGuiManager adminGuiManager;
    private final TeamGuiManager teamGuiManager;
    private final AnvilSearchManager anvilSearchManager;

    public EventListener(Reports plugin, ReportManager reportManager, ChatLogManager chatLogManager, PunishmentManager punishmentManager, GUIManager guiManager, AdminGuiManager adminGuiManager, TeamGuiManager teamGuiManager, AnvilSearchManager anvilSearchManager) {
        this.plugin = plugin;
        this.reportManager = reportManager;
        this.chatLogManager = chatLogManager;
        this.punishmentManager = punishmentManager;
        this.guiManager = guiManager;
        this.adminGuiManager = adminGuiManager;
        this.teamGuiManager = teamGuiManager;
        this.anvilSearchManager = anvilSearchManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMutedChat(AsyncChatEvent event) {
        PunishmentEntry mute = punishmentManager.getActiveMute(event.getPlayer().getUniqueId());
        if (mute == null) {
            return;
        }

        event.setCancelled(true);
        plugin.getServer().getScheduler().runTask(plugin, () -> event.getPlayer().sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text(punishmentManager.createMuteStatusText(mute), NamedTextColor.RED))));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());
        chatLogManager.logMessage(event.getPlayer(), plainMessage);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        chatLogManager.logCommand(event.getPlayer(), event.getMessage());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        PunishmentEntry ban = punishmentManager.getActiveBan(event.getUniqueId());
        if (ban == null) {
            return;
        }

        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, punishmentManager.createBanKickText(ban));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp() && !player.hasPermission("reports.admin")) {
            return;
        }

        int newCount = reportManager.getNewReportsForAdmin(player.getUniqueId());
        String suffix = newCount == 1 ? " report." : " reports.";
        player.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text("You have " + newCount + " new" + suffix, NamedTextColor.YELLOW)));
        if (newCount > 1) {
            player.sendMessage(Component.text("Bitte checke mit /reports die Reports.", NamedTextColor.GRAY));
        }

        reportManager.markAdminSeenNow(player.getUniqueId());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        guiManager.handleClick(event);
        adminGuiManager.handleClick(event);
        teamGuiManager.handleClick(event);
        anvilSearchManager.handleAnvilClick(event);
    }
}
