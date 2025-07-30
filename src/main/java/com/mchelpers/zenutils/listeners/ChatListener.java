package com.mchelpers.zenutils.listeners;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.managers.ChatColorManager;
import com.mchelpers.zenutils.managers.ConfigManager;
import com.mchelpers.zenutils.managers.ModuleManager;
import com.mchelpers.zenutils.managers.TagManager;
import me.clip.placeholderapi.PlaceholderAPI;
import net.ess3.api.IEssentials;
import net.ess3.api.IUser;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.regex.Pattern;

public class ChatListener implements Listener {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private final ModuleManager moduleManager;
    private final ChatColorManager chatColorManager;
    private final TagManager tagManager;
    private final Map<UUID, Long> cooldowns;

    public ChatListener(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.moduleManager = plugin.getModuleManager();
        this.chatColorManager = plugin.getChatColorManager();
        this.tagManager = plugin.getTagManager();
        this.cooldowns = new HashMap<>();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        // Handle chat items first
        if (moduleManager.isModuleEnabled("chat-item")) {
            if (processChatItems(player, message, event)) {
                return; // Event was handled with custom components
            }
        }

        // Handle chat formatting with player name interactions
        if (moduleManager.isModuleEnabled("chat")) {
            handleChatFormatting(player, message, event);
        } else {
            // Handle chat colors even if chat formatting is disabled
            if (moduleManager.isModuleEnabled("chat-color")) {
                String coloredMessage = chatColorManager.applyColor(player, message);
                event.setMessage(coloredMessage);
            }
        }
    }

    private void handleChatFormatting(Player player, String message, AsyncPlayerChatEvent event) {
        // Apply chat colors to the message
        String finalMessage = message;
        if (moduleManager.isModuleEnabled("chat-color")) {
            finalMessage = chatColorManager.applyColor(player, message);
        }

        // Cancel the event to send custom formatted message
        event.setCancelled(true);

        // Get the chat format and replace placeholders (except player name)
        String format = formatChat(player, finalMessage);
        
        // Create the interactive player name component
        TextComponent playerNameComponent = createPlayerNameComponent(player);
        
        // Replace the player name placeholder with the interactive component
        String playerDisplayName = getPlayerDisplayName(player);
        
        // Create the full message
        TextComponent fullMessage = new TextComponent();


        // Split the format by the player name to insert the interactive component
        if (format.contains(playerDisplayName)) {
            String[] parts = format.split(Pattern.quote(playerDisplayName), 2);
            
            // Add the part before player name
            if (parts.length > 0 && !parts[0].isEmpty()) {
                fullMessage.addExtra(new TextComponent(parts[0]));
            }
            
            // Add the interactive player name
            fullMessage.addExtra(playerNameComponent);
            
            // Add the part after player name
            if (parts.length > 1 && !parts[1].isEmpty()) {
                fullMessage.addExtra(new TextComponent(parts[1]));
            }
        } else {
            // Fallback: just add the format as is (shouldn't happen normally)
            fullMessage.addExtra(new TextComponent(format));
            System.out.println("Warning: Chat format does not contain player name placeholder. Using fallback format.");
            System.out.println("playerDisplayName: " + playerDisplayName);
            System.out.println("format: " + format);
        }

        // Broadcast to all players
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            onlinePlayer.spigot().sendMessage(fullMessage);
        }

        // Send to console (stripped of formatting)
        Bukkit.getConsoleSender().sendMessage(ChatColor.stripColor(fullMessage.toLegacyText()));
    }

    private TextComponent createPlayerNameComponent(Player player) {
        String displayName = getPlayerDisplayName(player);
        TextComponent nameComponent = new TextComponent(displayName);

        // Only add hover event if hover info is enabled
        if (configManager.isHoverInfoEnabled()) {
            // Create hover text with player information
            List<String> hoverText = new ArrayList<>();
            
            // Add configurable hover information
            List<String> hoverInfo = configManager.getMessageList("player-hover-info");
            for (String info : hoverInfo) {
                if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                    info = PlaceholderAPI.setPlaceholders(player, info);
                }
                hoverText.add(ChatColor.translateAlternateColorCodes('&', info));
            }

            nameComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                TextComponent.fromLegacyText(String.join("\n", hoverText))));
        }

        // Only add click event if click-to-message is enabled
        if (configManager.isClickToMessageEnabled()) {
            // Create click event to send private message
            String clickMessage = configManager.getMessage("player-click-message")
                .replace("%player%", player.getName());
            nameComponent.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, clickMessage));
        }

        return nameComponent;
    }

    private boolean processChatItems(Player player, String message, AsyncPlayerChatEvent event) {
        String itemKeyword = configManager.getItemKeyword();
        String invKeyword = configManager.getInventoryKeyword();
        String enderKeyword = configManager.getEnderChestKeyword();

        boolean hasItemKeyword = message.contains(itemKeyword);
        boolean hasInvKeyword = message.contains(invKeyword);
        boolean hasEnderKeyword = message.contains(enderKeyword);
        boolean hasSpecialItem = hasItemKeyword || hasInvKeyword || hasEnderKeyword;

        if (hasSpecialItem) {
            // Check cooldown first
            if (isOnCooldown(player)) {
                long timeLeft = getCooldownTimeLeft(player);
                String cooldownMsg = configManager.getMessage("item-on-cooldown")
                    .replace("%time%", String.valueOf(timeLeft));
                player.sendMessage(cooldownMsg);
                event.setCancelled(true);
                return true; // Cancel the event
            }

            // Check if player has item in hand when using [item]
            if (hasItemKeyword && player.hasPermission("zenutils.chatitem.item")) {
                ItemStack item = player.getInventory().getItemInMainHand();
                if (item == null || item.getType() == Material.AIR) {
                    player.sendMessage(configManager.getMessage("no-item-in-hand"));
                    event.setCancelled(true);
                    return true; // Cancel the event
                }
            }

            // Set cooldown after all checks pass
            setCooldown(player);
        }

        List<BaseComponent> messageComponents = new ArrayList<>();
        String[] parts = message.split("(?=" + Pattern.quote(itemKeyword) + ")|(?=" + Pattern.quote(invKeyword) + ")|(?=" + Pattern.quote(enderKeyword) + ")|(?<=" + Pattern.quote(itemKeyword) + ")|(?<=" + Pattern.quote(invKeyword) + ")|(?<=" + Pattern.quote(enderKeyword) + ")");
        
        boolean hasReplacements = false;

        for (String part : parts) {
            if (part.equals(itemKeyword) && player.hasPermission("zenutils.chatitem.item")) {
                ItemStack item = player.getInventory().getItemInMainHand();
                if (item != null && item.getType() != Material.AIR) {
                    TextComponent itemComponent = createItemComponent(item);
                    messageComponents.add(itemComponent);
                    hasReplacements = true;
                } else {
                    // This should not happen as we check above, but safety check
                    player.sendMessage(configManager.getMessage("no-item-in-hand"));
                    event.setCancelled(true);
                    return true;
                }
            } else if (part.equals(invKeyword) && player.hasPermission("zenutils.chatitem.inventory")) {
                TextComponent invComponent = createInventoryComponent(player);
                messageComponents.add(invComponent);
                hasReplacements = true;
            } else if (part.equals(enderKeyword) && player.hasPermission("zenutils.chatitem.enderchest")) {
                TextComponent enderComponent = createEnderChestComponent(player);
                messageComponents.add(enderComponent);
                hasReplacements = true;
            } else if (!part.isEmpty()) {
                // Apply chat colors to regular text and handle hex colors properly
                String coloredPart = moduleManager.isModuleEnabled("chat-color") ? 
                    chatColorManager.applyColor(player, part) : ChatColor.translateAlternateColorCodes('&', part);
                messageComponents.add(new TextComponent(coloredPart));
            }
        }

        if (hasReplacements) {
            event.setCancelled(true);
            
            // Create the full message with format and interactive player name
            TextComponent fullMessage = new TextComponent();
            
            // Get the format and apply placeholders (except player name)
            String format = moduleManager.isModuleEnabled("chat") ? formatChatForItems(player) : "";
            String playerDisplayName = getPlayerDisplayName(player);
            
            if (moduleManager.isModuleEnabled("chat") && !format.isEmpty()) {
                // Split the format by the player name to insert the interactive component
                if (format.contains(playerDisplayName)) {
                    String[] formatParts = format.split(Pattern.quote(playerDisplayName), 2);
                    
                    // Add the part before player name
                    if (formatParts.length > 0 && !formatParts[0].isEmpty()) {
                        fullMessage.addExtra(new TextComponent(formatParts[0]));
                    }
                    
                    // Add the interactive player name
                    fullMessage.addExtra(createPlayerNameComponent(player));
                    
                    // Add the part after player name (before message)
                    if (formatParts.length > 1) {
                        String afterName = formatParts[1];
                        // Remove any %message% placeholder from the after-name part
                        afterName = afterName.replace("%message%", "");
                        if (!afterName.isEmpty()) {
                            fullMessage.addExtra(new TextComponent(afterName));
                        }
                    }
                } else {
                    // Fallback: add format without player name replacement
                    String formatWithoutMessage = format.replace("%message%", "");
                    if (!formatWithoutMessage.isEmpty()) {
                        fullMessage.addExtra(new TextComponent(formatWithoutMessage));
                    }
                }
            } else {
                // No chat formatting, just add player name and colon
                fullMessage.addExtra(createPlayerNameComponent(player));
                fullMessage.addExtra(new TextComponent(": "));
            }
            
            // Add the message components
            for (BaseComponent component : messageComponents) {
                fullMessage.addExtra(component);
            }
            
            // Broadcast to all players
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                onlinePlayer.spigot().sendMessage(fullMessage);
            }
            
            // Send to console
            Bukkit.getConsoleSender().sendMessage(ChatColor.stripColor(fullMessage.toLegacyText()));
            return true;
        }

        return false;
    }

    private TextComponent createItemComponent(ItemStack item) {
        String itemName = getItemDisplayName(item);
        String itemFormat = configManager.getItemFormat()
            .replace("%item_name%", itemName)
            .replace("%amount%", String.valueOf(item.getAmount()));
        
        // Apply chat colors and hex colors to the format (without player-specific colors)
        itemFormat = chatColorManager.translateColors(itemFormat);
        
        TextComponent component = new TextComponent(itemFormat);
        
        // Create hover text with item details
        List<String> hoverText = new ArrayList<>();
        hoverText.add(ChatColor.translateAlternateColorCodes('&', "&6" + itemName));
        hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Amount: &f" + item.getAmount()));
        hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Type: &f" + item.getType().name()));
        
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasLore()) {
                hoverText.add("");
                hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Lore:"));
                for (String lore : meta.getLore()) {
                    hoverText.add(ChatColor.translateAlternateColorCodes('&', "&f" + lore));
                }
            }
            
            if (meta.hasEnchants()) {
                hoverText.add("");
                hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Enchantments:"));
                meta.getEnchants().forEach((enchant, level) -> {
                    hoverText.add(ChatColor.translateAlternateColorCodes('&', "&f" + enchant.getKey().getKey() + " " + level));
                });
            }
        }
        
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
            TextComponent.fromLegacyText(String.join("\n", hoverText))));
        
        return component;
    }

    private TextComponent createInventoryComponent(Player player) {
        String invFormat = configManager.getInventoryFormat();
        invFormat = chatColorManager.translateColors(invFormat);
        TextComponent component = new TextComponent(invFormat);
        
        // Create hover text with inventory contents
        List<String> hoverText = new ArrayList<>();
        hoverText.add(ChatColor.translateAlternateColorCodes('&', "&6" + player.getName() + "'s Inventory"));
        hoverText.add("");
        
        ItemStack[] contents = player.getInventory().getContents();
        Map<Material, Integer> itemCounts = new HashMap<>();
        
        for (ItemStack item : contents) {
            if (item != null && item.getType() != Material.AIR) {
                itemCounts.put(item.getType(), itemCounts.getOrDefault(item.getType(), 0) + item.getAmount());
            }
        }
        
        if (itemCounts.isEmpty()) {
            hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Empty inventory"));
        } else {
            int count = 0;
            for (Map.Entry<Material, Integer> entry : itemCounts.entrySet()) {
                if (count >= 15) { // Limit to prevent spam
                    hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7... and more"));
                    break;
                }
                String itemName = formatMaterialName(entry.getKey());
                hoverText.add(ChatColor.translateAlternateColorCodes('&', "&f" + itemName + " &7x" + entry.getValue()));
                count++;
            }
        }
        
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
            TextComponent.fromLegacyText(String.join("\n", hoverText))));
        
        return component;
    }

    private TextComponent createEnderChestComponent(Player player) {
        String enderFormat = configManager.getEnderChestFormat();
        enderFormat = chatColorManager.translateColors(enderFormat);
        TextComponent component = new TextComponent(enderFormat);
        
        // Create hover text with ender chest contents
        List<String> hoverText = new ArrayList<>();
        hoverText.add(ChatColor.translateAlternateColorCodes('&', "&5" + player.getName() + "'s Ender Chest"));
        hoverText.add("");
        
        ItemStack[] contents = player.getEnderChest().getContents();
        Map<Material, Integer> itemCounts = new HashMap<>();
        
        for (ItemStack item : contents) {
            if (item != null && item.getType() != Material.AIR) {
                itemCounts.put(item.getType(), itemCounts.getOrDefault(item.getType(), 0) + item.getAmount());
            }
        }
        
        if (itemCounts.isEmpty()) {
            hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7Empty ender chest"));
        } else {
            int count = 0;
            for (Map.Entry<Material, Integer> entry : itemCounts.entrySet()) {
                if (count >= 15) { // Limit to prevent spam
                    hoverText.add(ChatColor.translateAlternateColorCodes('&', "&7... and more"));
                    break;
                }
                String itemName = formatMaterialName(entry.getKey());
                hoverText.add(ChatColor.translateAlternateColorCodes('&', "&f" + itemName + " &7x" + entry.getValue()));
                count++;
            }
        }
        
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
            TextComponent.fromLegacyText(String.join("\n", hoverText))));
        
        return component;
    }

    private String formatChat(Player player, String message) {
        String format = configManager.getChatFormat();

        // Replace player name with EssentialsX display name if available
        String displayName = getPlayerDisplayName(player);
        format = format.replace("%player_name%", displayName);
        format = format.replace("%message%", message);

        // Replace tag placeholder if tags module is enabled
        if (moduleManager.isModuleEnabled("tags")) {
            String playerTag = tagManager.getPlayerTagDisplay(player);
            format = format.replace("%zenutils_player_tag%", playerTag);
        } else {
            format = format.replace("%zenutils_player_tag%", "");
        }

        // Apply LuckPerms placeholders if available
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                LuckPerms luckPerms = LuckPermsProvider.get();
                User user = luckPerms.getUserManager().getUser(player.getUniqueId());
                if (user != null) {
                    String prefix = user.getCachedData().getMetaData().getPrefix();
                    String suffix = user.getCachedData().getMetaData().getSuffix();
                    
                    format = format.replace("%luckperms_prefix%", prefix != null ? prefix : "");
                    format = format.replace("%luckperms_suffix%", suffix != null ? suffix : "");
                }
            } catch (Exception e) {
                format = format.replace("%luckperms_prefix%", "");
                format = format.replace("%luckperms_suffix%", "");
            }
        } else {
            format = format.replace("%luckperms_prefix%", "");
            format = format.replace("%luckperms_suffix%", "");
        }

        // Apply PlaceholderAPI if available
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            format = PlaceholderAPI.setPlaceholders(player, format);
        }

        // Apply hex color translation and regular color codes (without player-specific colors)
        format = chatColorManager.translateColors(format);

        return format;
    }

    private String formatChatForItems(Player player) {
        String format = configManager.getChatFormat();

        // Replace player name placeholder but don't actually replace it yet
        // We'll handle the player name separately to make it interactive
        format = format.replace("%message%", ""); // Remove message placeholder for items

        // Replace tag placeholder if tags module is enabled
        if (moduleManager.isModuleEnabled("tags")) {
            String playerTag = tagManager.getPlayerTagDisplay(player);
            format = format.replace("%zenutils_player_tag%", playerTag);
        } else {
            format = format.replace("%zenutils_player_tag%", "");
        }

        // Apply LuckPerms placeholders if available
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                LuckPerms luckPerms = LuckPermsProvider.get();
                User user = luckPerms.getUserManager().getUser(player.getUniqueId());
                if (user != null) {
                    String prefix = user.getCachedData().getMetaData().getPrefix();
                    String suffix = user.getCachedData().getMetaData().getSuffix();
                    
                    format = format.replace("%luckperms_prefix%", prefix != null ? prefix : "");
                    format = format.replace("%luckperms_suffix%", suffix != null ? suffix : "");
                }
            } catch (Exception e) {
                format = format.replace("%luckperms_prefix%", "");
                format = format.replace("%luckperms_suffix%", "");
            }
        } else {
            format = format.replace("%luckperms_prefix%", "");
            format = format.replace("%luckperms_suffix%", "");
        }

        // Apply PlaceholderAPI if available
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            format = PlaceholderAPI.setPlaceholders(player, format);
        }

        // Replace player name with display name for splitting purposes
        String displayName = getPlayerDisplayName(player);
        format = format.replace("%player_name%", displayName);

        // Apply hex color translation and regular color codes (without player-specific colors)
        format = chatColorManager.translateColors(format);

        return format;
    }

    private String getPlayerDisplayName(Player player) {
        // Try to get EssentialsX display name first
        if (Bukkit.getPluginManager().isPluginEnabled("EssentialsX")) {
            try {
                IEssentials essentials = (IEssentials) Bukkit.getPluginManager().getPlugin("EssentialsX");
                if (essentials != null) {
                    IUser user = essentials.getUser(player);
                    if (user != null) {
                        String nickname = user.getFormattedNickname();
                        if (nickname != null && !nickname.isEmpty()) {
                            return nickname;
                        }
                    }
                }
            } catch (Exception e) {
                // Fallback to regular display name
            }
        }
        
        // Fallback to Bukkit display name
        return player.getDisplayName();
    }

    private String getItemDisplayName(ItemStack item) {
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasDisplayName()) {
                return meta.getDisplayName();
            }
        }
        
        return formatMaterialName(item.getType());
    }

    private String formatMaterialName(Material material) {
        String materialName = material.name().toLowerCase().replace("_", " ");
        return capitalizeWords(materialName);
    }

    private String capitalizeWords(String str) {
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        
        for (char c : str.toCharArray()) {
            if (Character.isWhitespace(c)) {
                capitalizeNext = true;
                result.append(c);
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }
        
        return result.toString();
    }

    private boolean isOnCooldown(Player player) {
        UUID playerId = player.getUniqueId();
        if (!cooldowns.containsKey(playerId)) {
            return false;
        }
        
        long cooldownTime = configManager.getChatItemCooldown() * 1000L;
        return System.currentTimeMillis() - cooldowns.get(playerId) < cooldownTime;
    }

    private void setCooldown(Player player) {
        cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    private long getCooldownTimeLeft(Player player) {
        UUID playerId = player.getUniqueId();
        if (!cooldowns.containsKey(playerId)) {
            return 0;
        }
        
        long cooldownTime = configManager.getChatItemCooldown() * 1000L;
        long timeLeft = cooldownTime - (System.currentTimeMillis() - cooldowns.get(playerId));
        return Math.max(0, timeLeft / 1000);
    }
}