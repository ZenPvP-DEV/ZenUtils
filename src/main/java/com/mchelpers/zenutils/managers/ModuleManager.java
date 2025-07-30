package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;

public class ModuleManager {

    private final ZenUtils plugin;
    private final ConfigManager configManager;

    public ModuleManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public void initializeModules() {
        if (isModuleEnabled("auto-announcements")) {
            plugin.getAnnouncementManager().start();
        }
    }

    public boolean isModuleEnabled(String module) {
        return configManager.isModuleEnabled(module);
    }

    public void reloadModules() {
        // Stop announcement manager if running
        plugin.getAnnouncementManager().stop();
        
        // Restart if enabled
        if (isModuleEnabled("auto-announcements")) {
            plugin.getAnnouncementManager().start();
        }
    }
}