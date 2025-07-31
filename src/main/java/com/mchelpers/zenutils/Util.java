package com.mchelpers.zenutils;

import org.bukkit.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Util {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([a-fA-F0-9]{6})");
    private static final Pattern HEX_PATTERN_SIMPLE = Pattern.compile("#([a-fA-F0-9]{6})");

    public static String color(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        
        // First apply legacy color codes
        String result = ChatColor.translateAlternateColorCodes('&', str);
        
        // Then apply hex color codes
        result = translateHexColorCodes(result);
        
        return result;
    }

    private static String translateHexColorCodes(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        
        // Handle &#rrggbb format
        Matcher matcher = HEX_PATTERN.matcher(message);
        while (matcher.find()) {
            String hexCode = matcher.group(0); // Full match including &#
            String hexValue = matcher.group(1); // Just the hex value
            
            try {
                // Convert to legacy format §x§r§r§g§g§b§b
                String legacyHex = convertHexToLegacy(hexValue);
                message = message.replace(hexCode, legacyHex);
            } catch (Exception e) {
                // If conversion fails, remove the invalid hex code
                message = message.replace(hexCode, "");
            }
            
            // Reset matcher after modification
            matcher = HEX_PATTERN.matcher(message);
        }

        // Handle #rrggbb format
        matcher = HEX_PATTERN_SIMPLE.matcher(message);
        while (matcher.find()) {
            String hexCode = matcher.group(0); // Full match including #
            String hexValue = matcher.group(1); // Just the hex value
            
            try {
                // Convert to legacy format §x§r§r§g§g§b§b
                String legacyHex = convertHexToLegacy(hexValue);
                message = message.replace(hexCode, legacyHex);
            } catch (Exception e) {
                // If conversion fails, remove the invalid hex code
                message = message.replace(hexCode, "");
            }
            
            // Reset matcher after modification
            matcher = HEX_PATTERN_SIMPLE.matcher(message);
        }

        return message;
    }

    private static String convertHexToLegacy(String hex) {
        StringBuilder sb = new StringBuilder("§x");
        for (char c : hex.toCharArray()) {
            sb.append('§').append(c);
        }
        return sb.toString();
    }

    // Backward compatibility method
    public static String colorize(String str) {
        return color(str);
    }
}