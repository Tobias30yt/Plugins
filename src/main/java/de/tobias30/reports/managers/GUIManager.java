package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.ChatLogEntry;
import de.tobias30.reports.models.ReportEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class GUIManager {

    private static final int PAGE_SIZE = 45;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final Component PREFIX = Component.text("[Reports] ", NamedTextColor.GOLD);

    private final Reports plugin;
    private final ReportManager reportManager;
    private final ChatLogManager chatLogManager;

    private final NamespacedKey keyTargetUuid;
    private final NamespacedKey keyReasonIndex;
    private final NamespacedKey keyReportedUuid;
    private final NamespacedKey keyLogIndex;

    public GUIManager(Reports plugin, ReportManager reportManager, ChatLogManager chatLogManager) {
        this.plugin = plugin;
        this.reportManager = reportManager;
        this.chatLogManager = chatLogManager;
        this.keyTargetUuid = new NamespacedKey(plugin, "target_uuid");
        this.keyReasonIndex = new NamespacedKey(plugin, "reason_index");
        this.keyReportedUuid = new NamespacedKey(plugin, "reported_uuid");
        this.keyLogIndex = new NamespacedKey(plugin, "log_index");
    }

    public void openPlayerSelection(Player player) {
        openPlayerSelection(player, 0);
    }

    public void openPlayerSelection(Player player, int page) {
        List<OfflinePlayer> knownPlayers = getKnownPlayers();
        int maxPage = Math.max(0, (knownPlayers.size() - 1) / PAGE_SIZE);
        int currentPage = Math.max(0, Math.min(page, maxPage));

        PlayerSelectHolder holder = new PlayerSelectHolder(currentPage);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Reports] Spieler waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, knownPlayers.size());
        for (int i = start; i < end; i++) {
            OfflinePlayer target = knownPlayers.get(i);
            inventory.setItem(i - start, createSelectablePlayerHead(target));
        }

        if (currentPage > 0) {
            inventory.setItem(45, createButton(Material.ARROW, "Zurueck", NamedTextColor.YELLOW));
        }

        if (currentPage < maxPage) {
            inventory.setItem(53, createButton(Material.ARROW, "Weiter", NamedTextColor.YELLOW));
        }

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openReasonSelection(Player player, UUID targetUuid) {
        ReasonSelectHolder holder = new ReasonSelectHolder(targetUuid);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Reports] Grund waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        List<String> reasons = ReportManager.REPORT_REASONS;
        for (int i = 0; i < reasons.size(); i++) {
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(reasons.get(i), NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Grund #" + (i + 1), NamedTextColor.GRAY),
                    Component.text("Klicken zum Fortfahren", NamedTextColor.DARK_GRAY)
            ));
            meta.getPersistentDataContainer().set(keyReasonIndex, PersistentDataType.INTEGER, i);
            item.setItemMeta(meta);
            inventory.setItem(i, item);
        }

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openReportConfirm(Player player, UUID targetUuid, String reason) {
        ReportConfirmHolder holder = new ReportConfirmHolder(targetUuid, reason);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("[Reports] Bestaetigen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        inventory.setItem(11, createButton(Material.RED_STAINED_GLASS_PANE, "Abbrechen", NamedTextColor.RED));
        inventory.setItem(13, createPlayerHead(targetUuid, "Spieler", NamedTextColor.GOLD));
        inventory.setItem(15, createButton(Material.GREEN_STAINED_GLASS_PANE, "Absenden", NamedTextColor.GREEN));

        ItemStack reasonItem = new ItemStack(Material.BOOK);
        ItemMeta reasonMeta = reasonItem.getItemMeta();
        reasonMeta.displayName(Component.text("Ausgewaehlter Grund", NamedTextColor.RED));
        reasonMeta.lore(List.of(Component.text(reason, NamedTextColor.WHITE)));
        reasonItem.setItemMeta(reasonMeta);
        inventory.setItem(22, reasonItem);

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openReportsOverview(Player player, int page) {
        List<ReportManager.ReportSummary> summaries = reportManager.getSummaries();
        int maxPage = Math.max(0, (summaries.size() - 1) / PAGE_SIZE);
        int currentPage = Math.max(0, Math.min(page, maxPage));

        ReportsOverviewHolder holder = new ReportsOverviewHolder(currentPage);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Reports] Uebersicht", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, summaries.size());

        for (int i = start; i < end; i++) {
            ReportManager.ReportSummary summary = summaries.get(i);
            int slot = i - start;
            inventory.setItem(slot, createSummaryHead(summary));
        }

        if (currentPage > 0) {
            inventory.setItem(45, createButton(Material.ARROW, "Zurueck", NamedTextColor.YELLOW));
        }

        if (currentPage < maxPage) {
            inventory.setItem(53, createButton(Material.ARROW, "Weiter", NamedTextColor.YELLOW));
        }

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openReportDetail(Player player, UUID reportedUuid, int index) {
        List<ReportEntry> entries = reportManager.getReportsFor(reportedUuid);
        if (entries.isEmpty()) {
            player.sendMessage(PREFIX.append(Component.text("Keine Reports gefunden.", NamedTextColor.RED)));
            openReportsOverview(player, 0);
            return;
        }

        int safeIndex = Math.max(0, Math.min(index, entries.size() - 1));
        ReportEntry entry = entries.get(safeIndex);

        ReportDetailHolder holder = new ReportDetailHolder(reportedUuid, safeIndex);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("[Reports] Details", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        ItemStack reason = new ItemStack(Material.BOOK);
        ItemMeta reasonMeta = reason.getItemMeta();
        reasonMeta.displayName(Component.text("Grund", NamedTextColor.RED));
        reasonMeta.lore(List.of(
                Component.text(entry.reason(), NamedTextColor.WHITE),
                Component.text("Zeit: " + formatEpoch(entry.timestamp()), NamedTextColor.GRAY),
                Component.text("Eintrag " + (safeIndex + 1) + "/" + entries.size(), NamedTextColor.DARK_GRAY)
        ));
        reason.setItemMeta(reasonMeta);
        inventory.setItem(11, reason);

        inventory.setItem(13, createPlayerHead(entry.reporter(), "Reporter", NamedTextColor.AQUA));
        inventory.setItem(15, createPlayerHead(reportedUuid, "Reported", NamedTextColor.GOLD));
        inventory.setItem(18, createButton(Material.BARRIER, "Zur Uebersicht", NamedTextColor.RED));
        inventory.setItem(20, createButton(Material.ENDER_PEARL, "Teleport zum Spieler", NamedTextColor.AQUA));
        inventory.setItem(24, createButton(Material.LAVA_BUCKET, "Report loeschen", NamedTextColor.RED));

        if (safeIndex > 0) {
            inventory.setItem(21, createButton(Material.ARROW, "Zurueck", NamedTextColor.YELLOW));
        }

        if (safeIndex + 1 < entries.size()) {
            inventory.setItem(23, createButton(Material.ARROW, "Weiter", NamedTextColor.YELLOW));
        }

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openChatLogs(Player player, int page) {
        List<ChatLogEntry> entries = chatLogManager.getEntriesNewestFirst();
        int maxPage = Math.max(0, (entries.size() - 1) / PAGE_SIZE);
        int currentPage = Math.max(0, Math.min(page, maxPage));

        ChatLogsHolder holder = new ChatLogsHolder(currentPage);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Reports] Chat-Logs", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, entries.size());

        for (int i = start; i < end; i++) {
            ChatLogEntry entry = entries.get(i);
            int slot = i - start;
            inventory.setItem(slot, createChatLogItem(entry, i));
        }

        if (currentPage > 0) {
            inventory.setItem(45, createButton(Material.ARROW, "Zurueck", NamedTextColor.YELLOW));
        }

        if (currentPage < maxPage) {
            inventory.setItem(53, createButton(Material.ARROW, "Weiter", NamedTextColor.YELLOW));
        }

        fillEmptyWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        Inventory topInventory = event.getView().getTopInventory();
        InventoryHolder holder = topInventory.getHolder();

        if (!(holder instanceof BaseHolder baseHolder)) {
            return;
        }

        if (event.getClickedInventory() == null || !Objects.equals(event.getClickedInventory(), topInventory)) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }

        switch (baseHolder.type()) {
            case PLAYER_SELECT -> handlePlayerSelectClick(player, clicked, event.getSlot(), (PlayerSelectHolder) baseHolder);
            case REASON_SELECT -> handleReasonSelectClick(player, clicked, (ReasonSelectHolder) baseHolder);
            case REPORT_CONFIRM -> handleReportConfirmClick(player, event.getSlot(), (ReportConfirmHolder) baseHolder);
            case REPORTS_OVERVIEW -> handleReportsOverviewClick(player, event.getSlot(), clicked, (ReportsOverviewHolder) baseHolder);
            case REPORT_DETAIL -> handleReportDetailClick(player, event.getSlot(), (ReportDetailHolder) baseHolder);
            case CHAT_LOGS -> handleChatLogsClick(player, event.getSlot(), clicked, (ChatLogsHolder) baseHolder);
        }
    }

    private void handlePlayerSelectClick(Player player, ItemStack clicked, int slot, PlayerSelectHolder holder) {
        if (slot == 45) {
            openPlayerSelection(player, holder.page - 1);
            return;
        }

        if (slot == 53) {
            openPlayerSelection(player, holder.page + 1);
            return;
        }

        if (clicked.getType() != Material.PLAYER_HEAD) {
            return;
        }

        ItemMeta meta = clicked.getItemMeta();
        String uuidString = meta.getPersistentDataContainer().get(keyTargetUuid, PersistentDataType.STRING);
        if (uuidString == null) {
            return;
        }

        try {
            UUID targetUuid = UUID.fromString(uuidString);
            openReasonSelection(player, targetUuid);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void handleReasonSelectClick(Player player, ItemStack clicked, ReasonSelectHolder holder) {
        ItemMeta meta = clicked.getItemMeta();
        Integer reasonIndex = meta.getPersistentDataContainer().get(keyReasonIndex, PersistentDataType.INTEGER);
        if (reasonIndex == null || reasonIndex < 0 || reasonIndex >= ReportManager.REPORT_REASONS.size()) {
            return;
        }

        String reason = ReportManager.REPORT_REASONS.get(reasonIndex);
        openReportConfirm(player, holder.targetUuid, reason);
    }

    private void handleReportConfirmClick(Player player, int slot, ReportConfirmHolder holder) {
        if (slot == 11) {
            player.closeInventory();
            return;
        }

        if (slot == 15) {
            reportManager.submitReport(player, holder.targetUuid, holder.reason);
            player.closeInventory();
        }
    }

    private void handleReportsOverviewClick(Player player, int slot, ItemStack clicked, ReportsOverviewHolder holder) {
        if (slot == 45) {
            openReportsOverview(player, holder.page - 1);
            return;
        }

        if (slot == 53) {
            openReportsOverview(player, holder.page + 1);
            return;
        }

        if (clicked.getType() != Material.PLAYER_HEAD) {
            return;
        }

        ItemMeta meta = clicked.getItemMeta();
        String uuidString = meta.getPersistentDataContainer().get(keyReportedUuid, PersistentDataType.STRING);
        if (uuidString == null) {
            return;
        }

        try {
            UUID reportedUuid = UUID.fromString(uuidString);
            openReportDetail(player, reportedUuid, 0);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void handleReportDetailClick(Player player, int slot, ReportDetailHolder holder) {
        if (slot == 18) {
            openReportsOverview(player, 0);
            return;
        }

        if (slot == 20) {
            Player target = Bukkit.getPlayer(holder.reportedUuid);
            if (target == null) {
                player.sendMessage(PREFIX.append(Component.text("Spieler ist nicht online.", NamedTextColor.RED)));
                return;
            }

            player.teleport(target.getLocation());
            player.sendMessage(PREFIX.append(Component.text("Du wurdest zu " + target.getName() + " teleportiert.", NamedTextColor.GREEN)));
            return;
        }

        if (slot == 24) {
            boolean deleted = reportManager.deleteReport(holder.reportedUuid, holder.index);
            if (!deleted) {
                player.sendMessage(PREFIX.append(Component.text("Report konnte nicht geloescht werden.", NamedTextColor.RED)));
                return;
            }

            List<ReportEntry> remaining = reportManager.getReportsFor(holder.reportedUuid);
            player.sendMessage(PREFIX.append(Component.text("Report geloescht.", NamedTextColor.GREEN)));
            if (remaining.isEmpty()) {
                openReportsOverview(player, 0);
                return;
            }

            openReportDetail(player, holder.reportedUuid, holder.index);
            return;
        }

        if (slot == 21) {
            openReportDetail(player, holder.reportedUuid, holder.index - 1);
            return;
        }

        if (slot == 23) {
            openReportDetail(player, holder.reportedUuid, holder.index + 1);
        }
    }

    private void handleChatLogsClick(Player player, int slot, ItemStack clicked, ChatLogsHolder holder) {
        if (slot == 45) {
            openChatLogs(player, holder.page - 1);
            return;
        }

        if (slot == 53) {
            openChatLogs(player, holder.page + 1);
            return;
        }

        ItemMeta meta = clicked.getItemMeta();
        Integer index = meta.getPersistentDataContainer().get(keyLogIndex, PersistentDataType.INTEGER);
        if (index == null) {
            return;
        }

        List<ChatLogEntry> entries = chatLogManager.getEntriesNewestFirst();
        if (index < 0 || index >= entries.size()) {
            return;
        }

        ChatLogEntry entry = entries.get(index);
        String prefix = entry.command() ? "Command" : "Message";
        player.sendMessage(PREFIX
                .append(Component.text("[" + entry.timestamp().format(TIME_FORMATTER) + "] [" + prefix + "] ", NamedTextColor.YELLOW))
                .append(Component.text(entry.content(), NamedTextColor.WHITE)));
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
    }

    private ItemStack createSummaryHead(ReportManager.ReportSummary summary) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(summary.reportedUuid());
        meta.setOwningPlayer(offlinePlayer);

        String name = offlinePlayer.getName() != null ? offlinePlayer.getName() : summary.reportedUuid().toString();
        meta.displayName(Component.text(name, NamedTextColor.GOLD));
        meta.lore(List.of(
                Component.text("Anzahl Reports: " + summary.reportCount(), NamedTextColor.RED),
                Component.text("Letzter Grund: " + summary.latestReason(), NamedTextColor.GRAY),
                Component.text("Zeit: " + formatEpoch(summary.lastTimestamp()), NamedTextColor.DARK_GRAY)
        ));

        meta.getPersistentDataContainer().set(keyReportedUuid, PersistentDataType.STRING, summary.reportedUuid().toString());
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createPlayerHead(UUID uuid, String label, NamedTextColor color) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
        meta.setOwningPlayer(offlinePlayer);

        String name = offlinePlayer.getName() != null ? offlinePlayer.getName() : uuid.toString();
        meta.displayName(Component.text(label + ": " + name, color));
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createSelectablePlayerHead(OfflinePlayer target) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(target);

        String name = target.getName() != null ? target.getName() : target.getUniqueId().toString().substring(0, 8);
        NamedTextColor color = target.isOnline() ? NamedTextColor.GREEN : NamedTextColor.YELLOW;
        String status = target.isOnline() ? "Online" : "Offline";

        meta.displayName(Component.text(name, color));
        meta.lore(List.of(
                Component.text(status, NamedTextColor.GRAY),
                Component.text("Klicken zum Auswaehlen", NamedTextColor.DARK_GRAY)
        ));
        meta.getPersistentDataContainer().set(keyTargetUuid, PersistentDataType.STRING, target.getUniqueId().toString());
        head.setItemMeta(meta);
        return head;
    }

    private List<OfflinePlayer> getKnownPlayers() {
        List<OfflinePlayer> players = new ArrayList<>(List.of(Bukkit.getOfflinePlayers()));
        players.sort(Comparator
                .comparingLong(OfflinePlayer::getLastPlayed).reversed()
                .thenComparing(player -> {
                    String name = player.getName();
                    return name == null ? player.getUniqueId().toString() : name.toLowerCase();
                }));
        return players;
    }

    private ItemStack createChatLogItem(ChatLogEntry entry, int index) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        if (entry.playerUuid() != null) {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(entry.playerUuid());
            meta.setOwningPlayer(offlinePlayer);
        } else {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(entry.playerName());
            meta.setOwningPlayer(offlinePlayer);
        }

        meta.displayName(Component.text(entry.displayName(), entry.command() ? NamedTextColor.RED : NamedTextColor.AQUA));
        meta.lore(List.of(
                Component.text("Spieler: " + entry.playerName(), NamedTextColor.GRAY),
                Component.text("Zeit: " + entry.timestamp().format(TIME_FORMATTER), NamedTextColor.DARK_GRAY),
                Component.text("Klicken zum Anzeigen", NamedTextColor.YELLOW)
        ));

        meta.getPersistentDataContainer().set(keyLogIndex, PersistentDataType.INTEGER, index);
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createButton(Material material, String name, NamedTextColor color) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, color));
        item.setItemMeta(meta);
        return item;
    }

    private void fillEmptyWithGrayPanes(Inventory inventory) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.displayName(Component.text(" ", NamedTextColor.DARK_GRAY));
        filler.setItemMeta(fillerMeta);

        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    private String formatEpoch(long epochMilli) {
        LocalDateTime localDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMilli), ZoneId.systemDefault());
        return localDateTime.format(TIME_FORMATTER);
    }

    public enum GuiType {
        PLAYER_SELECT,
        REASON_SELECT,
        REPORT_CONFIRM,
        REPORTS_OVERVIEW,
        REPORT_DETAIL,
        CHAT_LOGS
    }

    private abstract static class BaseHolder implements InventoryHolder {

        private final GuiType type;
        private Inventory inventory;

        protected BaseHolder(GuiType type) {
            this.type = type;
        }

        public GuiType type() {
            return type;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static final class PlayerSelectHolder extends BaseHolder {

        private final int page;

        private PlayerSelectHolder(int page) {
            super(GuiType.PLAYER_SELECT);
            this.page = page;
        }
    }

    private static final class ReasonSelectHolder extends BaseHolder {

        private final UUID targetUuid;

        private ReasonSelectHolder(UUID targetUuid) {
            super(GuiType.REASON_SELECT);
            this.targetUuid = targetUuid;
        }
    }

    private static final class ReportsOverviewHolder extends BaseHolder {

        private final int page;

        private ReportsOverviewHolder(int page) {
            super(GuiType.REPORTS_OVERVIEW);
            this.page = page;
        }
    }

    private static final class ReportConfirmHolder extends BaseHolder {

        private final UUID targetUuid;
        private final String reason;

        private ReportConfirmHolder(UUID targetUuid, String reason) {
            super(GuiType.REPORT_CONFIRM);
            this.targetUuid = targetUuid;
            this.reason = reason;
        }
    }

    private static final class ReportDetailHolder extends BaseHolder {

        private final UUID reportedUuid;
        private final int index;

        private ReportDetailHolder(UUID reportedUuid, int index) {
            super(GuiType.REPORT_DETAIL);
            this.reportedUuid = reportedUuid;
            this.index = index;
        }
    }

    private static final class ChatLogsHolder extends BaseHolder {

        private final int page;

        private ChatLogsHolder(int page) {
            super(GuiType.CHAT_LOGS);
            this.page = page;
        }
    }
}
