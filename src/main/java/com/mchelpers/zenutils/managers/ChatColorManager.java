package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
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

    public ChatColorManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.playerColors = new HashMap<>();
        this.playerHexColors = new HashMap<>();
        this.availableColors = new HashMap<>();
        this.availableGradients = new HashMap<>();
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
                    GradientInfo gradientInfo = new GradientInfo(
                        gradientSection.getStringList("colors"),
                        gradientSection.getString("material", "PRISMARINE_CRYSTALS"),
                        gradientSection.getString("name", key.toUpperCase()),
                        gradientSection.getStringList("lore"),
                        gradientSection.getString("permission", "zenutils.chatcolor.gradient"),
                        gradientSection.getInt("slot", -1) // Get specific slot for this gradient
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
            List<String> gradient = availableGradients.get(colorName).getColors();
            return applyGradient(text, gradient);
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
            // Gradient color
            List<String> gradient = availableGradients.get(playerColor).getColors();
            return applyGradient(message, gradient);
        }

        return message;
    }

    // Method for translating colors in formats without applying player colors
    public String translateColors(String message) {
        return translateHexColorCodes(org.bukkit.ChatColor.translateAlternateColorCodes('&', message));
    }

    private String applyGradient(String message, List<String> gradient) {
        if (gradient.isEmpty() || message.isEmpty()) {
            return translateHexColorCodes(message);
        }

        StringBuilder result = new StringBuilder();
        int length = message.length();
        
        for (int i = 0; i < length; i++) {
            char c = message.charAt(i);
            if (c == ' ') {
                result.append(c);
                continue;
            }
            
            int colorIndex = (int) ((double) i / length * (gradient.size() - 1));
            String color = gradient.get(Math.min(colorIndex, gradient.size() - 1));
            result.append(org.bukkit.ChatColor.translateAlternateColorCodes('&', color)).append(c);
        }

        return translateHexColorCodes(result.toString());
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

        public GradientInfo(List<String> colors, String material, String name, List<String> lore, String permission, int slot) {
            this.colors = colors != null ? colors : new ArrayList<>();
            this.material = material;
            this.name = name;
            this.lore = lore != null ? lore : new ArrayList<>();
            this.permission = permission;
            this.slot = slot;
        }

        public List<String> getColors() { return colors; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public List<String> getLore() { return lore; }
        public String getPermission() { return permission; }
        public int getSlot() { return slot; }
    }
}