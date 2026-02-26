package de.tobias30.reports.managers;

import de.tobias30.reports.Reports;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;

public final class AnvilSearchManager {
    
    private final Reports plugin;
    private final TeamManager teamManager;
    private TeamGuiManager teamGuiManager;
    
    private final NamespacedKey keySearchType;
    private final NamespacedKey keyInputValue;
    
    public AnvilSearchManager(Reports plugin, TeamManager teamManager, TeamGuiManager teamGuiManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.teamGuiManager = teamGuiManager;
        this.keySearchType = new NamespacedKey(plugin, "anvil_search_type");
        this.keyInputValue = new NamespacedKey(plugin, "anvil_input");
    }
    
    public void setTeamGuiManager(TeamGuiManager teamGuiManager) {
        this.teamGuiManager = teamGuiManager;
    }
    
    public void openAnvilForTeamName(Player player) {
        Inventory anvilInventory = createAnvilInventory(player, "Team Name", "Gebe Team-Namen ein");
        markAnvilInventory(anvilInventory, "CREATE_TEAM");
        player.openInventory(anvilInventory);
    }
    
    public void openAnvilForSearch(Player player) {
        Inventory anvilInventory = createAnvilInventory(player, "Team Suchen", "Gebe Team-Namen ein");
        markAnvilInventory(anvilInventory, "SEARCH_TEAM");
        player.openInventory(anvilInventory);
    }
    
    public void handleAnvilClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;
        
        String searchType = getAnvilType(event.getClickedInventory());
        if (searchType == null) return;
        
        event.setCancelled(true);
        
        // Slot 2 is the result slot in anvil
        if (event.getSlot() == 2) {
            ItemStack result = event.getCurrentItem();
            if (result != null && !result.getType().isAir()) {
                String input = result.getItemMeta() != null ? 
                    result.getItemMeta().getDisplayName() : "";
                
                player.closeInventory();
                
                if ("CREATE_TEAM".equals(searchType)) {
                    handleCreateTeam(player, input);
                } else if ("SEARCH_TEAM".equals(searchType)) {
                    handleSearchTeam(player, input);
                }
            }
        }
    }
    
    private void handleCreateTeam(Player player, String teamName) {
        if (teamName == null || teamName.isEmpty()) {
            player.sendMessage(Component.text("[Teams] ", NamedTextColor.AQUA)
                    .append(Component.text("Ungültiger Team-Name!", NamedTextColor.RED)));
            return;
        }
        
        // Remove color codes if present
        teamName = teamName.replaceAll("§[0-9a-f]", "");
        
        if (teamManager.createTeam(player.getUniqueId(), teamName)) {
            player.sendMessage(Component.text("[Teams] ", NamedTextColor.AQUA)
                    .append(Component.text("Team '" + teamName + "' erfolgreich erstellt!", NamedTextColor.GREEN)));
            teamGuiManager.openTeamMenu(player);
        } else {
            player.sendMessage(Component.text("[Teams] ", NamedTextColor.AQUA)
                    .append(Component.text("Team konnte nicht erstellt werden! (Name bereits vergeben oder ungültig)", NamedTextColor.RED)));
            teamGuiManager.openTeamMenu(player);
        }
    }
    
    private void handleSearchTeam(Player player, String searchTerm) {
        if (searchTerm == null || searchTerm.isEmpty()) {
            teamGuiManager.openBrowseTeams(player, 0);
            return;
        }
        
        searchTerm = searchTerm.toLowerCase().replaceAll("§[0-9a-f]", "");
        
        teamGuiManager.openSearchResults(player, searchTerm);
    }
    
    private Inventory createAnvilInventory(Player player, String title, String inputPlaceholder) {
        Inventory inventory = Bukkit.createInventory(null, 27, Component.text(title, NamedTextColor.GOLD));
        
        // Input slot
        ItemStack input = new ItemStack(Material.PAPER);
        ItemMeta inputMeta = input.getItemMeta();
        inputMeta.displayName(Component.text(inputPlaceholder, NamedTextColor.GRAY));
        input.setItemMeta(inputMeta);
        inventory.setItem(0, input);
        
        inventory.setItem(1, new ItemStack(Material.BRICKS));
        
        // Result slot
        ItemStack result = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta resultMeta = result.getItemMeta();
        resultMeta.displayName(Component.text("Klick zum Bestätigen", NamedTextColor.GREEN));
        result.setItemMeta(resultMeta);
        inventory.setItem(2, result);
        
        return inventory;
    }
    
    private void markAnvilInventory(Inventory inventory, String type) {
        ItemStack marker = new ItemStack(Material.BARRIER);
        ItemMeta meta = marker.getItemMeta();
        meta.getPersistentDataContainer().set(keySearchType, PersistentDataType.STRING, type);
        marker.setItemMeta(meta);
        inventory.setItem(26, marker);
    }
    
    private String getAnvilType(Inventory inventory) {
        ItemStack marker = inventory.getItem(26);
        if (marker != null && marker.getItemMeta() != null) {
            return marker.getItemMeta().getPersistentDataContainer()
                    .get(keySearchType, PersistentDataType.STRING);
        }
        return null;
    }
}
