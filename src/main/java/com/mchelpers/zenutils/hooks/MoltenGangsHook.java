package com.mchelpers.zenutils.hooks;

import com.mchelpers.zenutils.ZenUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Hook for MoltenGangs plugin to detect gang chat mode
 * This prevents ZenUtils from processing gang chat messages in global chat
 */
public class MoltenGangsHook {
    
    private final ZenUtils plugin;
    private final boolean moltenGangsEnabled;
    private Object moltenGangsPlugin;
    private Method getGangStorageMethod;
    private Method getGangByPlayerMethod;
    private Method inGangChatMethod;
    
    public MoltenGangsHook(ZenUtils plugin) {
        this.plugin = plugin;
        this.moltenGangsEnabled = Bukkit.getPluginManager().isPluginEnabled("MoltenGangs") && 
                                 plugin.getConfig().getBoolean("chat.molten-gangs.enabled", true);
        
        if (moltenGangsEnabled) {
            initializeHook();
        }
        
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("MoltenGangs Hook: " + (moltenGangsEnabled ? "Enabled" : "Disabled"));
        }
    }
    
    /**
     * Initialize the MoltenGangs hook using reflection
     */
    private void initializeHook() {
        try {
            // Get the main plugin class - MoltenGangs uses me.lavaturtle.moltengangs package
            Class<?> moltenGangsClass = Class.forName("me.lavaturtle.moltengangs.MoltenGangs");
            
            // Get the plugin instance - MoltenGangs extends JavaPlugin, so we get it from Bukkit
            moltenGangsPlugin = Bukkit.getPluginManager().getPlugin("MoltenGangs");
            
            // Get the gang storage method
            getGangStorageMethod = moltenGangsClass.getMethod("getGangStorage");
            
            // Get the gang storage class - MoltenGangs uses me.lavaturtle.moltengangs.object package
            Class<?> gangStorageClass = Class.forName("me.lavaturtle.moltengangs.object.GangStorage");
            
            // Get method for getting gang by player
            getGangByPlayerMethod = gangStorageClass.getMethod("getGang", UUID.class);
            
            // Get the Gang class to access inGangChat method
            Class<?> gangClass = Class.forName("me.lavaturtle.moltengangs.object.Gang");
            inGangChatMethod = gangClass.getMethod("inGangChat", UUID.class);
            
            if (plugin.getConfig().getBoolean("chat.molten-gangs.debug", false)) {
                plugin.getLogger().info("MoltenGangs Hook: Successfully initialized");
                plugin.getLogger().info("MoltenGangs Hook: Main class: " + moltenGangsClass.getName());
                plugin.getLogger().info("MoltenGangs Hook: Storage class: " + gangStorageClass.getName());
            }
            
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to initialize MoltenGangs hook: " + e.getMessage());
            if (plugin.getConfig().getBoolean("debug", false)) {
                e.printStackTrace();
            }
        }
    }
    
    /**
     * Check if a player is currently in gang chat mode
     * @param player The player to check
     * @return true if the player is in gang chat, false otherwise
     */
    public boolean isPlayerInGangChat(Player player) {
        if (!moltenGangsEnabled || player == null) {
            return false;
        }
        
        try {
            // Get gang storage
            Object gangStorage = getGangStorageMethod.invoke(moltenGangsPlugin);
            
            // Get gang object for the player
            Object gang = getGangByPlayerMethod.invoke(gangStorage, player.getUniqueId());
            
            // If player has no gang, they can't be in gang chat
            if (gang == null) {
                return false;
            }
            
            // Check if player is in gang chat using the inGangChat method
            Boolean inGangChat = (Boolean) inGangChatMethod.invoke(gang, player.getUniqueId());
            
            if (plugin.getConfig().getBoolean("chat.molten-gangs.debug", false) && inGangChat != null && inGangChat) {
                plugin.getLogger().info("MoltenGangs Hook: Player " + player.getName() + " is in gang chat mode");
            }
            
            return inGangChat != null && inGangChat;
            
        } catch (Exception e) {
            if (plugin.getConfig().getBoolean("chat.molten-gangs.debug", false)) {
                plugin.getLogger().warning("Error checking gang chat status for " + player.getName() + ": " + e.getMessage());
            }
            return false;
        }
    }
    
    /**
     * Check if MoltenGangs plugin is available
     * @return true if MoltenGangs is enabled and hooked
     */
    public boolean isMoltenGangsEnabled() {
        return moltenGangsEnabled;
    }
    
    /**
     * Get debug information about the hook status
     * @return Debug information string
     */
    public String getDebugInfo() {
        return "MoltenGangs Hook: " + (moltenGangsEnabled ? "Enabled" : "Disabled") +
               " | Plugin: " + (moltenGangsPlugin != null ? "Loaded" : "Not Loaded") +
               " | Methods: " + (getGangStorageMethod != null && getGangByPlayerMethod != null && inGangChatMethod != null ? "Available" : "Missing");
    }
    

} 