package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import de.tobias30.reports.models.PunishmentEntry;
import de.tobias30.reports.util.DurationParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class AdminGuiManager {

    private static final Component PREFIX = Component.text("[Reports] ", NamedTextColor.GOLD);

    private static final List<String> REASONS = List.of(
            "⚔️ Cheating / Hacking",
            "🚀 Fly Hack",
            "💥 Kill Aura",
            "👁️ X-Ray",
            "🖱️ AutoClicker",
            "🔧 Bug Abuse",
            "🔨 Griefing",
            "🏘️ Base Zerstörung",
            "💬 Spam",
            "📢 Werbung",
            "😡 Beleidigung",
            "☠️ Drohungen",
            "👿 Rassismus",
            "🔥 Toxic Behavior",
            "🤖 Bot-ähnliches Verhalten",
            "❌ Unangemessener Name",
            "🚫 Unangemessenes Profil",
            "🎭 Impersonation",
            "👥 Teaming",
            "⚠️ Wiederholter Verstoß",
            "🎮 Sonstiges"
    );

    private static final List<TimeOption> TIME_OPTIONS = List.of(
            new TimeOption("15m", 15L * 60_000L),
            new TimeOption("30m", 30L * 60_000L),
            new TimeOption("1h", 60L * 60_000L),
            new TimeOption("6h", 6L * 60L * 60_000L),
            new TimeOption("12h", 12L * 60L * 60_000L),
            new TimeOption("1d", 24L * 60L * 60_000L),
            new TimeOption("3d", 3L * 24L * 60L * 60_000L),
            new TimeOption("7d", 7L * 24L * 60L * 60_000L),
            new TimeOption("30d", 30L * 24L * 60L * 60_000L)
    );

    private final Reports plugin;
    private final PunishmentManager punishmentManager;

    private final NamespacedKey actionKey;
    private final NamespacedKey durationKey;
    private final NamespacedKey reasonKey;
    private final NamespacedKey targetKey;

    public AdminGuiManager(Reports plugin, PunishmentManager punishmentManager) {
        this.plugin = plugin;
        this.punishmentManager = punishmentManager;
        this.actionKey = new NamespacedKey(plugin, "admin_action");
        this.durationKey = new NamespacedKey(plugin, "admin_duration");
        this.reasonKey = new NamespacedKey(plugin, "admin_reason");
        this.targetKey = new NamespacedKey(plugin, "admin_target");
    }

    public void openAdminBMenu(Player player) {
        PlayerSelectHolder holder = new PlayerSelectHolder();
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Admin] Spieler waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (slot >= 45) {
                break;
            }
            inventory.setItem(slot++, createPlayerHead(target));
        }

        fillWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    public void openAdminCommands(Player player) {
        openActionSelect(player, null, null);
    }

    public void handleClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder rawHolder = top.getHolder();
        if (!(rawHolder instanceof BaseHolder holder)) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() == null || !Objects.equals(event.getClickedInventory(), top)) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }

        switch (holder.type()) {
            case PLAYER_SELECT -> onPlayerSelected(player, clicked);
            case ACTION_SELECT -> onActionSelected(player, clicked, (ActionSelectHolder) holder);
            case COMMAND_PLAYER_SELECT -> onCommandPlayerSelected(player, clicked, (CommandPlayerSelectHolder) holder);
            case TIME_SELECT -> onTimeSelected(player, clicked, (TimeSelectHolder) holder);
            case REASON_SELECT -> onReasonSelected(player, clicked, (ReasonSelectHolder) holder);
        }
    }

    private void onPlayerSelected(Player admin, ItemStack clicked) {
        String uuidRaw = getString(clicked, targetKey);
        if (uuidRaw == null) {
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(uuidRaw);
        } catch (IllegalArgumentException ignored) {
            return;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        String targetName = target != null ? target.getName() : uuidRaw;
        openActionSelect(admin, targetUuid, targetName);
    }

    private void onActionSelected(Player admin, ItemStack clicked, ActionSelectHolder holder) {
        ActionType action = actionFromItem(clicked);
        if (action == null) {
            return;
        }

        if (!canUseAction(admin, action)) {
            admin.sendMessage(PREFIX.append(Component.text("Keine Berechtigung fuer " + action.label + ".", NamedTextColor.RED)));
            return;
        }

        if (holder.targetUuid == null) {
            openCommandPlayerSelect(admin, action);
            return;
        }

        continueActionFlow(admin, holder.targetUuid, holder.targetName, action, -1L);
    }

    private void onCommandPlayerSelected(Player admin, ItemStack clicked, CommandPlayerSelectHolder holder) {
        String uuidRaw = getString(clicked, targetKey);
        if (uuidRaw == null) {
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(uuidRaw);
        } catch (IllegalArgumentException ignored) {
            return;
        }

        Player target = Bukkit.getPlayer(targetUuid);
        String targetName = target != null ? target.getName() : uuidRaw;
        continueActionFlow(admin, targetUuid, targetName, holder.action, -1L);
    }

    private void onTimeSelected(Player admin, ItemStack clicked, TimeSelectHolder holder) {
        Long duration = getLong(clicked, durationKey);
        if (duration == null || duration <= 0L) {
            return;
        }

        continueActionFlow(admin, holder.targetUuid, holder.targetName, holder.action, duration);
    }

    private void onReasonSelected(Player admin, ItemStack clicked, ReasonSelectHolder holder) {
        String reason = getString(clicked, reasonKey);
        if (reason == null) {
            return;
        }

        executeAction(admin, holder.targetUuid, holder.targetName, holder.action, holder.durationMillis, reason);
        admin.closeInventory();
    }

    private void continueActionFlow(Player admin, UUID targetUuid, String targetName, ActionType action, long durationMillis) {
        if (action.requiresTime && durationMillis <= 0L) {
            openTimeSelect(admin, action, targetUuid, targetName);
            return;
        }

        if (action.requiresReason) {
            openReasonSelect(admin, action, targetUuid, targetName, durationMillis);
            return;
        }

        executeAction(admin, targetUuid, targetName, action, durationMillis, "Kein Grund angegeben");
        admin.closeInventory();
    }

    private void executeAction(Player admin, UUID targetUuid, String targetName, ActionType action, long durationMillis, String reason) {
        String source = admin.getName();
        switch (action) {
            case BAN -> {
                PunishmentEntry entry = punishmentManager.ban(targetUuid, targetName, reason, source, -1L);
                Player online = Bukkit.getPlayer(targetUuid);
                if (online != null) {
                    online.kick(punishmentManager.createBanKickComponent(entry));
                }
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde permanent gebannt.", NamedTextColor.GREEN)));
            }
            case TEMPBAN -> {
                long expiresAt = System.currentTimeMillis() + durationMillis;
                PunishmentEntry entry = punishmentManager.ban(targetUuid, targetName, reason, source, expiresAt);
                Player online = Bukkit.getPlayer(targetUuid);
                if (online != null) {
                    online.kick(punishmentManager.createBanKickComponent(entry));
                }
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde fuer " + DurationParser.formatRemaining(durationMillis) + " gebannt.", NamedTextColor.GREEN)));
            }
            case UNBAN -> {
                boolean removed = punishmentManager.unban(targetUuid, source);
                if (!removed) {
                    admin.sendMessage(PREFIX.append(Component.text(targetName + " ist nicht gebannt.", NamedTextColor.RED)));
                } else {
                    admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde entbannt.", NamedTextColor.GREEN)));
                }
            }
            case MUTE -> {
                punishmentManager.mute(targetUuid, targetName, reason, source, -1L);
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde permanent gemutet.", NamedTextColor.GREEN)));
                Player online = Bukkit.getPlayer(targetUuid);
                if (online != null) {
                    online.sendMessage(PREFIX.append(Component.text("Du wurdest gemutet. Grund: " + reason, NamedTextColor.RED)));
                }
            }
            case TEMPMUTE -> {
                long expiresAt = System.currentTimeMillis() + durationMillis;
                punishmentManager.mute(targetUuid, targetName, reason, source, expiresAt);
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde fuer " + DurationParser.formatRemaining(durationMillis) + " gemutet.", NamedTextColor.GREEN)));
                Player online = Bukkit.getPlayer(targetUuid);
                if (online != null) {
                    online.sendMessage(PREFIX.append(Component.text("Du wurdest temporaer gemutet. Grund: " + reason, NamedTextColor.RED)));
                }
            }
            case UNMUTE -> {
                boolean removed = punishmentManager.unmute(targetUuid, source);
                if (!removed) {
                    admin.sendMessage(PREFIX.append(Component.text(targetName + " ist nicht gemutet.", NamedTextColor.RED)));
                } else {
                    admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde entmutet.", NamedTextColor.GREEN)));
                }
            }
            case KICK -> {
                Player online = Bukkit.getPlayer(targetUuid);
                if (online == null) {
                    admin.sendMessage(PREFIX.append(Component.text("Spieler ist nicht online.", NamedTextColor.RED)));
                    return;
                }

                online.kick(Component.text("Du wurdest gekickt.\nGrund: " + reason, NamedTextColor.RED));
                punishmentManager.addKickHistory(targetUuid, targetName, reason, source);
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde gekickt.", NamedTextColor.GREEN)));
            }
            case WARN -> {
                punishmentManager.addWarning(targetUuid, targetName, reason, source);
                admin.sendMessage(PREFIX.append(Component.text(targetName + " wurde verwarnt.", NamedTextColor.GREEN)));
                Player online = Bukkit.getPlayer(targetUuid);
                if (online != null) {
                    online.sendMessage(PREFIX.append(Component.text("Du wurdest verwarnt. Grund: " + reason, NamedTextColor.RED)));
                }
            }
        }
    }

    private boolean canUseAction(Player player, ActionType action) {
        return player.isOp() || player.hasPermission("reports.admin") || player.hasPermission(action.permission);
    }

    private void openActionSelect(Player player, UUID targetUuid, String targetName) {
        ActionSelectHolder holder = new ActionSelectHolder(targetUuid, targetName);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Admin] Aktion waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int slot = 10;
        for (ActionType action : ActionType.values()) {
            if (slot % 9 == 8) {
                slot += 2;
            }
            if (slot >= 44) {
                break;
            }
            inventory.setItem(slot++, createActionItem(action));
        }

        fillWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    private void openCommandPlayerSelect(Player player, ActionType action) {
        CommandPlayerSelectHolder holder = new CommandPlayerSelectHolder(action);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Admin] Spieler waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (slot >= 45) {
                break;
            }
            inventory.setItem(slot++, createPlayerHead(target));
        }

        fillWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    private void openTimeSelect(Player player, ActionType action, UUID targetUuid, String targetName) {
        TimeSelectHolder holder = new TimeSelectHolder(action, targetUuid, targetName);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("[Admin] Zeit waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int slot = 0;
        for (TimeOption option : TIME_OPTIONS) {
            if (slot >= 18) {
                break;
            }

            ItemStack item = new ItemStack(Material.CLOCK);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(option.label, NamedTextColor.YELLOW));
            meta.lore(List.of(Component.text("Klicken zum Auswaehlen", NamedTextColor.GRAY)));
            meta.getPersistentDataContainer().set(durationKey, PersistentDataType.LONG, option.millis);
            item.setItemMeta(meta);
            inventory.setItem(slot++, item);
        }

        fillWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    private void openReasonSelect(Player player, ActionType action, UUID targetUuid, String targetName, long durationMillis) {
        ReasonSelectHolder holder = new ReasonSelectHolder(action, targetUuid, targetName, durationMillis);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("[Admin] Grund waehlen", NamedTextColor.GOLD));
        holder.setInventory(inventory);

        int slot = 0;
        for (String reason : REASONS) {
            if (slot >= 45) {
                break;
            }
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(reason, NamedTextColor.RED));
            meta.getPersistentDataContainer().set(reasonKey, PersistentDataType.STRING, reason);
            item.setItemMeta(meta);
            inventory.setItem(slot++, item);
        }

        fillWithGrayPanes(inventory);
        player.openInventory(inventory);
    }

    private ItemStack createPlayerHead(Player target) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(target);
        meta.displayName(Component.text(target.getName(), NamedTextColor.YELLOW));
        meta.lore(List.of(Component.text("Online", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(targetKey, PersistentDataType.STRING, target.getUniqueId().toString());
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createActionItem(ActionType action) {
        ItemStack item = new ItemStack(action.material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(action.label, action.color));

        List<Component> lore = new ArrayList<>();
        if (action.requiresTime) {
            lore.add(Component.text("Benoetigt Zeit", NamedTextColor.GRAY));
        }
        if (action.requiresReason) {
            lore.add(Component.text("Benoetigt Grund", NamedTextColor.GRAY));
        }
        if (lore.isEmpty()) {
            lore.add(Component.text("Sofort ausfuehren", NamedTextColor.GRAY));
        }
        meta.lore(lore);

        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action.name());
        item.setItemMeta(meta);
        return item;
    }

    private ActionType actionFromItem(ItemStack item) {
        String raw = getString(item, actionKey);
        if (raw == null) {
            return null;
        }

        try {
            return ActionType.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String getString(ItemStack item, NamespacedKey key) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    private Long getLong(ItemStack item, NamespacedKey key) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(key, PersistentDataType.LONG);
    }

    private void fillWithGrayPanes(Inventory inventory) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.displayName(Component.text(" ", NamedTextColor.DARK_GRAY));
        filler.setItemMeta(meta);

        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    private enum HolderType {
        PLAYER_SELECT,
        ACTION_SELECT,
        COMMAND_PLAYER_SELECT,
        TIME_SELECT,
        REASON_SELECT
    }

    private enum ActionType {
        BAN("Ban", Material.REDSTONE_BLOCK, NamedTextColor.RED, false, true, "reports.punish.ban"),
        TEMPBAN("TempBan", Material.CLOCK, NamedTextColor.RED, true, true, "reports.punish.tempban"),
        UNBAN("Unban", Material.SLIME_BALL, NamedTextColor.GREEN, false, false, "reports.punish.unban"),
        MUTE("Mute", Material.OAK_SIGN, NamedTextColor.RED, false, true, "reports.punish.mute"),
        TEMPMUTE("TempMute", Material.CLOCK, NamedTextColor.RED, true, true, "reports.punish.tempmute"),
        UNMUTE("Unmute", Material.SLIME_BALL, NamedTextColor.GREEN, false, false, "reports.punish.unmute"),
        KICK("Kick", Material.IRON_BOOTS, NamedTextColor.YELLOW, false, true, "reports.punish.kick"),
        WARN("Warn", Material.PAPER, NamedTextColor.GOLD, false, true, "reports.punish.warn");

        private final String label;
        private final Material material;
        private final NamedTextColor color;
        private final boolean requiresTime;
        private final boolean requiresReason;
        private final String permission;

        ActionType(String label, Material material, NamedTextColor color, boolean requiresTime, boolean requiresReason, String permission) {
            this.label = label;
            this.material = material;
            this.color = color;
            this.requiresTime = requiresTime;
            this.requiresReason = requiresReason;
            this.permission = permission;
        }
    }

    private abstract static class BaseHolder implements InventoryHolder {

        private final HolderType type;
        private Inventory inventory;

        protected BaseHolder(HolderType type) {
            this.type = type;
        }

        public HolderType type() {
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

        private PlayerSelectHolder() {
            super(HolderType.PLAYER_SELECT);
        }
    }

    private static final class ActionSelectHolder extends BaseHolder {

        private final UUID targetUuid;
        private final String targetName;

        private ActionSelectHolder(UUID targetUuid, String targetName) {
            super(HolderType.ACTION_SELECT);
            this.targetUuid = targetUuid;
            this.targetName = targetName;
        }
    }

    private static final class CommandPlayerSelectHolder extends BaseHolder {

        private final ActionType action;

        private CommandPlayerSelectHolder(ActionType action) {
            super(HolderType.COMMAND_PLAYER_SELECT);
            this.action = action;
        }
    }

    private static final class TimeSelectHolder extends BaseHolder {

        private final ActionType action;
        private final UUID targetUuid;
        private final String targetName;

        private TimeSelectHolder(ActionType action, UUID targetUuid, String targetName) {
            super(HolderType.TIME_SELECT);
            this.action = action;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
        }
    }

    private static final class ReasonSelectHolder extends BaseHolder {

        private final ActionType action;
        private final UUID targetUuid;
        private final String targetName;
        private final long durationMillis;

        private ReasonSelectHolder(ActionType action, UUID targetUuid, String targetName, long durationMillis) {
            super(HolderType.REASON_SELECT);
            this.action = action;
            this.targetUuid = targetUuid;
            this.targetName = targetName;
            this.durationMillis = durationMillis;
        }
    }

    private record TimeOption(String label, long millis) {
    }
}
