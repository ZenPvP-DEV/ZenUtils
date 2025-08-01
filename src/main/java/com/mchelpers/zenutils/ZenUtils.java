package com.mchelpers.zenutils;

import com.mchelpers.zenutils.commands.ChatColorCommand;
import com.mchelpers.zenutils.commands.TagsCommand;
import com.mchelpers.zenutils.commands.TitlesCommand;
import com.mchelpers.zenutils.commands.ZenUtilsCommand;
import com.mchelpers.zenutils.hooks.MoltenGangsHook;
import com.mchelpers.zenutils.hooks.SuperiorSkyblockHook;
import com.mchelpers.zenutils.listeners.ChatListener;
import com.mchelpers.zenutils.listeners.GUIListener;
import com.mchelpers.zenutils.managers.*;
import com.mchelpers.zenutils.placeholders.ZenUtilsExpansion;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ZenUtils extends JavaPlugin {

    private static ZenUtils instance;
    private ConfigManager configManager;
    private ModuleManager moduleManager;
    private ChatColorManager chatColorManager;
    private AnnouncementManager announcementManager;
    private TagManager tagManager;
    private TitlesManager titlesManager;
    private GUIManager guiManager;
    private ChatListener chatListener;
    private ZenUtilsExpansion placeholderExpansion;
    private MoltenGangsHook moltenGangsHook;
    private SuperiorSkyblockHook superiorSkyblockHook;

    @Override
    public void onEnable() {
        instance = this;
        
        // Initialize and load configuration first
        this.configManager = new ConfigManager(this);
        configManager.loadConfig();
        
        // Initialize other managers after configuration is loaded
        this.moduleManager = new ModuleManager(this);
        this.chatColorManager = new ChatColorManager(this);
        this.announcementManager = new AnnouncementManager(this);
        this.tagManager = new TagManager(this);
        this.titlesManager = new TitlesManager(this);
        
        // Initialize GUI manager last since it depends on other managers
        this.guiManager = new GUIManager(this);
        
        // Initialize hooks
        this.moltenGangsHook = new MoltenGangsHook(this);
        this.superiorSkyblockHook = new SuperiorSkyblockHook(this);
        
        // Register listeners
        registerListeners();
        
        // Register commands
        registerCommands();
        
        // Register PlaceholderAPI expansion if available
        registerPlaceholderExpansion();
        
        // Initialize modules
        moduleManager.initializeModules();
        
        getLogger().info("ZenUtils has been enabled successfully!");
    }

    @Override
    public void onDisable() {
        // Stop announcement manager
        if (announcementManager != null) {
            announcementManager.stop();
        }
        
        // Unregister PlaceholderAPI expansion
        if (placeholderExpansion != null) {
            placeholderExpansion.unregister();
        }
        
        // Clean up MiniMessage handler
        if (chatColorManager != null) {
            chatColorManager.getMiniMessageHandler().close();
        }
        
        getLogger().info("ZenUtils has been disabled!");
    }

    private void registerListeners() {
        this.chatListener = new ChatListener(this);
        getServer().getPluginManager().registerEvents(chatListener, this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
    }

    private void registerCommands() {
        getCommand("zenutils").setExecutor(new ZenUtilsCommand(this));
        getCommand("chatcolor").setExecutor(new ChatColorCommand(this));
        getCommand("tags").setExecutor(new TagsCommand(this));
        getCommand("titles").setExecutor(new TitlesCommand(this));
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.placeholderExpansion = new ZenUtilsExpansion(this);
            placeholderExpansion.register();
            getLogger().info("PlaceholderAPI expansion registered successfully!");
        }
    }

    public void reloadPlugin() {
        // Close all open GUIs to prevent issues
        closeAllGUIs();
        
        // Reload configurations
        configManager.reloadConfig();
        
        // Reload chat color manager to refresh colors
        if (chatColorManager != null) {
            chatColorManager.reloadColors();
        }
        
        // Reload tag manager to refresh tags
        if (tagManager != null) {
            tagManager.reloadTags();
        }
        
        // Reload titles manager to refresh titles
        if (titlesManager != null) {
            titlesManager.reloadTitles();
        }
        
        // Restart announcement manager if enabled
        if (moduleManager != null && moduleManager.isModuleEnabled("auto-announcements") && announcementManager != null) {
            announcementManager.stop();
            announcementManager.start();
        }
        
        // Reinitialize modules
        if (moduleManager != null) {
            moduleManager.initializeModules();
        }
        
        getLogger().info("ZenUtils has been reloaded successfully!");
    }

    private void closeAllGUIs() {
        // Close all GUIs that players might have open to prevent issues after reload
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory() != null) {
                String title = player.getOpenInventory().getTitle();
                // Check if it's one of our GUIs
                if (title.contains("Chat Colors") || title.contains("Player Tags") || title.contains("Player Titles")) {
                    player.closeInventory();
                    if (guiManager != null) {
                        guiManager.clearPlayerData(player);
                    }
                }
            }
        }
    }

    public static ZenUtils getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ChatColorManager getChatColorManager() {
        return chatColorManager;
    }

    public AnnouncementManager getAnnouncementManager() {
        return announcementManager;
    }

    public GUIManager getGUIManager() {
        return guiManager;
    }

    public TagManager getTagManager() {
        return tagManager;
    }

    public TitlesManager getTitlesManager() {
        return titlesManager;
    }

    public ChatListener getChatListener() {
        return chatListener;
    }
    
    public MoltenGangsHook getMoltenGangsHook() {
        return moltenGangsHook;
    }
    
    public SuperiorSkyblockHook getSuperiorSkyblockHook() {
        return superiorSkyblockHook;
    }
}