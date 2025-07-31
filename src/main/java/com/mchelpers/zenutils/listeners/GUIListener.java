package com.mchelpers.zenutils.listeners;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.Util;
import com.mchelpers.zenutils.managers.ChatColorManager;
import com.mchelpers.zenutils.managers.ConfigManager;
import com.mchelpers.zenutils.managers.TagManager;
import com.mchelpers.zenutils.managers.TitlesManager;
import com.mchelpers.zenutils.managers.GUIManager;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class GUIListener implements Listener {

    private final ZenUtils plugin;
    private final ChatColorManager chatColorManager;
    private final TagManager tagManager;
    private final TitlesManager titlesManager;
    private final ConfigManager configManager;
    private final GUIManager guiManager;
    private final Map<UUID, Boolean> awaitingHexInput;
    private final Pattern hexPattern = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    public GUIListener(ZenUtils plugin) {
        this.plugin = plugin;
        this.chatColorManager = plugin.getChatColorManager();
        this.tagManager = plugin.getTagManager();
        this.titlesManager = plugin.getTitlesManager();
        this.configManager = plugin.getConfigManager();
        this.guiManager = plugin.getGUIManager();
        this.awaitingHexInput = new HashMap<>();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        String actualTitle = event.getView().getTitle();

        // Check if it's one of our GUIs by comparing with configured titles
        boolean isOurGUI = false;
        String guiType = null;
        
        // Remove pagination info from the title for comparison (e.g., " (Page 1)")
        String cleanActualTitle = actualTitle.replaceAll("\\s*\\(Page \\d+\\)\\s*$", "").trim();
        String strippedActualTitle = ChatColor.stripColor(cleanActualTitle);

        // Check against configured titles first (more reliable)
        String chatColorTitle = configManager.getChatColorGUITitle();
        String strippedChatColorTitle = ChatColor.stripColor(Util.color(chatColorTitle));
        if (strippedActualTitle.equals(strippedChatColorTitle)) {
            isOurGUI = true;
            guiType = "chatcolor";
        } else {
            String tagsTitle = tagManager.getTagsGUITitle();
            String strippedTagsTitle = ChatColor.stripColor(Util.color(tagsTitle));
            if (strippedActualTitle.equals(strippedTagsTitle)) {
                isOurGUI = true;
                guiType = "tags";
            } else {
                String titlesTitle = titlesManager.getTitlesGUITitle();
                String strippedTitlesTitle = ChatColor.stripColor(Util.color(titlesTitle));
                if (strippedActualTitle.equals(strippedTitlesTitle)) {
                    isOurGUI = true;
                    guiType = "titles";
                }
            }
        }

        // Fallback: check with hardcoded keywords (for backwards compatibility)
        if (!isOurGUI) {
            if (actualTitle.contains("Chat Colors")) {
                isOurGUI = true;
                guiType = "chatcolor";
            } else if (actualTitle.contains("Tags")) {
                isOurGUI = true;
                guiType = "tags";
            } else if (actualTitle.contains("Titles")) {
                isOurGUI = true;
                guiType = "titles";
            }
        }

        if (isOurGUI) {
            // Always cancel the event for our GUIs to prevent item movement/stealing
            event.setCancelled(true);
            
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem == null || !clickedItem.hasItemMeta() || !clickedItem.getItemMeta().hasDisplayName()) {
                return; // Don't process clicks on empty slots or items without names
            }

            String displayName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());

            // Handle navigation clicks first
            if (displayName.contains("Next Page")) {
                guiManager.handleNextPage(player);
                return;
            }
            if (displayName.contains("Previous")) {
                guiManager.handlePreviousPage(player);
                return;
            }
            if (displayName.startsWith("Page ")) {
                return; // Page info item, do nothing
            }

            // Handle GUI-specific actions
            switch (guiType) {
                case "chatcolor":
                    handleChatColorGUI(event, player);
                    break;
                case "tags":
                    handleTagsGUI(event, player);
                    break;
                case "titles":
                    handleTitlesGUI(event, player);
                    break;
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        String actualTitle = event.getView().getTitle();

        // Check if it's one of our GUIs using the same logic as InventoryClickEvent
        boolean isOurGUI = false;
        
        // Remove pagination info from the title for comparison (e.g., " (Page 1)")
        String cleanActualTitle = actualTitle.replaceAll("\\s*\\(Page \\d+\\)\\s*$", "").trim();
        String strippedActualTitle = ChatColor.stripColor(cleanActualTitle);

        // Check against configured titles first (more reliable)
        String chatColorTitle = configManager.getChatColorGUITitle();
        String strippedChatColorTitle = ChatColor.stripColor(Util.color(chatColorTitle));
        if (strippedActualTitle.equals(strippedChatColorTitle)) {
            isOurGUI = true;
        } else {
            String tagsTitle = tagManager.getTagsGUITitle();
            String strippedTagsTitle = ChatColor.stripColor(Util.color(tagsTitle));
            if (strippedActualTitle.equals(strippedTagsTitle)) {
                isOurGUI = true;
            } else {
                String titlesTitle = titlesManager.getTitlesGUITitle();
                String strippedTitlesTitle = ChatColor.stripColor(Util.color(titlesTitle));
                if (strippedActualTitle.equals(strippedTitlesTitle)) {
                    isOurGUI = true;
                }
            }
        }

        // Fallback: check with hardcoded keywords (for backwards compatibility)
        if (!isOurGUI) {
            isOurGUI = actualTitle.contains("Chat Colors") || 
                      actualTitle.contains("Tags") || 
                      actualTitle.contains("Titles");
        }

        if (isOurGUI) {
            // Cancel drag events in our GUIs to prevent item stealing
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            Player player = (Player) event.getPlayer();
            guiManager.clearPlayerData(player);
        }
    }

    private void handleChatColorGUI(InventoryClickEvent event, Player player) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta() || !clickedItem.getItemMeta().hasDisplayName()) {
            return;
        }

        String displayName = clickedItem.getItemMeta().getDisplayName();
        String strippedDisplayName = normalizeText(displayName);

        // Handle reset item - compare with configured name
        String resetName = configManager.getChatColorResetName();
        String normalizedResetName = normalizeText(resetName);
        if (strippedDisplayName.equals(normalizedResetName)) {
            chatColorManager.resetPlayerColor(player);
            player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("chat-color-reset")));
            player.closeInventory();
            return;
        }

        // Handle hex item - compare with configured name
        String hexName = configManager.getChatColorHexName();
        String normalizedHexName = normalizeText(hexName);
        if (strippedDisplayName.equals(normalizedHexName)) {
            awaitingHexInput.put(player.getUniqueId(), true);
            player.closeInventory();
            player.sendMessage(Util.color(configManager.getPrefix() + 
                "&eType your HEX color in chat (format: #RRGGBB)"));
            player.sendMessage(Util.color(configManager.getPrefix() + 
                "&7Example: &c#FF5555 &eor type &ccancel &eto cancel"));
            return;
        }

        // Handle color selection - check both regular colors and gradients
        Map<String, ChatColorManager.ColorInfo> colors = chatColorManager.getAvailableColorInfos();
        for (Map.Entry<String, ChatColorManager.ColorInfo> entry : colors.entrySet()) {
            String colorName = entry.getKey();
            ChatColorManager.ColorInfo colorInfo = entry.getValue();
            String configuredName = normalizeText(colorInfo.getName());
            
            if (strippedDisplayName.equals(configuredName)) {
                if (chatColorManager.hasColorPermission(player, colorName)) {
                    chatColorManager.setPlayerColor(player, colorName);
                    String message = configManager.getMessage("chat-color-set").replace("%color%", colorName);
                    player.sendMessage(Util.color(configManager.getPrefix() + message));
                    player.closeInventory();
                } else {
                    player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("no-permission")));
                }
                return;
            }
        }

        // Handle gradient selection - improved handling for gradient items
        Map<String, ChatColorManager.GradientInfo> gradients = chatColorManager.getAvailableGradientInfos();
        for (Map.Entry<String, ChatColorManager.GradientInfo> entry : gradients.entrySet()) {
            String gradientName = entry.getKey();
            ChatColorManager.GradientInfo gradientInfo = entry.getValue();
            
            // Get the raw name and normalize it for comparison
            String rawName = gradientInfo.getName();
            String configuredName = normalizeText(rawName);
            
            if (strippedDisplayName.equals(configuredName)) {
                if (chatColorManager.hasColorPermission(player, gradientName)) {
                    chatColorManager.setPlayerColor(player, gradientName);
                    String message = configManager.getMessage("chat-color-set").replace("%color%", gradientName);
                    player.sendMessage(Util.color(configManager.getPrefix() + message));
                    player.closeInventory();
                } else {
                    player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("no-permission")));
                }
                return;
            }
        }
    }

    private void handleTagsGUI(InventoryClickEvent event, Player player) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta() || !clickedItem.getItemMeta().hasDisplayName()) {
            return;
        }

        String displayName = clickedItem.getItemMeta().getDisplayName();
        String strippedDisplayName = normalizeText(displayName);

        // Handle reset item - compare with configured name
        String resetName = tagManager.getTagsRemoveName();
        String normalizedResetName = normalizeText(resetName);
        if (strippedDisplayName.equals(normalizedResetName)) {
            tagManager.removePlayerTag(player);
                            player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("tags.reset")));
            player.closeInventory();
            return;
        }

        // Handle tag selection
        Map<String, TagManager.TagInfo> tags = tagManager.getAvailableTags();
        for (Map.Entry<String, TagManager.TagInfo> entry : tags.entrySet()) {
            String tagId = entry.getKey();
            TagManager.TagInfo tagInfo = entry.getValue();
            String configuredName = normalizeText(tagInfo.getName());
            
            if (strippedDisplayName.equals(configuredName)) {
                if (tagManager.hasTagPermission(player, tagId)) {
                    tagManager.setPlayerTag(player, tagId);
                    String tagDisplay = tagManager.getPlayerTagDisplay(player);
                    String message = configManager.getMessage("tags.set").replace("%tag%", tagDisplay);
                    player.sendMessage(Util.color(configManager.getPrefix() + message));
                    player.closeInventory();
                } else {
                    player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("tags.no-permission-tag")));
                }
                return;
            }
        }
    }

    private void handleTitlesGUI(InventoryClickEvent event, Player player) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta() || !clickedItem.getItemMeta().hasDisplayName()) {
            return;
        }

        String displayName = clickedItem.getItemMeta().getDisplayName();
        String strippedDisplayName = normalizeText(displayName);

        // Handle reset item - compare with configured name
        String resetName = titlesManager.getTitlesRemoveName();
        String normalizedResetName = normalizeText(resetName);
        if (strippedDisplayName.equals(normalizedResetName)) {
            titlesManager.removePlayerTitle(player);
                            player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("titles.reset")));
            player.closeInventory();
            return;
        }

        // Handle title selection
        Map<String, TitlesManager.TitleInfo> titles = titlesManager.getAvailableTitles();
        for (Map.Entry<String, TitlesManager.TitleInfo> entry : titles.entrySet()) {
            String titleId = entry.getKey();
            TitlesManager.TitleInfo titleInfo = entry.getValue();
            String configuredName = normalizeText(titleInfo.getName());
            
            if (strippedDisplayName.equals(configuredName)) {
                if (titlesManager.hasTitlePermission(player, titleId)) {
                    titlesManager.setPlayerTitle(player, titleId);
                    String titleDisplay = titlesManager.getPlayerTitleDisplay(player);
                    String message = configManager.getMessage("titles.set").replace("%title%", titleDisplay);
                    player.sendMessage(Util.color(configManager.getPrefix() + message));
                    player.closeInventory();
                } else {
                    player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("titles.no-permission-title")));
                }
                return;
            }
        }
    }

    /**
     * Normalizes text by properly handling all types of color codes including hex colors.
     * This method ensures consistent comparison by stripping all formatting while preserving the actual text content.
     */
    private String normalizeText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        // Create a copy to work with
        String result = text;
        
        // First handle hex color codes in &#rrggbb format
        result = result.replaceAll("&#[0-9a-fA-F]{6}", "");
        
        // Handle hex color codes in #rrggbb format
        result = result.replaceAll("#[0-9a-fA-F]{6}", "");
        
        // Handle legacy color codes (&a, &b, etc.)
        result = result.replaceAll("&[0-9a-fk-orxA-FK-ORX]", "");
        
        // Handle section symbol color codes (§a, §b, etc.)
        result = result.replaceAll("§[0-9a-fk-orxA-FK-ORX]", "");
        
        // Handle Minecraft's hex color format (§x§r§r§g§g§b§b)
        result = result.replaceAll("§x(§[0-9a-fA-F]){6}", "");
        
        // Remove any remaining section symbols that might be artifacts
        result = result.replaceAll("§", "");
        
        // Remove any remaining & symbols that might be artifacts (but be careful not to remove legitimate &)
        // Only remove & if followed by a color code character
        result = result.replaceAll("&(?=[0-9a-fk-orxA-FK-ORX])", "");
        
        // Clean up extra whitespace and trim
        result = result.replaceAll("\\s+", " ").trim();
        
        return result;
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        if (!awaitingHexInput.containsKey(playerId)) {
            return;
        }

        event.setCancelled(true);
        awaitingHexInput.remove(playerId);

        String message = event.getMessage().trim();

        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(Util.color(configManager.getPrefix() + 
                "&7HEX color input cancelled."));
            return;
        }

        if (!hexPattern.matcher(message).matches()) {
            player.sendMessage(Util.color(configManager.getPrefix() + 
                "&cInvalid HEX format! Please use #RRGGBB format (e.g., #FF5555)"));
            return;
        }

        if (!player.hasPermission("zenutils.chatcolor.hex")) {
            player.sendMessage(Util.color(configManager.getPrefix() + configManager.getMessage("no-permission")));
            return;
        }

        chatColorManager.setPlayerHexColor(player, message);
        player.sendMessage(Util.color(configManager.getPrefix() + 
            "&aHEX color set to: " + message));
    }
}