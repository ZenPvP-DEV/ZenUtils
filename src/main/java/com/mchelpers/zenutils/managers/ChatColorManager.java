package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.utils.MiniMessageHandler;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatColorManager {

    private final ZenUtils plugin;
    private final Map<UUID, String> playerColors;
    private final Map<UUID, String> playerHexColors;
    private final Map<String, ColorInfo> availableColors;
    private final Map<String, GradientInfo> availableGradients;
    private final Pattern hexPattern = Pattern.compile("#[0-9A-Fa-f]{6}");
    private final Pattern hexPatternInText = Pattern.compile("&#[0-9A-Fa-f]{6}");
    private final MiniMessageHandler miniMessageHandler;

    public ChatColorManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.playerColors = new HashMap<>();
        this.playerHexColors = new HashMap<>();
        this.availableColors = new HashMap<>();
        this.availableGradients = new HashMap<>();
        this.miniMessageHandler = new MiniMessageHandler(plugin);
        loadColors();
    }

    public void reloadColors() {
        // Clear existing data
        availableColors.clear();
        availableGradients.clear();
        
        // Remove invalid player colors (colors that no longer exist)
        Set<UUID> playersToRemove = new HashSet<>();
        for (Map.Entry<UUID, String> entry : playerColors.entrySet()) {
            String colorName = entry.getValue();
            // Check if this color still exists in config after reload
            loadColors(); // Load new colors first
            if (!availableColors.containsKey(colorName) && !availableGradients.containsKey(colorName)) {
                playersToRemove.add(entry.getKey());
            }
        }
        
        // Remove invalid player color assignments
        for (UUID playerId : playersToRemove) {
            playerColors.remove(playerId);
        }
        
        // Reload colors again to ensure clean state
        availableColors.clear();
        availableGradients.clear();
        loadColors();
    }

    private void loadColors() {
        ConfigurationSection colorsSection = plugin.getConfigManager().getChatColorSection();
        if (colorsSection != null) {
            for (String key : colorsSection.getKeys(false)) {
                ConfigurationSection colorSection = colorsSection.getConfigurationSection(key);
                if (colorSection != null) {
                    ColorInfo colorInfo = new ColorInfo(
                        colorSection.getString("code", "&f"),
                        colorSection.getString("material", "WHITE_WOOL"),
                        colorSection.getString("name", key.toUpperCase()),
                        colorSection.getStringList("lore"),
                        colorSection.getString("permission", "zenutils.chatcolor." + key),
                        colorSection.getInt("slot", -1) // Get specific slot for this color
                    );
                    availableColors.put(key, colorInfo);
                }
            }
        }

        ConfigurationSection gradientsSection = plugin.getConfigManager().getChatGradientSection();
        if (gradientsSection != null) {
            for (String key : gradientsSection.getKeys(false)) {
                ConfigurationSection gradientSection = gradientsSection.getConfigurationSection(key);
                if (gradientSection != null) {
                    // Check for MiniMessage syntax
                    String miniMessageSyntax = gradientSection.getString("minimessage");
                    
                    GradientInfo gradientInfo = new GradientInfo(
                        gradientSection.getStringList("colors"),
                        gradientSection.getString("material", "PRISMARINE_CRYSTALS"),
                        gradientSection.getString("name", key.toUpperCase()),
                        gradientSection.getStringList("lore"),
                        gradientSection.getString("permission", "zenutils.chatcolor.gradient"),
                        gradientSection.getInt("slot", -1), // Get specific slot for this gradient
                        miniMessageSyntax // Include MiniMessage syntax
                    );
                    availableGradients.put(key, gradientInfo);
                }
            }
        }
    }

    public void setPlayerColor(Player player, String color) {
        if (availableColors.containsKey(color) || availableGradients.containsKey(color)) {
            playerColors.put(player.getUniqueId(), color);
            playerHexColors.remove(player.getUniqueId()); // Remove hex color if set
        }
    }

    public void setPlayerHexColor(Player player, String hexColor) {
        if (hexPattern.matcher(hexColor).matches()) {
            playerHexColors.put(player.getUniqueId(), hexColor);
            playerColors.remove(player.getUniqueId()); // Remove regular color if set
        }
    }

    public void resetPlayerColor(Player player) {
        playerColors.remove(player.getUniqueId());
        playerHexColors.remove(player.getUniqueId());
    }

    public String getPlayerColor(Player player) {
        if (player == null) return null;
        String color = playerColors.get(player.getUniqueId());
        // Validate that the color still exists
        if (color != null && !availableColors.containsKey(color) && !availableGradients.containsKey(color)) {
            playerColors.remove(player.getUniqueId());
            return null;
        }
        return color;
    }

    public String getPlayerHexColor(Player player) {
        if (player == null) return null;
        return playerHexColors.get(player.getUniqueId());
    }

    public boolean hasPlayerColor(Player player) {
        if (player == null) return false;
        return (playerColors.containsKey(player.getUniqueId()) && getPlayerColor(player) != null) || 
               playerHexColors.containsKey(player.getUniqueId());
    }

    public Set<String> getAvailableColors() {
        Set<String> allColors = new HashSet<>(availableColors.keySet());
        allColors.addAll(availableGradients.keySet());
        return allColors;
    }

    public Map<String, ColorInfo> getAvailableColorInfos() {
        return new HashMap<>(availableColors);
    }

    public Map<String, GradientInfo> getAvailableGradientInfos() {
        return new HashMap<>(availableGradients);
    }

    public boolean isValidColor(String color) {
        return availableColors.containsKey(color) || availableGradients.containsKey(color);
    }

    public String getColorPreview(String colorName, String text) {
        if (availableColors.containsKey(colorName)) {
            String colorCode = availableColors.get(colorName).getCode();
            return org.bukkit.ChatColor.translateAlternateColorCodes('&', colorCode + text);
        } else if (availableGradients.containsKey(colorName)) {
            GradientInfo gradientInfo = availableGradients.get(colorName);
            return applyMiniMessageGradient(text, gradientInfo);
        }
        return text;
    }

    public String applyColor(Player player, String message) {
        // First, handle hex colors in the message itself (&#rrggbb format)
        message = translateHexColorCodes(message);

        // If player is null, just return the message with hex colors translated
        if (player == null) {
            return message;
        }

        // Check for player's hex color
        String hexColor = getPlayerHexColor(player);
        if (hexColor != null) {
            return translateHexColorCodes(hexColor + message);
        }

        // Check for player's regular color
        String playerColor = getPlayerColor(player);
        if (playerColor == null) {
            return message;
        }

        if (availableColors.containsKey(playerColor)) {
            // Simple color
            String colorCode = availableColors.get(playerColor).getCode();
            return translateHexColorCodes(org.bukkit.ChatColor.translateAlternateColorCodes('&', colorCode + message));
        } else if (availableGradients.containsKey(playerColor)) {
            // All gradients now use MiniMessage
            GradientInfo gradientInfo = availableGradients.get(playerColor);
            return applyMiniMessageGradient(message, gradientInfo);
        }

        return message;
    }

    // Method for translating colors in formats without applying player colors
    public String translateColors(String message) {
        // First check if it's MiniMessage format
        if (miniMessageHandler.isMiniMessageFormat(message)) {
            return miniMessageHandler.parseMiniMessage(message);
        }
        return translateHexColorCodes(org.bukkit.ChatColor.translateAlternateColorCodes('&', message));
    }
    
    /**
     * Process text that supports both MiniMessage and legacy formats
     */
    public String processText(String text) {
        return miniMessageHandler.processText(text);
    }
    
    /**
     * Get MiniMessage handler instance
     */
    public MiniMessageHandler getMiniMessageHandler() {
        return miniMessageHandler;
    }

    /**
     * Apply gradient using MiniMessage (handles both new and legacy formats)
     */
    private String applyMiniMessageGradient(String message, GradientInfo gradientInfo) {
        if (message.isEmpty()) {
            return message;
        }
        
        // Priority 1: Use MiniMessage syntax if available
        if (gradientInfo.hasMiniMessage()) {
            String miniMessageTemplate = gradientInfo.getMiniMessage();
            
            // Replace common placeholders in the template with the actual message
            String processedTemplate = miniMessageTemplate.replace("FIRE", message)
                                                         .replace("OCEAN", message)
                                                         .replace("FOREST", message)
                                                         .replace("SUNSET", message)
                                                         .replace("RAINBOW", message)
                                                         .replace("CYBERPUNK", message)
                                                         .replace("CHRISTMAS", message);
            
            // If no placeholder found, extract gradient syntax and apply to message
            if (processedTemplate.equals(miniMessageTemplate)) {
                // Extract gradient/rainbow syntax and apply to the message
                if (miniMessageTemplate.contains("<rainbow>")) {
                    return miniMessageHandler.applyRainbow(message);
                } else if (miniMessageTemplate.contains("<gradient:")) {
                    // Extract colors from the template
                    String gradientPart = miniMessageTemplate.substring(
                        miniMessageTemplate.indexOf("<gradient:") + 10,
                        miniMessageTemplate.indexOf(">")
                    );
                    String[] colors = gradientPart.split(":");
                    return miniMessageHandler.applyMultiGradient(message, colors);
                }
            }
            
            return miniMessageHandler.parseMiniMessage(processedTemplate);
        }
        
        // Priority 2: Convert legacy color list to MiniMessage gradient
        List<String> colors = gradientInfo.getColors();
        if (!colors.isEmpty()) {
            return miniMessageHandler.applyMultiGradient(message, colors.toArray(new String[0]));
        }
        
        // Fallback: return message as-is
        return message;
    }

    private String translateHexColorCodes(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        
        // Handle &#rrggbb format
        Pattern pattern = Pattern.compile("&#([a-fA-F0-9]{6})");
        Matcher matcher = pattern.matcher(message);
        
        while (matcher.find()) {
            String hexCode = matcher.group(0); // Full match including &#
            String hexValue = matcher.group(1); // Just the hex value
            
            try {
                // Convert to ChatColor hex format
                ChatColor color = ChatColor.of("#" + hexValue);
                message = message.replace(hexCode, color.toString());
            } catch (Exception e) {
                // If conversion fails, remove the invalid hex code
                message = message.replace(hexCode, "");
            }
            
            // Reset matcher after modification
            matcher = pattern.matcher(message);
        }

        // Handle #rrggbb format
        pattern = Pattern.compile("#([a-fA-F0-9]{6})");
        matcher = pattern.matcher(message);
        
        while (matcher.find()) {
            String hexCode = matcher.group(0); // Full match including #
            String hexValue = matcher.group(1); // Just the hex value
            
            try {
                // Convert to ChatColor hex format
                ChatColor color = ChatColor.of("#" + hexValue);
                message = message.replace(hexCode, color.toString());
            } catch (Exception e) {
                // If conversion fails, remove the invalid hex code
                message = message.replace(hexCode, "");
            }
            
            // Reset matcher after modification
            matcher = pattern.matcher(message);
        }
        
        // Finally translate any remaining & color codes
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
    }

    public boolean hasColorPermission(Player player, String color) {
        if (player == null) return false;
        if (availableGradients.containsKey(color)) {
            return player.hasPermission(availableGradients.get(color).getPermission());
        } else if (availableColors.containsKey(color)) {
            return player.hasPermission(availableColors.get(color).getPermission());
        }
        return player.hasPermission("zenutils.chatcolor.*");
    }

    // Inner classes for color and gradient information
    public static class ColorInfo {
        private final String code;
        private final String material;
        private final String name;
        private final List<String> lore;
        private final String permission;
        private final int slot;

        public ColorInfo(String code, String material, String name, List<String> lore, String permission, int slot) {
            this.code = code;
            this.material = material;
            this.name = name;
            this.lore = lore != null ? lore : new ArrayList<>();
            this.permission = permission;
            this.slot = slot;
        }

        public String getCode() { return code; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public List<String> getLore() { return lore; }
        public String getPermission() { return permission; }
        public int getSlot() { return slot; }
    }

    public static class GradientInfo {
        private final List<String> colors;
        private final String material;
        private final String name;
        private final List<String> lore;
        private final String permission;
        private final int slot;
        private final String miniMessage; // New field for MiniMessage syntax

        public GradientInfo(List<String> colors, String material, String name, List<String> lore, String permission, int slot) {
            this.colors = colors != null ? colors : new ArrayList<>();
            this.material = material;
            this.name = name;
            this.lore = lore != null ? lore : new ArrayList<>();
            this.permission = permission;
            this.slot = slot;
            this.miniMessage = null; // Default constructor doesn't set MiniMessage
        }
        
        public GradientInfo(List<String> colors, String material, String name, List<String> lore, String permission, int slot, String miniMessage) {
            this.colors = colors != null ? colors : new ArrayList<>();
            this.material = material;
            this.name = name;
            this.lore = lore != null ? lore : new ArrayList<>();
            this.permission = permission;
            this.slot = slot;
            this.miniMessage = miniMessage;
        }

        public List<String> getColors() { return colors; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public String getMiniMessage() { return miniMessage; }
        public boolean hasMiniMessage() { return miniMessage != null && !miniMessage.isEmpty(); }
        public List<String> getLore() { return lore; }
        public String getPermission() { return permission; }
        public int getSlot() { return slot; }
    }
}