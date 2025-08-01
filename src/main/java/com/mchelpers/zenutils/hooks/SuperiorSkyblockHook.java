package com.mchelpers.zenutils.hooks;

import com.mchelpers.zenutils.ZenUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Hook for SuperiorSkyblock2 plugin to detect island chat mode
 * This prevents ZenUtils from processing island chat messages in global chat
 */
public class SuperiorSkyblockHook {
    
    private final ZenUtils plugin;
    private final boolean superiorSkyblockEnabled;
    private Object superiorSkyblockPlugin;
    private Method getPlayersMethod;
    private Method getSuperiorPlayerMethod;
    private Method hasTeamChatEnabledMethod;
    
    public SuperiorSkyblockHook(ZenUtils plugin) {
        this.plugin = plugin;
        this.superiorSkyblockEnabled = Bukkit.getPluginManager().isPluginEnabled("SuperiorSkyblock2") && 
                                     plugin.getConfig().getBoolean("chat.superior-skyblock.enabled", true);
        
        if (superiorSkyblockEnabled) {
            initializeHook();
        }
        
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("SuperiorSkyblock Hook: " + (superiorSkyblockEnabled ? "Enabled" : "Disabled"));
        }
    }
    
    /**
     * Initialize the SuperiorSkyblock2 hook using reflection
     */
    private void initializeHook() {
        try {
            // Get the main plugin class
            Class<?> superiorSkyblockClass = Class.forName("com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin");
            
            // Get the plugin instance - SuperiorSkyblock2 has a static getPlugin() method
            superiorSkyblockPlugin = superiorSkyblockClass.getMethod("getPlugin").invoke(null);
            
            // Get the players manager
            getPlayersMethod = superiorSkyblockClass.getMethod("getPlayers");
            
            // Get the PlayersManager class
            Class<?> playersManagerClass = Class.forName("com.bgsoftware.superiorskyblock.player.PlayersManagerImpl");
            
            // Get method for getting SuperiorPlayer
            getSuperiorPlayerMethod = playersManagerClass.getMethod("getSuperiorPlayer", Player.class);
            
            // Get the SuperiorPlayer class to access hasTeamChatEnabled method
            Class<?> superiorPlayerClass = Class.forName("com.bgsoftware.superiorskyblock.player.SSuperiorPlayer");
            hasTeamChatEnabledMethod = superiorPlayerClass.getMethod("hasTeamChatEnabled");
            
            if (plugin.getConfig().getBoolean("chat.superior-skyblock.debug", false)) {
                plugin.getLogger().info("SuperiorSkyblock Hook: Successfully initialized");
            }
            
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to initialize SuperiorSkyblock hook: " + e.getMessage());
            if (plugin.getConfig().getBoolean("debug", false)) {
                e.printStackTrace();
            }
        }
    }
    
    /**
     * Check if a player is currently in island chat mode
     * @param player The player to check
     * @return true if the player is in island chat, false otherwise
     */
    public boolean isPlayerInIslandChat(Player player) {
        if (!superiorSkyblockEnabled || player == null) {
            return false;
        }
        
        try {
            // Get players manager
            Object playersManager = getPlayersMethod.invoke(superiorSkyblockPlugin);
            
            // Get SuperiorPlayer object for the player
            Object superiorPlayer = getSuperiorPlayerMethod.invoke(playersManager, player);
            
            // If player has no SuperiorPlayer object, they can't be in island chat
            if (superiorPlayer == null) {
                return false;
            }
            
            // Check if player has team chat enabled
            Boolean hasTeamChatEnabled = (Boolean) hasTeamChatEnabledMethod.invoke(superiorPlayer);
            
            if (plugin.getConfig().getBoolean("chat.superior-skyblock.debug", false) && hasTeamChatEnabled != null && hasTeamChatEnabled) {
                plugin.getLogger().info("SuperiorSkyblock Hook: Player " + player.getName() + " is in island chat mode");
            }
            
            return hasTeamChatEnabled != null && hasTeamChatEnabled;
            
        } catch (Exception e) {
            if (plugin.getConfig().getBoolean("chat.superior-skyblock.debug", false)) {
                plugin.getLogger().warning("Error checking island chat status for " + player.getName() + ": " + e.getMessage());
            }
            return false;
        }
    }
    
    /**
     * Check if SuperiorSkyblock2 plugin is available
     * @return true if SuperiorSkyblock2 is enabled and hooked
     */
    public boolean isSuperiorSkyblockEnabled() {
        return superiorSkyblockEnabled;
    }
    
    /**
     * Get debug information about the hook status
     * @return Debug information string
     */
    public String getDebugInfo() {
        return "SuperiorSkyblock Hook: " + (superiorSkyblockEnabled ? "Enabled" : "Disabled") +
               " | Plugin: " + (superiorSkyblockPlugin != null ? "Loaded" : "Not Loaded") +
               " | Methods: " + (getPlayersMethod != null && getSuperiorPlayerMethod != null && hasTeamChatEnabledMethod != null ? "Available" : "Missing");
    }
} 