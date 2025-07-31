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

public class TagManager {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private FileConfiguration tagsConfig;
    private FileConfiguration dataConfig;
    private File dataFile;
    private final Map<UUID, String> playerTags;
    private final Map<String, TagInfo> availableTags;

    public TagManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.playerTags = new HashMap<>();
        this.availableTags = new HashMap<>();
        loadTagsConfig();
        loadTags();
        loadDataConfig();
        loadPlayerData();
    }

    private void loadTagsConfig() {
        File tagsFile = new File(plugin.getDataFolder(), "tags.yml");
        
        if (!tagsFile.exists()) {
            plugin.saveResource("tags.yml", false);
        }
        
        this.tagsConfig = YamlConfiguration.loadConfiguration(tagsFile);
        
        // Load defaults
        InputStream defaultStream = plugin.getResource("tags.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            tagsConfig.setDefaults(defaultConfig);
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
                    String tagId = dataConfig.getString("players." + uuidString + ".tag");
                    
                    if (tagId != null && availableTags.containsKey(tagId)) {
                        playerTags.put(playerUUID, tagId);
                    }
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in data.yml: " + uuidString);
                }
            }
        }
        
        plugin.getLogger().info("Loaded tag data for " + playerTags.size() + " players");
    }

    private void savePlayerData() {
        try {
            // Update metadata
            dataConfig.set("metadata.last-save", System.currentTimeMillis());
            
            // We need to preserve existing title data, so we only update tag data
            for (Map.Entry<UUID, String> entry : playerTags.entrySet()) {
                String uuidString = entry.getKey().toString();
                dataConfig.set("players." + uuidString + ".tag", entry.getValue());
                dataConfig.set("players." + uuidString + ".last-updated", System.currentTimeMillis());
            }
            
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save player data: " + e.getMessage());
        }
    }

    public void reloadTags() {
        // Save current data before reloading
        savePlayerData();
        
        // Clear existing data
        availableTags.clear();
        playerTags.clear();
        
        // Reload configuration files
        loadTagsConfig();
        loadTags();
        loadDataConfig();
        loadPlayerData();
        
        // Remove invalid player tags (tags that no longer exist or are disabled)
        Set<UUID> playersToRemove = new HashSet<>();
        for (Map.Entry<UUID, String> entry : playerTags.entrySet()) {
            String tagId = entry.getValue();
            if (!availableTags.containsKey(tagId)) {
                playersToRemove.add(entry.getKey());
            }
        }
        
        // Remove invalid player tag assignments
        for (UUID playerId : playersToRemove) {
            playerTags.remove(playerId);
        }
        
        // Save cleaned data
        if (!playersToRemove.isEmpty()) {
            savePlayerData();
            plugin.getLogger().info("Removed " + playersToRemove.size() + " invalid tag assignments");
        }
    }

    private void loadTags() {
        ConfigurationSection tagsSection = tagsConfig.getConfigurationSection("tags");
        if (tagsSection != null) {
            for (String key : tagsSection.getKeys(false)) {
                ConfigurationSection tagSection = tagsSection.getConfigurationSection(key);
                if (tagSection != null) {
                    // Only load tags that are explicitly enabled
                    boolean enabled = tagSection.getBoolean("enabled", true);
                    if (enabled) {
                        TagInfo tagInfo = new TagInfo(
                            key,
                            tagSection.getString("display", key),
                            tagSection.getString("material", "NAME_TAG"),
                            tagSection.getString("name", "&f" + key),
                            tagSection.getStringList("lore"),
                            tagSection.getString("permission", "zenutils.tags." + key),
                            enabled,
                            tagSection.getInt("slot", -1) // Get specific slot for this tag
                        );
                        availableTags.put(key, tagInfo);
                    }
                }
            }
        }
    }

    public void setPlayerTag(Player player, String tagId) {
        if (availableTags.containsKey(tagId)) {
            playerTags.put(player.getUniqueId(), tagId);
            savePlayerData();
        }
    }

    public void removePlayerTag(Player player) {
        playerTags.remove(player.getUniqueId());
        savePlayerData();
    }

    public String getPlayerTag(Player player) {
        if (player == null) return null;
        String tagId = playerTags.get(player.getUniqueId());
        // Validate that the tag still exists and is enabled
        if (tagId != null && !availableTags.containsKey(tagId)) {
            playerTags.remove(player.getUniqueId());
            return null;
        }
        return tagId;
    }

    public String getPlayerTagDisplay(Player player) {
        String tagId = getPlayerTag(player);
        if (tagId != null && availableTags.containsKey(tagId)) {
            return availableTags.get(tagId).getDisplay();
        }
        return "";
    }

    public boolean hasPlayerTag(Player player) {
        if (player == null) return false;
        return getPlayerTag(player) != null;
    }

    public boolean hasTagPermission(Player player, String tagId) {
        if (player == null) return false;
        TagInfo tagInfo = availableTags.get(tagId);
        if (tagInfo == null) return false;
        return player.hasPermission(tagInfo.getPermission());
    }

    public Map<String, TagInfo> getAvailableTags() {
        return new HashMap<>(availableTags);
    }

    public List<String> getUnlockedTags(Player player) {
        List<String> unlockedTags = new ArrayList<>();
        for (Map.Entry<String, TagInfo> entry : availableTags.entrySet()) {
            if (hasTagPermission(player, entry.getKey())) {
                unlockedTags.add(entry.getKey());
            }
        }
        return unlockedTags;
    }

    public boolean isValidTag(String tagId) {
        return availableTags.containsKey(tagId);
    }

    public void saveData() {
        savePlayerData();
    }

    public String getTagsGUITitle() {
        return tagsConfig.getString("gui.title", "&6&lPlayer Tags");
    }

    public int getTagsGUISize() {
        return tagsConfig.getInt("gui.size", 54);
    }

    public boolean isTagsPaginationEnabled() {
        return tagsConfig.getBoolean("gui.pagination.enabled", true);
    }

    public List<Integer> getTagsSeparatorSlots() {
        return tagsConfig.getIntegerList("gui.separator.slots");
    }

    public String getTagsSeparatorMaterial() {
        return tagsConfig.getString("gui.separator.material", "GRAY_STAINED_GLASS_PANE");
    }

    public String getTagsSeparatorName() {
        return tagsConfig.getString("gui.separator.name", " ");
    }

    // New methods for remove tag button
    public int getTagsRemoveSlot() {
        return tagsConfig.getInt("gui.remove-tag.slot", 0);
    }

    public String getTagsRemoveMaterial() {
        return tagsConfig.getString("gui.remove-tag.material", "BARRIER");
    }

    public String getTagsRemoveName() {
        return tagsConfig.getString("gui.remove-tag.name", "&c&lRemove Tag");
    }

    public List<String> getTagsRemoveLore() {
        List<String> lore = tagsConfig.getStringList("gui.remove-tag.lore");
        if (lore.isEmpty()) {
            lore = Arrays.asList("&7Click to remove your current tag", "&7and go back to no tag.");
        }
        
        // Apply color codes
        List<String> coloredLore = new ArrayList<>();
        for (String line : lore) {
            coloredLore.add(ChatColor.translateAlternateColorCodes('&', line));
        }
        
        return coloredLore;
    }

    // New method for configurable locked lore
    public List<String> getTagsLockedLore(String permission) {
        List<String> lore = tagsConfig.getStringList("gui.locked-lore");
        if (lore.isEmpty()) {
            lore = Arrays.asList(
                "&c&l✗ LOCKED",
                "",
                "&7You don't have permission",
                "&7to use this tag!",
                "",
                "&7Required Permission:",
                "&f%permission%",
                "",
                "&7Contact an administrator",
                "&7to unlock this tag."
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
    public int getTagsPreviousPageSlot() {
        return tagsConfig.getInt("gui.pagination.previous-page-slot", 45);
    }

    public int getTagsNextPageSlot() {
        return tagsConfig.getInt("gui.pagination.next-page-slot", 53);
    }

    public int getTagsPageInfoSlot() {
        return tagsConfig.getInt("gui.pagination.page-info-slot", 49);
    }

    public void saveTagsConfig() {
        try {
            File tagsFile = new File(plugin.getDataFolder(), "tags.yml");
            tagsConfig.save(tagsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save tags.yml: " + e.getMessage());
        }
    }

    // Inner class for tag information
    public static class TagInfo {
        private final String id;
        private final String display;
        private final String material;
        private final String name;
        private final List<String> lore;
        private final String permission;
        private final boolean enabled;
        private final int slot;

        public TagInfo(String id, String display, String material, String name, List<String> lore, String permission, boolean enabled, int slot) {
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