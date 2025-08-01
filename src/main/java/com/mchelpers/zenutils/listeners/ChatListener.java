package com.mchelpers.zenutils.listeners;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.Util;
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

    /**
     * Primary chat handler - processes chat formatting and items
     * Priority: HIGH - runs AFTER LPC has processed the chat format
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        String format = event.getFormat();

        // Check if this is a special chat that should be ignored
        if (isSpecialChat(event, player, message, format)) {
            return; // Ignore this chat event - it's from a special chat like island, gang, etc.
        }

        // Handle chat items first
        if (moduleManager.isModuleEnabled("chat-item")) {
            if (processChatItems(player, message, event)) {
                return; // Event was handled with custom components
            }
        }

        // Handle chat formatting with player name interactions
        if (moduleManager.isModuleEnabled("chat")) {
            handleChatFormatting(player, message, event);
        }
        // Note: Chat colors are handled by the HIGHEST priority handler to ensure LPC compatibility
    }

    /**
     * Secondary event handler for chat colors only - runs AFTER LPC
     * This ensures compatibility with LPC while still applying our chat colors
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerChatColors(AsyncPlayerChatEvent event) {
        // Only apply chat colors if the event hasn't been cancelled and we're not handling full chat formatting
        if (event.isCancelled() || moduleManager.isModuleEnabled("chat")) {
            return;
        }

        Player player = event.getPlayer();
        String message = event.getMessage();
        String format = event.getFormat();

        // Check if this is a special chat that should be ignored
        if (isSpecialChat(event, player, message, format)) {
            return;
        }

        // Apply chat colors as a final step, after LPC has done its work
        if (moduleManager.isModuleEnabled("chat-color")) {
            String coloredMessage = chatColorManager.applyColor(player, message);
            event.setMessage(coloredMessage);
            
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("Applied chat colors after LPC: " + coloredMessage);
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
        boolean nameInserted = insertPlayerNameComponent(format, playerDisplayName, playerNameComponent, fullMessage);
        
        if (!nameInserted) {
            // Fallback: just add the format as is
            fullMessage.addExtra(new TextComponent(format));
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().warning("Could not insert player name component. Using fallback format.");
                plugin.getLogger().info("playerDisplayName: " + playerDisplayName);
                plugin.getLogger().info("format: " + format);
            }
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
                // Use improved method to insert player name component for chat items
                boolean nameInserted = insertPlayerNameComponentForItems(format, playerDisplayName, createPlayerNameComponent(player), fullMessage);
                
                if (!nameInserted) {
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
        
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasLore()) {
                hoverText.add("");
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

        // Apply LuckPerms placeholders ONLY if LPC is not handling them
        if (shouldHandleLuckPermsPlaceholders()) {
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
        }
        // If LPC is detected, leave LuckPerms placeholders for LPC to handle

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

        // Apply LuckPerms placeholders ONLY if LPC is not handling them
        if (shouldHandleLuckPermsPlaceholders()) {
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
        }
        // If LPC is detected, leave LuckPerms placeholders for LPC to handle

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
                            // Apply our own color system to the nickname to ensure consistency
                            return Util.color(nickname);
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

    /**
     * Determines if the chat event is from a special chat (like island chat, gang chat, etc.)
     * that should be ignored by ZenUtils chat formatting and colors.
     * Compatible with LPC (LuckPerms Chat) and other chat formatting plugins.
     * 
     * @param event The chat event
     * @param player The player who sent the message
     * @param message The message content
     * @param format The current chat format
     * @return true if this is a special chat that should be ignored
     */
    private boolean isSpecialChat(AsyncPlayerChatEvent event, Player player, String message, String format) {
        // Check MoltenGangs gang chat first
        if (plugin.getMoltenGangsHook().isMoltenGangsEnabled() && 
            plugin.getMoltenGangsHook().isPlayerInGangChat(player)) {
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("ChatListener: Ignoring gang chat message from " + player.getName());
            }
            return true; // This is gang chat, ignore it
        }
        
        // Check SuperiorSkyblock2 island chat
        if (plugin.getSuperiorSkyblockHook().isSuperiorSkyblockEnabled() && 
            plugin.getSuperiorSkyblockHook().isPlayerInIslandChat(player)) {
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("ChatListener: Ignoring island chat message from " + player.getName());
            }
            return true; // This is island chat, ignore it
        }
        
        // If global-chat-only is enabled, check if this looks like a special chat
        if (configManager.isGlobalChatOnly()) {
            
            // Method 1: Check if the format contains any ignored prefixes
            List<String> ignoredPrefixes = configManager.getIgnoredChatPrefixes();
            for (String prefix : ignoredPrefixes) {
                if (format.contains(prefix)) {
                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Ignoring chat with format containing prefix: " + prefix);
                    }
                    return true;
                }
            }
            
            // Method 2: Check if the message itself contains ignored prefixes
            for (String prefix : ignoredPrefixes) {
                if (message.startsWith(prefix)) {
                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Ignoring chat with message starting with prefix: " + prefix);
                    }
                    return true;
                }
            }
            
            // Method 3: Check event recipients (LPC and special chats often limit recipients)
            int totalOnline = Bukkit.getOnlinePlayers().size();
            int recipients = event.getRecipients().size();
            
            // If significantly fewer recipients than online players, likely a special chat
            if (recipients < totalOnline * 0.8 && recipients > 0) {
                if (plugin.getConfig().getBoolean("debug", false)) {
                    plugin.getLogger().info("Ignoring chat with limited recipients: " + recipients + "/" + totalOnline);
                }
                return true;
            }
            
            // Method 4: Analyze format structure (used in multiple checks)
            boolean hasStandardPlaceholders = format.contains("%1$s") || format.contains("%2$s") || 
                                            format.contains("{0}") || format.contains("{1}") || 
                                            format.contains("%s");
            
            // Check if format has complex LuckPerms patterns (indicating LPC usage)
            boolean hasLuckPermsPatterns = format.contains("%luckperms_") || 
                                         format.contains("%group%") || 
                                         format.contains("%prefix%") || 
                                         format.contains("%suffix%");
            
            // Method 5: LPC (LuckPerms Chat) compatibility checks
            if (configManager.isLPCCompatibilityEnabled()) {
                // If no standard placeholders but has LuckPerms patterns, likely LPC handling special chat
                if (!hasStandardPlaceholders && hasLuckPermsPatterns) {
                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Ignoring chat with LPC-style format: " + format);
                    }
                    return true;
                }
                
                // Check for LPC-specific patterns in special chats
                if (format.matches(".*%luckperms_.*\\[(Island|Gang|Guild|Party|Local|Staff|Admin|G|I)\\].*")) {
                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Ignoring LPC special chat with pattern: " + format);
                    }
                    return true;
                }
            }
            
            // Method 6: Check for common special chat patterns in format
            if (format.matches(".*\\[(Island|Gang|Guild|Party|Local|Staff|Admin)\\].*")) {
                if (plugin.getConfig().getBoolean("debug", false)) {
                    plugin.getLogger().info("Ignoring chat with special chat pattern in format: " + format);
                }
                return true;
            }
            
            // Method 7: Check for non-standard format structure (likely from another chat plugin)
            if (!hasStandardPlaceholders && !format.contains("%player_name%") && !format.contains("%message%")) {
                if (plugin.getConfig().getBoolean("debug", false)) {
                    plugin.getLogger().info("Ignoring chat with non-standard format structure: " + format);
                }
                return true;
            }
        }
        
        // Debug: Log detailed info about unrecognized chats when debug is enabled
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("Allowing chat - Format: '" + format + "' | Recipients: " + event.getRecipients().size() + "/" + Bukkit.getOnlinePlayers().size());
        }
        
        return false; // This appears to be global chat, allow ZenUtils to handle it
    }
    
    /**
     * Check if ZenUtils should handle LuckPerms placeholders directly
     * Returns false if LPC is detected and should handle LuckPerms placeholders instead
     */
    private boolean shouldHandleLuckPermsPlaceholders() {
        // If LPC compatibility is disabled, always handle LuckPerms placeholders
        if (!configManager.isLPCCompatibilityEnabled()) {
            return true;
        }
        
        // Check if LPC plugin is installed (common LPC plugin names)
        boolean lpcDetected = Bukkit.getPluginManager().isPluginEnabled("LPC") ||
                             Bukkit.getPluginManager().isPluginEnabled("LuckPermsChat") ||
                             Bukkit.getPluginManager().isPluginEnabled("LuckPerms-Chat");
        
        if (lpcDetected && plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("LPC detected - ZenUtils will not handle LuckPerms placeholders directly");
        }
        
        // If LPC is detected, let LPC handle LuckPerms placeholders
        return !lpcDetected;
    }
    

    
    /**
     * Utility method to help diagnose chat format issues with LPC and other plugins.
     * Call this method with /zenutils debug-chat to see current chat information.
     */
    public void debugChatInfo(Player player) {
        if (!player.hasPermission("zenutils.admin")) {
            return;
        }
        
        player.sendMessage("§6=== ZenUtils Chat Debug ===");
        player.sendMessage("§7LPC Compatibility: §e" + configManager.isLPCCompatibilityEnabled());
        player.sendMessage("§7Global Chat Only: §e" + configManager.isGlobalChatOnly());
        player.sendMessage("§7Ignored Prefixes: §e" + String.join(", ", configManager.getIgnoredChatPrefixes()));
        player.sendMessage("§7Debug Mode: §e" + plugin.getConfig().getBoolean("debug", false));
        
        // LPC and LuckPerms detection
        boolean lpcDetected = Bukkit.getPluginManager().isPluginEnabled("LPC") ||
                             Bukkit.getPluginManager().isPluginEnabled("LuckPermsChat") ||
                             Bukkit.getPluginManager().isPluginEnabled("LuckPerms-Chat");
        boolean luckPermsEnabled = Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
        
        player.sendMessage("§7LPC Plugin Detected: §e" + lpcDetected);
        player.sendMessage("§7LuckPerms Plugin: §e" + luckPermsEnabled);
        player.sendMessage("§7ZenUtils Handles LuckPerms Placeholders: §e" + shouldHandleLuckPermsPlaceholders());
        
        // MoltenGangs detection
        boolean moltenGangsEnabled = plugin.getMoltenGangsHook().isMoltenGangsEnabled();
        player.sendMessage("§7MoltenGangs Plugin: §e" + moltenGangsEnabled);
        if (moltenGangsEnabled) {
            player.sendMessage("§7MoltenGangs Hook Status: §e" + plugin.getMoltenGangsHook().getDebugInfo());
        }
        
        // SuperiorSkyblock2 detection
        boolean superiorSkyblockEnabled = plugin.getSuperiorSkyblockHook().isSuperiorSkyblockEnabled();
        player.sendMessage("§7SuperiorSkyblock2 Plugin: §e" + superiorSkyblockEnabled);
        if (superiorSkyblockEnabled) {
            player.sendMessage("§7SuperiorSkyblock2 Hook Status: §e" + plugin.getSuperiorSkyblockHook().getDebugInfo());
        }
        
        player.sendMessage("§c§lNote: §cSend a chat message to see format detection in console!");
    }
    
    /**
     * Improved method to insert player name component that handles nicknames with colors properly
     */
    private boolean insertPlayerNameComponent(String format, String playerDisplayName, TextComponent playerNameComponent, TextComponent fullMessage) {
        // Method 1: Try direct contains and split (works for simple cases)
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
            
            return true;
        }
        
        // Method 2: Compare without colors (for nicknames with color codes)
        String formatNoColors = ChatColor.stripColor(format);
        String nameNoColors = ChatColor.stripColor(playerDisplayName);
        
        if (formatNoColors.contains(nameNoColors)) {
            // Find the position in the stripped version
            int startPos = formatNoColors.indexOf(nameNoColors);
            int endPos = startPos + nameNoColors.length();
            
            // Now find the corresponding positions in the original colored format
            String beforeName = getSubstringByStrippedPosition(format, 0, startPos);
            String afterName = getSubstringByStrippedPosition(format, endPos, formatNoColors.length());
            
            // Add the part before player name
            if (beforeName != null && !beforeName.isEmpty()) {
                fullMessage.addExtra(new TextComponent(beforeName));
            }
            
            // Add the interactive player name
            fullMessage.addExtra(playerNameComponent);
            
            // Add the part after player name
            if (afterName != null && !afterName.isEmpty()) {
                fullMessage.addExtra(new TextComponent(afterName));
            }
            
            return true;
        }
        
        return false; // Could not insert player name component
    }
    
    /**
     * Get substring from colored text based on positions in the stripped version
     */
    private String getSubstringByStrippedPosition(String coloredText, int strippedStart, int strippedEnd) {
        StringBuilder result = new StringBuilder();
        int strippedPos = 0;
        
        for (int i = 0; i < coloredText.length(); i++) {
            char c = coloredText.charAt(i);
            
            // Check for Bukkit color codes (§ followed by a character)
            if (c == '§' && i + 1 < coloredText.length()) {
                // Include color code in result if we're in the target range
                if (strippedPos >= strippedStart && strippedPos < strippedEnd) {
                    result.append(c);
                    if (i + 1 < coloredText.length()) {
                        result.append(coloredText.charAt(i + 1));
                    }
                }
                i++; // Skip the color code character
                continue;
            }
            
            // Check for hex color codes (&#RRGGBB or #RRGGBB)
            if (c == '&' && i + 1 < coloredText.length() && coloredText.charAt(i + 1) == '#' && i + 7 < coloredText.length()) {
                // Include hex color code in result if we're in the target range
                if (strippedPos >= strippedStart && strippedPos < strippedEnd) {
                    // Include &#RRGGBB (8 characters total)
                    for (int j = 0; j < 8 && i + j < coloredText.length(); j++) {
                        result.append(coloredText.charAt(i + j));
                    }
                }
                i += 7; // Skip the hex color code
                continue;
            }
            
            // Check for simple hex color codes (#RRGGBB)
            if (c == '#' && i + 6 < coloredText.length()) {
                boolean isHex = true;
                for (int j = 1; j <= 6; j++) {
                    char hexChar = coloredText.charAt(i + j);
                    if (!((hexChar >= '0' && hexChar <= '9') || (hexChar >= 'a' && hexChar <= 'f') || (hexChar >= 'A' && hexChar <= 'F'))) {
                        isHex = false;
                        break;
                    }
                }
                
                if (isHex) {
                    // Include hex color code in result if we're in the target range
                    if (strippedPos >= strippedStart && strippedPos < strippedEnd) {
                        // Include #RRGGBB (7 characters total)
                        for (int j = 0; j < 7 && i + j < coloredText.length(); j++) {
                            result.append(coloredText.charAt(i + j));
                        }
                    }
                    i += 6; // Skip the hex color code
                    continue;
                }
            }
            
            // Regular character - check if it's in our target range
            if (strippedPos >= strippedStart && strippedPos < strippedEnd) {
                result.append(c);
            }
            
            // Only increment position for visible characters
            strippedPos++;
        }
        
        return result.toString();
    }
    
    /**
     * Specialized version for chat items that also removes %message% placeholder
     */
    private boolean insertPlayerNameComponentForItems(String format, String playerDisplayName, TextComponent playerNameComponent, TextComponent fullMessage) {
        // Method 1: Try direct contains and split (works for simple cases)
        if (format.contains(playerDisplayName)) {
            String[] parts = format.split(Pattern.quote(playerDisplayName), 2);
            
            // Add the part before player name
            if (parts.length > 0 && !parts[0].isEmpty()) {
                fullMessage.addExtra(new TextComponent(parts[0]));
            }
            
            // Add the interactive player name
            fullMessage.addExtra(playerNameComponent);
            
            // Add the part after player name (remove %message% placeholder)
            if (parts.length > 1) {
                String afterName = parts[1].replace("%message%", "");
                if (!afterName.isEmpty()) {
                    fullMessage.addExtra(new TextComponent(afterName));
                }
            }
            
            return true;
        }
        
        // Method 2: Compare without colors (for nicknames with color codes)
        String formatNoColors = ChatColor.stripColor(format);
        String nameNoColors = ChatColor.stripColor(playerDisplayName);
        
        if (formatNoColors.contains(nameNoColors)) {
            // Find the position in the stripped version
            int startPos = formatNoColors.indexOf(nameNoColors);
            int endPos = startPos + nameNoColors.length();
            
            // Now find the corresponding positions in the original colored format
            String beforeName = getSubstringByStrippedPosition(format, 0, startPos);
            String afterName = getSubstringByStrippedPosition(format, endPos, formatNoColors.length());
            
            // Add the part before player name
            if (beforeName != null && !beforeName.isEmpty()) {
                fullMessage.addExtra(new TextComponent(beforeName));
            }
            
            // Add the interactive player name
            fullMessage.addExtra(playerNameComponent);
            
            // Add the part after player name (remove %message% placeholder)
            if (afterName != null && !afterName.isEmpty()) {
                afterName = afterName.replace("%message%", "");
                if (!afterName.isEmpty()) {
                    fullMessage.addExtra(new TextComponent(afterName));
                }
            }
            
            return true;
        }
        
        return false; // Could not insert player name component
    }
}