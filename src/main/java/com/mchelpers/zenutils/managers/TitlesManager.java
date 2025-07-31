package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

public class TitlesManager {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private FileConfiguration titlesConfig;
    private FileConfiguration dataConfig;
    private File dataFile;
    private final Map<UUID, String> playerTitles;
    private final Map<String, TitleInfo> availableTitles;

    public TitlesManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.playerTitles = new HashMap<>();
        this.availableTitles = new HashMap<>();
        loadTitlesConfig();
        loadTitles();
        loadDataConfig();
        loadPlayerData();
    }

    private void loadTitlesConfig() {
        File titlesFile = new File(plugin.getDataFolder(), "titles.yml");
        
        if (!titlesFile.exists()) {
            plugin.saveResource("titles.yml", false);
        }
        
        this.titlesConfig = YamlConfiguration.loadConfiguration(titlesFile);
        
        // Load defaults
        InputStream defaultStream = plugin.getResource("titles.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            titlesConfig.setDefaults(defaultConfig);
        }
    }

    private void loadDataConfig() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        
        if (!dataFile.exists()) {
            plugin.saveResource("data.yml", false);
        }
        
        this.dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        
        // Load defaults if needed
        InputStream defaultStream = plugin.getResource("data.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            dataConfig.setDefaults(defaultConfig);
        }
    }

    private void loadPlayerData() {
        if (dataConfig.contains("players")) {
            for (String uuidString : dataConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID playerUUID = UUID.fromString(uuidString);
                    String titleId = dataConfig.getString("players." + uuidString + ".title");
                    
                    if (titleId != null && availableTitles.containsKey(titleId)) {
                        playerTitles.put(playerUUID, titleId);
                    }
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in data.yml: " + uuidString);
                }
            }
        }
        
        plugin.getLogger().info("Loaded title data for " + playerTitles.size() + " players");
    }

    private void savePlayerData() {
        try {
            // Update metadata
            dataConfig.set("metadata.last-save", System.currentTimeMillis());
            
            // We need to preserve existing tag data, so we only update title data
            for (Map.Entry<UUID, String> entry : playerTitles.entrySet()) {
                String uuidString = entry.getKey().toString();
                dataConfig.set("players." + uuidString + ".title", entry.getValue());
                dataConfig.set("players." + uuidString + ".last-updated", System.currentTimeMillis());
            }
            
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save player data: " + e.getMessage());
        }
    }

    public void reloadTitles() {
        // Save current data before reloading
        savePlayerData();
        
        // Clear existing data
        availableTitles.clear();
        playerTitles.clear();
        
        // Reload configuration files
        loadTitlesConfig();
        loadTitles();
        loadDataConfig();
        loadPlayerData();
        
        // Remove invalid player titles (titles that no longer exist or are disabled)
        Set<UUID> playersToRemove = new HashSet<>();
        for (Map.Entry<UUID, String> entry : playerTitles.entrySet()) {
            String titleId = entry.getValue();
            if (!availableTitles.containsKey(titleId)) {
                playersToRemove.add(entry.getKey());
            }
        }
        
        // Remove invalid player title assignments
        for (UUID playerId : playersToRemove) {
            playerTitles.remove(playerId);
        }
        
        // Save cleaned data
        if (!playersToRemove.isEmpty()) {
            savePlayerData();
            plugin.getLogger().info("Removed " + playersToRemove.size() + " invalid title assignments");
        }
    }

    private void loadTitles() {
        ConfigurationSection titlesSection = titlesConfig.getConfigurationSection("titles");
        if (titlesSection != null) {
            for (String key : titlesSection.getKeys(false)) {
                ConfigurationSection titleSection = titlesSection.getConfigurationSection(key);
                if (titleSection != null) {
                    // Only load titles that are explicitly enabled
                    boolean enabled = titleSection.getBoolean("enabled", true);
                    if (enabled) {
                        TitleInfo titleInfo = new TitleInfo(
                            key,
                            titleSection.getString("display", key),
                            titleSection.getString("material", "NAME_TAG"),
                            titleSection.getString("name", "&f" + key),
                            titleSection.getStringList("lore"),
                            titleSection.getString("permission", "zenutils.titles." + key),
                            enabled,
                            titleSection.getInt("slot", -1) // Get specific slot for this title
                        );
                        availableTitles.put(key, titleInfo);
                    }
                }
            }
        }
    }

    public void setPlayerTitle(Player player, String titleId) {
        if (availableTitles.containsKey(titleId)) {
            playerTitles.put(player.getUniqueId(), titleId);
            savePlayerData();
        }
    }

    public void removePlayerTitle(Player player) {
        playerTitles.remove(player.getUniqueId());
        savePlayerData();
    }

    public String getPlayerTitle(Player player) {
        if (player == null) return null;
        String titleId = playerTitles.get(player.getUniqueId());
        // Validate that the title still exists and is enabled
        if (titleId != null && !availableTitles.containsKey(titleId)) {
            playerTitles.remove(player.getUniqueId());
            return null;
        }
        return titleId;
    }

    public String getPlayerTitleDisplay(Player player) {
        String titleId = getPlayerTitle(player);
        if (titleId != null && availableTitles.containsKey(titleId)) {
            return availableTitles.get(titleId).getDisplay();
        }
        return "";
    }

    public boolean hasPlayerTitle(Player player) {
        if (player == null) return false;
        return getPlayerTitle(player) != null;
    }

    public boolean hasTitlePermission(Player player, String titleId) {
        if (player == null) return false;
        TitleInfo titleInfo = availableTitles.get(titleId);
        if (titleInfo == null) return false;
        return player.hasPermission(titleInfo.getPermission());
    }

    public Map<String, TitleInfo> getAvailableTitles() {
        return new HashMap<>(availableTitles);
    }

    public List<String> getUnlockedTitles(Player player) {
        List<String> unlockedTitles = new ArrayList<>();
        for (Map.Entry<String, TitleInfo> entry : availableTitles.entrySet()) {
            if (hasTitlePermission(player, entry.getKey())) {
                unlockedTitles.add(entry.getKey());
            }
        }
        return unlockedTitles;
    }

    public boolean isValidTitle(String titleId) {
        return availableTitles.containsKey(titleId);
    }

    public void saveData() {
        savePlayerData();
    }

    public String getTitlesGUITitle() {
        return titlesConfig.getString("gui.title", "&6&lPlayer Titles");
    }

    public int getTitlesGUISize() {
        return titlesConfig.getInt("gui.size", 54);
    }

    public boolean isTitlesPaginationEnabled() {
        return titlesConfig.getBoolean("gui.pagination.enabled", true);
    }

    public List<Integer> getTitlesSeparatorSlots() {
        return titlesConfig.getIntegerList("gui.separator.slots");
    }

    public String getTitlesSeparatorMaterial() {
        return titlesConfig.getString("gui.separator.material", "BLUE_STAINED_GLASS_PANE");
    }

    public String getTitlesSeparatorName() {
        return titlesConfig.getString("gui.separator.name", " ");
    }

    // New methods for remove title button
    public int getTitlesRemoveSlot() {
        return titlesConfig.getInt("gui.remove-title.slot", 0);
    }

    public String getTitlesRemoveMaterial() {
        return titlesConfig.getString("gui.remove-title.material", "BARRIER");
    }

    public String getTitlesRemoveName() {
        return titlesConfig.getString("gui.remove-title.name", "&c&lRemove Title");
    }

    public List<String> getTitlesRemoveLore() {
        List<String> lore = titlesConfig.getStringList("gui.remove-title.lore");
        if (lore.isEmpty()) {
            lore = Arrays.asList("&7Click to remove your current title", "&7and go back to no title.");
        }
        
        // Apply color codes
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) {
            coloredLore.add(ChatColor.translateAlternateColorCodes('&', line));
        }
        
        return coloredLore;
    }

    // New method for configurable locked lore
    public List<String> getTitlesLockedLore(String permission) {
        List<String> lore = titlesConfig.getStringList("gui.locked-lore");
        if (lore.isEmpty()) {
            lore = Arrays.asList(
                "&c&l✗ LOCKED",
                "",
                "&7You don't have permission",
                "&7to use this title!",
                "",
                "&7Required Permission:",
                "&f%permission%",
                "",
                "&7Contact an administrator",
                "&7to unlock this title."
            );
        }
        
        // Apply color codes and replace permission placeholder
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) {
            String processedLine = line.replace("%permission%", permission);
            coloredLore.add(ChatColor.translateAlternateColorCodes('&', processedLine));
        }
        
        return coloredLore;
    }

    // New methods for pagination slots
    public int getTitlesPreviousPageSlot() {
        return titlesConfig.getInt("gui.pagination.previous-page-slot", 45);
    }

    public int getTitlesNextPageSlot() {
        return titlesConfig.getInt("gui.pagination.next-page-slot", 53);
    }

    public int getTitlesPageInfoSlot() {
        return titlesConfig.getInt("gui.pagination.page-info-slot", 49);
    }

    public void saveTitlesConfig() {
        try {
            File titlesFile = new File(plugin.getDataFolder(), "titles.yml");
            titlesConfig.save(titlesFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save titles.yml: " + e.getMessage());
        }
    }

    // Inner class for title information
    public static class TitleInfo {
        private final String id;
        private final String display;
        private final String material;
        private final String name;
        private final List<String> lore;
        private final String permission;
        private final boolean enabled;
        private final int slot;

        public TitleInfo(String id, String display, String material, String name, List<String> lore, String permission, boolean enabled, int slot) {
            this.id = id;
            this.display = display;
            this.material = material;
            this.name = name;
            this.lore = lore != null ? lore : new ArrayList<>();
            this.permission = permission;
            this.enabled = enabled;
            this.slot = slot;
        }

        public String getId() { return id; }
        public String getDisplay() { return display; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public List<String> getLore() { return lore; }
        public String getPermission() { return permission; }
        public boolean isEnabled() { return enabled; }
        public int getSlot() { return slot; }
    }
}