package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

public class ConfigManager {

    private final ZenUtils plugin;
    private FileConfiguration config;
    private FileConfiguration chatColorConfig;
    private FileConfiguration announcementConfig;
    private FileConfiguration messagesConfig;

    public ConfigManager(ZenUtils plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        
        // Load module-specific configs
        loadChatColorConfig();
        loadAnnouncementConfig();
        loadMessagesConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        
        // Reload module-specific configs
        loadChatColorConfig();
        loadAnnouncementConfig();
        loadMessagesConfig();
        
        // Call individual manager reload methods to properly handle configuration changes
        if (plugin.getChatColorManager() != null) {
            plugin.getChatColorManager().reloadColors();
        }
        
        if (plugin.getTagManager() != null) {
            plugin.getTagManager().reloadTags();
        }
        
        if (plugin.getTitlesManager() != null) {
            plugin.getTitlesManager().reloadTitles();
        }
    }

    private void loadChatColorConfig() {
        File chatColorFile = new File(plugin.getDataFolder(), "chatcolor.yml");
        
        if (!chatColorFile.exists()) {
            plugin.saveResource("chatcolor.yml", false);
        }
        
        this.chatColorConfig = YamlConfiguration.loadConfiguration(chatColorFile);
        
        // Load defaults
        InputStream defaultStream = plugin.getResource("chatcolor.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            chatColorConfig.setDefaults(defaultConfig);
        }
    }

    private void loadAnnouncementConfig() {
        File announcementFile = new File(plugin.getDataFolder(), "autoannouncements.yml");
        
        if (!announcementFile.exists()) {
            plugin.saveResource("autoannouncements.yml", false);
        }
        
        this.announcementConfig = YamlConfiguration.loadConfiguration(announcementFile);
        
        // Load defaults
        InputStream defaultStream = plugin.getResource("autoannouncements.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            announcementConfig.setDefaults(defaultConfig);
        }
    }

    private void loadMessagesConfig() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        
        this.messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        
        // Load defaults
        InputStream defaultStream = plugin.getResource("messages.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultStream));
            messagesConfig.setDefaults(defaultConfig);
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public FileConfiguration getChatColorConfig() {
        return chatColorConfig;
    }

    public FileConfiguration getAnnouncementConfig() {
        return announcementConfig;
    }

    public FileConfiguration getAnnouncementsConfig() {
        return announcementConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public boolean isModuleEnabled(String module) {
        return config.getBoolean("modules." + module, false);
    }

    public String getMessage(String key) {
        // First try to get from messages.yml, fallback to config.yml for backward compatibility
        String message = messagesConfig.getString(key);
        if (message == null) {
            message = config.getString("messages." + key, "Message not found: " + key);
        }
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public List<String> getMessageList(String key) {
        // Get list of messages from messages.yml
        List<String> messages = messagesConfig.getStringList(key);
        if (messages.isEmpty()) {
            messages = config.getStringList("messages." + key);
        }
        
        // Apply color codes to each message
        for (int i = 0; i < messages.size(); i++) {
            messages.set(i, ChatColor.translateAlternateColorCodes('&', messages.get(i)));
        }
        
        return messages;
    }

    public String getPrefix() {
        return getMessage("prefix");
    }

    public String getChatFormat() {
        return config.getString("chat.format", "%luckperms_prefix%%player_name%%luckperms_suffix%&7: %message%");
    }

    // New chat hover information methods
    public boolean isHoverInfoEnabled() {
        return config.getBoolean("chat.hover-info-enabled", true);
    }

    public boolean isClickToMessageEnabled() {
        return config.getBoolean("chat.click-to-message-enabled", true);
    }

    // Announcement methods now use the separate config
    public List<String> getAnnouncements() {
        return announcementConfig.getStringList("messages");
    }

    public int getAnnouncementInterval() {
        return announcementConfig.getInt("interval", 300);
    }

    public boolean isAnnouncementRandom() {
        return announcementConfig.getBoolean("random", true);
    }

    // Chat item methods
    public int getChatItemCooldown() {
        return config.getInt("chat-item.cooldown", 5);
    }

    public String getItemKeyword() {
        return config.getString("chat-item.keywords.item", "[item]");
    }

    public String getInventoryKeyword() {
        return config.getString("chat-item.keywords.inventory", "[inv]");
    }

    public String getEnderChestKeyword() {
        return config.getString("chat-item.keywords.enderchest", "[ender]");
    }

    public String getItemFormat() {
        return config.getString("chat-item.item-format", "&7[&6%item_name%&7] &8(x%amount%)");
    }

    public String getInventoryFormat() {
        return config.getString("chat-item.inventory-format", "&7[&bInventory&7]");
    }

    public String getEnderChestFormat() {
        return config.getString("chat-item.enderchest-format", "&7[&5Ender Chest&7]");
    }

    // Chat color methods now use the separate config
    public boolean isChatColorEnabled() {
        return chatColorConfig.getBoolean("enabled", true);
    }

    public String getChatColorGUITitle() {
        return chatColorConfig.getString("gui.title", "&6&lChat Colors");
    }

    public int getChatColorGUISize() {
        return chatColorConfig.getInt("gui.size", 54);
    }

    public ConfigurationSection getChatColorSection() {
        return chatColorConfig.getConfigurationSection("colors");
    }

    public ConfigurationSection getChatGradientSection() {
        return chatColorConfig.getConfigurationSection("gradients");
    }

    public ConfigurationSection getChatColorGUISection() {
        return chatColorConfig.getConfigurationSection("gui");
    }

    // Pagination methods for chat colors
    public boolean isChatColorPaginationEnabled() {
        return chatColorConfig.getBoolean("gui.pagination.enabled", true);
    }

    // New method to get separator slots
    public List<Integer> getChatColorSeparatorSlots() {
        return chatColorConfig.getIntegerList("gui.separator.slots");
    }

    // New method to get separator material
    public String getChatColorSeparatorMaterial() {
        return chatColorConfig.getString("gui.separator.material", "GRAY_STAINED_GLASS_PANE");
    }

    // New method to get separator name
    public String getChatColorSeparatorName() {
        return chatColorConfig.getString("gui.separator.name", " ");
    }

    // New methods for reset and hex item slots
    public int getChatColorResetSlot() {
        return chatColorConfig.getInt("gui.reset-item.slot", 0);
    }

    public int getChatColorHexSlot() {
        return chatColorConfig.getInt("gui.hex-item.slot", 1);
    }

    // New methods for reset item configuration
    public String getChatColorResetMaterial() {
        return chatColorConfig.getString("gui.reset-item.material", "BARRIER");
    }

    public String getChatColorResetName() {
        return chatColorConfig.getString("gui.reset-item.name", "&c&lReset Color");
    }

    public List<String> getChatColorResetLore() {
        return chatColorConfig.getStringList("gui.reset-item.lore");
    }

    // New methods for hex item configuration
    public String getChatColorHexMaterial() {
        return chatColorConfig.getString("gui.hex-item.material", "NAME_TAG");
    }

    public String getChatColorHexName() {
        return chatColorConfig.getString("gui.hex-item.name", "&d&lHEX Color");
    }

    public List<String> getChatColorHexLore() {
        return chatColorConfig.getStringList("gui.hex-item.lore");
    }

    // New methods for pagination slots
    public int getChatColorPreviousPageSlot() {
        return chatColorConfig.getInt("gui.pagination.previous-page-slot", 45);
    }

    public int getChatColorNextPageSlot() {
        return chatColorConfig.getInt("gui.pagination.next-page-slot", 53);
    }

    public int getChatColorPageInfoSlot() {
        return chatColorConfig.getInt("gui.pagination.page-info-slot", 49);
    }

    public void saveChatColorConfig() {
        try {
            File chatColorFile = new File(plugin.getDataFolder(), "chatcolor.yml");
            chatColorConfig.save(chatColorFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save chatcolor.yml: " + e.getMessage());
        }
    }

    public void saveAnnouncementConfig() {
        try {
            File announcementFile = new File(plugin.getDataFolder(), "autoannouncements.yml");
            announcementConfig.save(announcementFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save autoannouncements.yml: " + e.getMessage());
        }
    }

    public void saveMessagesConfig() {
        try {
            File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
            messagesConfig.save(messagesFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save messages.yml: " + e.getMessage());
        }
    }

    // Chat exclusion methods
    public List<String> getIgnoredChatPrefixes() {
        return config.getStringList("chat.ignored-chat-prefixes");
    }

    public boolean isGlobalChatOnly() {
        return config.getBoolean("chat.global-chat-only", true);
    }

    public boolean isLPCCompatibilityEnabled() {
        return config.getBoolean("chat.lpc-compatibility", true);
    }
}