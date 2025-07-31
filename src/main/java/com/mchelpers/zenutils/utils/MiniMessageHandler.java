package com.mchelpers.zenutils.utils;

import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * MiniMessage handler for advanced text formatting with gradients and modern color support
 */
public class MiniMessageHandler {
    
    private final MiniMessage miniMessage;
    private final BukkitAudiences audiences;
    private final LegacyComponentSerializer legacySerializer;
    
    public MiniMessageHandler(Plugin plugin) {
        this.miniMessage = MiniMessage.miniMessage();
        this.audiences = BukkitAudiences.create(plugin);
        this.legacySerializer = LegacyComponentSerializer.legacySection();
    }
    
    /**
     * Parse MiniMessage format and return as legacy string for compatibility
     * 
     * @param input MiniMessage formatted string (e.g., "<gradient:red:blue>Hello World!</gradient>")
     * @return Legacy formatted string compatible with Bukkit ChatColor
     */
    public String parseMiniMessage(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        
        try {
            // Parse the MiniMessage input
            Component component = miniMessage.deserialize(input);
            // Convert back to legacy format for compatibility
            return legacySerializer.serialize(component);
        } catch (Exception e) {
            // If parsing fails, return the original input
            return input;
        }
    }
    
    /**
     * Apply gradient to text using MiniMessage syntax
     * 
     * @param text The text to apply gradient to
     * @param startColor Starting color (hex format like #FF0000)
     * @param endColor Ending color (hex format like #00FF00)
     * @return Legacy formatted string with gradient applied
     */
    public String applyGradient(String text, String startColor, String endColor) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        // Create MiniMessage gradient syntax
        String gradientText = String.format("<gradient:%s:%s>%s</gradient>", startColor, endColor, text);
        return parseMiniMessage(gradientText);
    }
    
    /**
     * Apply multi-color gradient using MiniMessage syntax
     * 
     * @param text The text to apply gradient to
     * @param colors Array of colors in hex format
     * @return Legacy formatted string with gradient applied
     */
    public String applyMultiGradient(String text, String... colors) {
        if (text == null || text.isEmpty() || colors.length < 2) {
            return text;
        }
        
        // Create MiniMessage gradient syntax with multiple colors
        String colorString = String.join(":", colors);
        String gradientText = String.format("<gradient:%s>%s</gradient>", colorString, text);
        return parseMiniMessage(gradientText);
    }
    
    /**
     * Apply rainbow gradient using MiniMessage
     * 
     * @param text The text to apply rainbow to
     * @return Legacy formatted string with rainbow applied
     */
    public String applyRainbow(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        String rainbowText = String.format("<rainbow>%s</rainbow>", text);
        return parseMiniMessage(rainbowText);
    }
    
    /**
     * Send MiniMessage directly to player (bypasses legacy conversion)
     * 
     * @param player Target player
     * @param miniMessageText MiniMessage formatted text
     */
    public void sendMiniMessage(Player player, String miniMessageText) {
        try {
            Component component = miniMessage.deserialize(miniMessageText);
            audiences.player(player).sendMessage(component);
        } catch (Exception e) {
            // Fallback to regular message
            player.sendMessage(miniMessageText);
        }
    }
    
    /**
     * Check if string contains MiniMessage syntax
     * 
     * @param text Text to check
     * @return true if contains MiniMessage syntax
     */
    public boolean isMiniMessageFormat(String text) {
        if (text == null) return false;
        
        return text.contains("<gradient:") || 
               text.contains("<rainbow>") || 
               text.contains("<color:") ||
               text.contains("<#") ||
               text.contains("<bold>") ||
               text.contains("<italic>") ||
               text.contains("<underlined>") ||
               text.contains("<strikethrough>") ||
               text.contains("<obfuscated>");
    }
    
    /**
     * Process text that may contain both legacy and MiniMessage formats
     * Priority: MiniMessage > Legacy
     * 
     * @param text Input text
     * @return Processed text in legacy format
     */
    public String processText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        // If it's MiniMessage format, parse it
        if (isMiniMessageFormat(text)) {
            return parseMiniMessage(text);
        }
        
        // Otherwise, return as-is (will be processed by legacy color system)
        return text;
    }
    
    /**
     * Cleanup resources
     */
    public void close() {
        if (audiences != null) {
            audiences.close();
        }
    }
    
    /**
     * Get examples of MiniMessage gradient syntax
     * 
     * @return Array of example strings
     */
    public static String[] getGradientExamples() {
        return new String[]{
            "<gradient:red:blue>Simple Red to Blue Gradient</gradient>",
            "<gradient:#ff0000:#00ff00:#0000ff>RGB Rainbow Gradient</gradient>",
            "<gradient:gold:yellow:orange>Fire Gradient</gradient>",
            "<gradient:#00ff00:#90EE90>Green Forest Gradient</gradient>",
            "<gradient:#000080:#0066CC:#00CCFF>Ocean Gradient</gradient>",
            "<gradient:#800080:#FF00FF:#FF6600>Sunset Gradient</gradient>",
            "<rainbow>Rainbow Text!</rainbow>",
            "<gradient:red:yellow><bold>Bold Gradient Text</bold></gradient>",
            "<gradient:blue:cyan><italic>Italic Ocean Wave</italic></gradient>"
        };
    }
    
    /**
     * Convert legacy gradient configuration to MiniMessage format
     * 
     * @param colors List of hex colors
     * @param text Text to apply gradient to
     * @return MiniMessage gradient syntax
     */
    public static String createGradientSyntax(java.util.List<String> colors, String text) {
        if (colors == null || colors.isEmpty() || text == null) {
            return text;
        }
        
        if (colors.size() == 1) {
            return String.format("<color:%s>%s</color>", colors.get(0), text);
        }
        
        String colorString = String.join(":", colors);
        return String.format("<gradient:%s>%s</gradient>", colorString, text);
    }
} 