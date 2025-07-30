package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class GUIManager {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private final Map<UUID, Integer> playerPages;
    private final Map<UUID, String> playerGUIType;

    public GUIManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.playerPages = new HashMap<>();
        this.playerGUIType = new HashMap<>();
    }

    public void openChatColorGUI(Player player) {
        openChatColorGUI(player, 0);
    }

    public void openChatColorGUI(Player player, int page) {
        ChatColorManager chatColorManager = plugin.getChatColorManager();
        if (chatColorManager == null) {
            player.sendMessage(ChatColor.RED + "Chat color system is not available!");
            return;
        }

        playerPages.put(player.getUniqueId(), page);
        playerGUIType.put(player.getUniqueId(), "chatcolor");

        String title = configManager.getChatColorGUITitle();
        int size = configManager.getChatColorGUISize();
        boolean paginationEnabled = configManager.isChatColorPaginationEnabled();
        
        String guiTitle = ChatColor.translateAlternateColorCodes('&', title);
        if (paginationEnabled) {
            guiTitle += " (Page " + (page + 1) + ")";
        }
        
        Inventory gui = Bukkit.createInventory(null, size, guiTitle);

        // Add reset item at configured slot
        int resetSlot = configManager.getChatColorResetSlot();
        if (resetSlot >= 0 && resetSlot < size) {
            ItemStack resetItem = createResetItem();
            gui.setItem(resetSlot, resetItem);
        }

        // Add hex color item at configured slot
        int hexSlot = configManager.getChatColorHexSlot();
        if (hexSlot >= 0 && hexSlot < size) {
            ItemStack hexItem = createHexItem();
            gui.setItem(hexSlot, hexItem);
        }

        // Get separator slots and add separators
        List<Integer> separatorSlots = configManager.getChatColorSeparatorSlots();
        Set<Integer> separatorSlotSet = new HashSet<>(separatorSlots);
        
        ItemStack separator = createSeparator();
        for (Integer slot : separatorSlots) {
            if (slot >= 0 && slot < size) {
                gui.setItem(slot, separator);
            }
        }

        // Collect all available colors and gradients with their slots
        List<SlotItem> allItems = new ArrayList<>();
        
        // Add regular colors
        Map<String, ChatColorManager.ColorInfo> colors = chatColorManager.getAvailableColorInfos();
        for (Map.Entry<String, ChatColorManager.ColorInfo> entry : colors.entrySet()) {
            ChatColorManager.ColorInfo colorInfo = entry.getValue();
            ItemStack item = createColorItem(entry.getKey(), colorInfo, player, chatColorManager);
            allItems.add(new SlotItem(colorInfo.getSlot(), item, entry.getKey(), "color"));
        }

        // Add gradient colors
        Map<String, ChatColorManager.GradientInfo> gradients = chatColorManager.getAvailableGradientInfos();
        for (Map.Entry<String, ChatColorManager.GradientInfo> entry : gradients.entrySet()) {
            ChatColorManager.GradientInfo gradientInfo = entry.getValue();
            ItemStack item = createGradientItem(entry.getKey(), gradientInfo, player, chatColorManager);
            allItems.add(new SlotItem(gradientInfo.getSlot(), item, entry.getKey(), "gradient"));
        }

        if (paginationEnabled) {
            // Sort items by slot for pagination
            allItems.sort(Comparator.comparingInt(SlotItem::getSlot));
            
            // Calculate pagination - account for reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            reservedSlots.add(hexSlot);
            reservedSlots.add(configManager.getChatColorPreviousPageSlot());
            reservedSlots.add(configManager.getChatColorNextPageSlot());
            reservedSlots.add(configManager.getChatColorPageInfoSlot());
            
            // Calculate available slots for items
            List<Integer> availableSlots = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (!reservedSlots.contains(i)) {
                    availableSlots.add(i);
                }
            }
            
            int itemsPerPage = availableSlots.size();
            int totalPages = (int) Math.ceil((double) allItems.size() / itemsPerPage);
            
            // Ensure page is within bounds
            if (page >= totalPages) {
                page = Math.max(0, totalPages - 1);
                playerPages.put(player.getUniqueId(), page);
            }
            
            int startIndex = page * itemsPerPage;
            int endIndex = Math.min(startIndex + itemsPerPage, allItems.size());

            // Add items for current page using available slots
            for (int i = startIndex; i < endIndex; i++) {
                SlotItem slotItem = allItems.get(i);
                int slotIndex = i - startIndex;
                if (slotIndex < availableSlots.size()) {
                    int targetSlot = availableSlots.get(slotIndex);
                    gui.setItem(targetSlot, slotItem.getItem());
                }
            }

            // Add navigation items at configured slots
            addChatColorNavigationItems(gui, page, totalPages, size);
        } else {
            // Use specific slots for each item - only place items in non-reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            reservedSlots.add(hexSlot);
            
            for (SlotItem slotItem : allItems) {
                int slot = slotItem.getSlot();
                if (slot >= 0 && slot < size && !reservedSlots.contains(slot) && gui.getItem(slot) == null) {
                    gui.setItem(slot, slotItem.getItem());
                }
            }
        }

        player.openInventory(gui);
    }

    public void openTagsGUI(Player player) {
        openTagsGUI(player, 0);
    }

    public void openTagsGUI(Player player, int page) {
        TagManager tagManager = plugin.getTagManager();
        if (tagManager == null) {
            player.sendMessage(ChatColor.RED + "Tags system is not available!");
            return;
        }

        playerPages.put(player.getUniqueId(), page);
        playerGUIType.put(player.getUniqueId(), "tags");

        String title = tagManager.getTagsGUITitle();
        int size = tagManager.getTagsGUISize();
        boolean paginationEnabled = tagManager.isTagsPaginationEnabled();
        
        String guiTitle = ChatColor.translateAlternateColorCodes('&', title);
        if (paginationEnabled) {
            guiTitle += " (Page " + (page + 1) + ")";
        }
        
        Inventory gui = Bukkit.createInventory(null, size, guiTitle);

        // Add reset item at configured slot
        int resetSlot = tagManager.getTagsRemoveSlot();
        if (resetSlot >= 0 && resetSlot < size) {
            ItemStack resetItem = createTagResetItem(tagManager);
            gui.setItem(resetSlot, resetItem);
        }

        // Get separator slots and add separators
        List<Integer> separatorSlots = tagManager.getTagsSeparatorSlots();
        Set<Integer> separatorSlotSet = new HashSet<>(separatorSlots);
        
        ItemStack separator = createTagSeparator(tagManager);
        for (Integer slot : separatorSlots) {
            if (slot >= 0 && slot < size) {
                gui.setItem(slot, separator);
            }
        }

        // Collect all available tags with their slots
        List<SlotItem> allItems = new ArrayList<>();
        Map<String, TagManager.TagInfo> tags = tagManager.getAvailableTags();
        for (Map.Entry<String, TagManager.TagInfo> entry : tags.entrySet()) {
            String tagId = entry.getKey();
            TagManager.TagInfo tagInfo = entry.getValue();
            ItemStack item = createTagItem(tagId, tagInfo, player, tagManager);
            allItems.add(new SlotItem(tagInfo.getSlot(), item, tagId, "tag"));
        }

        if (paginationEnabled) {
            // Sort items by slot for pagination
            allItems.sort(Comparator.comparingInt(SlotItem::getSlot));
            
            // Calculate pagination - account for reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            reservedSlots.add(tagManager.getTagsPreviousPageSlot());
            reservedSlots.add(tagManager.getTagsNextPageSlot());
            reservedSlots.add(tagManager.getTagsPageInfoSlot());
            
            // Calculate available slots for items
            List<Integer> availableSlots = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (!reservedSlots.contains(i)) {
                    availableSlots.add(i);
                }
            }
            
            int itemsPerPage = availableSlots.size();
            int totalPages = (int) Math.ceil((double) allItems.size() / itemsPerPage);
            
            // Ensure page is within bounds
            if (page >= totalPages) {
                page = Math.max(0, totalPages - 1);
                playerPages.put(player.getUniqueId(), page);
            }
            
            int startIndex = page * itemsPerPage;
            int endIndex = Math.min(startIndex + itemsPerPage, allItems.size());

            // Add items for current page using available slots
            for (int i = startIndex; i < endIndex; i++) {
                SlotItem slotItem = allItems.get(i);
                int slotIndex = i - startIndex;
                if (slotIndex < availableSlots.size()) {
                    int targetSlot = availableSlots.get(slotIndex);
                    gui.setItem(targetSlot, slotItem.getItem());
                }
            }

            // Add navigation items at configured slots
            addTagsNavigationItems(gui, page, totalPages, size, tagManager);
        } else {
            // Use specific slots for each item - only place items in non-reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            
            for (SlotItem slotItem : allItems) {
                int slot = slotItem.getSlot();
                if (slot >= 0 && slot < size && !reservedSlots.contains(slot) && gui.getItem(slot) == null) {
                    gui.setItem(slot, slotItem.getItem());
                }
            }
        }

        player.openInventory(gui);
    }

    public void openTitlesGUI(Player player) {
        openTitlesGUI(player, 0);
    }

    public void openTitlesGUI(Player player, int page) {
        TitlesManager titlesManager = plugin.getTitlesManager();
        if (titlesManager == null) {
            player.sendMessage(ChatColor.RED + "Titles system is not available!");
            return;
        }

        playerPages.put(player.getUniqueId(), page);
        playerGUIType.put(player.getUniqueId(), "titles");

        String title = titlesManager.getTitlesGUITitle();
        int size = titlesManager.getTitlesGUISize();
        boolean paginationEnabled = titlesManager.isTitlesPaginationEnabled();
        
        String guiTitle = ChatColor.translateAlternateColorCodes('&', title);
        if (paginationEnabled) {
            guiTitle += " (Page " + (page + 1) + ")";
        }
        
        Inventory gui = Bukkit.createInventory(null, size, guiTitle);

        // Add reset item at configured slot
        int resetSlot = titlesManager.getTitlesRemoveSlot();
        if (resetSlot >= 0 && resetSlot < size) {
            ItemStack resetItem = createTitleResetItem(titlesManager);
            gui.setItem(resetSlot, resetItem);
        }

        // Get separator slots and add separators
        List<Integer> separatorSlots = titlesManager.getTitlesSeparatorSlots();
        Set<Integer> separatorSlotSet = new HashSet<>(separatorSlots);
        
        ItemStack separator = createTitleSeparator(titlesManager);
        for (Integer slot : separatorSlots) {
            if (slot >= 0 && slot < size) {
                gui.setItem(slot, separator);
            }
        }

        // Collect all available titles with their slots
        List<SlotItem> allItems = new ArrayList<>();
        Map<String, TitlesManager.TitleInfo> titles = titlesManager.getAvailableTitles();
        for (Map.Entry<String, TitlesManager.TitleInfo> entry : titles.entrySet()) {
            String titleId = entry.getKey();
            TitlesManager.TitleInfo titleInfo = entry.getValue();
            ItemStack item = createTitleItem(titleId, titleInfo, player, titlesManager);
            allItems.add(new SlotItem(titleInfo.getSlot(), item, titleId, "title"));
        }

        if (paginationEnabled) {
            // Sort items by slot for pagination
            allItems.sort(Comparator.comparingInt(SlotItem::getSlot));
            
            // Calculate pagination - account for reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            reservedSlots.add(titlesManager.getTitlesPreviousPageSlot());
            reservedSlots.add(titlesManager.getTitlesNextPageSlot());
            reservedSlots.add(titlesManager.getTitlesPageInfoSlot());
            
            // Calculate available slots for items
            List<Integer> availableSlots = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (!reservedSlots.contains(i)) {
                    availableSlots.add(i);
                }
            }
            
            int itemsPerPage = availableSlots.size();
            int totalPages = (int) Math.ceil((double) allItems.size() / itemsPerPage);
            
            // Ensure page is within bounds
            if (page >= totalPages) {
                page = Math.max(0, totalPages - 1);
                playerPages.put(player.getUniqueId(), page);
            }
            
            int startIndex = page * itemsPerPage;
            int endIndex = Math.min(startIndex + itemsPerPage, allItems.size());

            // Add items for current page using available slots
            for (int i = startIndex; i < endIndex; i++) {
                SlotItem slotItem = allItems.get(i);
                int slotIndex = i - startIndex;
                if (slotIndex < availableSlots.size()) {
                    int targetSlot = availableSlots.get(slotIndex);
                    gui.setItem(targetSlot, slotItem.getItem());
                }
            }

            // Add navigation items at configured slots
            addTitlesNavigationItems(gui, page, totalPages, size, titlesManager);
        } else {
            // Use specific slots for each item - only place items in non-reserved slots
            Set<Integer> reservedSlots = new HashSet<>(separatorSlotSet);
            reservedSlots.add(resetSlot);
            
            for (SlotItem slotItem : allItems) {
                int slot = slotItem.getSlot();
                if (slot >= 0 && slot < size && !reservedSlots.contains(slot) && gui.getItem(slot) == null) {
                    gui.setItem(slot, slotItem.getItem());
                }
            }
        }

        player.openInventory(gui);
    }

    public void handleNextPage(Player player) {
        String guiType = playerGUIType.get(player.getUniqueId());
        int currentPage = playerPages.getOrDefault(player.getUniqueId(), 0);
        
        if (guiType != null) {
            switch (guiType) {
                case "chatcolor":
                    openChatColorGUI(player, currentPage + 1);
                    break;
                case "tags":
                    openTagsGUI(player, currentPage + 1);
                    break;
                case "titles":
                    openTitlesGUI(player, currentPage + 1);
                    break;
            }
        }
    }

    public void handlePreviousPage(Player player) {
        String guiType = playerGUIType.get(player.getUniqueId());
        int currentPage = playerPages.getOrDefault(player.getUniqueId(), 0);
        
        if (guiType != null && currentPage > 0) {
            switch (guiType) {
                case "chatcolor":
                    openChatColorGUI(player, currentPage - 1);
                    break;
                case "tags":
                    openTagsGUI(player, currentPage - 1);
                    break;
                case "titles":
                    openTitlesGUI(player, currentPage - 1);
                    break;
            }
        }
    }

    private void addChatColorNavigationItems(Inventory gui, int currentPage, int totalPages, int size) {
        int previousSlot = configManager.getChatColorPreviousPageSlot();
        int nextSlot = configManager.getChatColorNextPageSlot();
        int pageInfoSlot = configManager.getChatColorPageInfoSlot();
        
        // Previous page item
        if (currentPage > 0 && previousSlot >= 0 && previousSlot < size) {
            ItemStack previousItem = createNavigationItem(Material.ARROW, "&7« Previous Page", Arrays.asList("&7Click to go to page " + currentPage));
            gui.setItem(previousSlot, previousItem);
        }

        // Next page item
        if (currentPage < totalPages - 1 && nextSlot >= 0 && nextSlot < size) {
            ItemStack nextItem = createNavigationItem(Material.ARROW, "&7Next Page »", Arrays.asList("&7Click to go to page " + (currentPage + 2)));
            gui.setItem(nextSlot, nextItem);
        }

        // Page info item
        if (pageInfoSlot >= 0 && pageInfoSlot < size) {
            ItemStack pageInfo = createNavigationItem(Material.PAPER, "&6Page " + (currentPage + 1) + " of " + totalPages, Arrays.asList("&7You are viewing page " + (currentPage + 1)));
            gui.setItem(pageInfoSlot, pageInfo);
        }
    }

    private void addTagsNavigationItems(Inventory gui, int currentPage, int totalPages, int size, TagManager tagManager) {
        int previousSlot = tagManager.getTagsPreviousPageSlot();
        int nextSlot = tagManager.getTagsNextPageSlot();
        int pageInfoSlot = tagManager.getTagsPageInfoSlot();
        
        // Previous page item
        if (currentPage > 0 && previousSlot >= 0 && previousSlot < size) {
            ItemStack previousItem = createNavigationItem(Material.ARROW, "&7« Previous Page", Arrays.asList("&7Click to go to page " + currentPage));
            gui.setItem(previousSlot, previousItem);
        }

        // Next page item
        if (currentPage < totalPages - 1 && nextSlot >= 0 && nextSlot < size) {
            ItemStack nextItem = createNavigationItem(Material.ARROW, "&7Next Page »", Arrays.asList("&7Click to go to page " + (currentPage + 2)));
            gui.setItem(nextSlot, nextItem);
        }

        // Page info item
        if (pageInfoSlot >= 0 && pageInfoSlot < size) {
            ItemStack pageInfo = createNavigationItem(Material.PAPER, "&6Page " + (currentPage + 1) + " of " + totalPages, Arrays.asList("&7You are viewing page " + (currentPage + 1)));
            gui.setItem(pageInfoSlot, pageInfo);
        }
    }

    private void addTitlesNavigationItems(Inventory gui, int currentPage, int totalPages, int size, TitlesManager titlesManager) {
        int previousSlot = titlesManager.getTitlesPreviousPageSlot();
        int nextSlot = titlesManager.getTitlesNextPageSlot();
        int pageInfoSlot = titlesManager.getTitlesPageInfoSlot();
        
        // Previous page item
        if (currentPage > 0 && previousSlot >= 0 && previousSlot < size) {
            ItemStack previousItem = createNavigationItem(Material.ARROW, "&7« Previous Page", Arrays.asList("&7Click to go to page " + currentPage));
            gui.setItem(previousSlot, previousItem);
        }

        // Next page item
        if (currentPage < totalPages - 1 && nextSlot >= 0 && nextSlot < size) {
            ItemStack nextItem = createNavigationItem(Material.ARROW, "&7Next Page »", Arrays.asList("&7Click to go to page " + (currentPage + 2)));
            gui.setItem(nextSlot, nextItem);
        }

        // Page info item
        if (pageInfoSlot >= 0 && pageInfoSlot < size) {
            ItemStack pageInfo = createNavigationItem(Material.PAPER, "&6Page " + (currentPage + 1) + " of " + totalPages, Arrays.asList("&7You are viewing page " + (currentPage + 1)));
            gui.setItem(pageInfoSlot, pageInfo);
        }
    }

    private ItemStack createNavigationItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
            
            List<String> formattedLore = new ArrayList<>();
            for (String line : lore) {
                formattedLore.add(ChatColor.translateAlternateColorCodes('&', line));
            }
            meta.setLore(formattedLore);
            
            item.setItemMeta(meta);
        }
        
        return item;
    }

    private ItemStack createResetItem() {
        String materialName = configManager.getChatColorResetMaterial();
        Material material = getMaterialFromString(materialName);
        String name = configManager.getChatColorResetName();
        List<String> lore = configManager.getChatColorResetLore();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createHexItem() {
        String materialName = configManager.getChatColorHexMaterial();
        Material material = getMaterialFromString(materialName);
        String name = configManager.getChatColorHexName();
        List<String> lore = configManager.getChatColorHexLore();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createSeparator() {
        String materialName = configManager.getChatColorSeparatorMaterial();
        Material material = getMaterialFromString(materialName);
        String name = configManager.getChatColorSeparatorName();
        List<String> lore = new ArrayList<>();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTagResetItem(TagManager tagManager) {
        String materialName = tagManager.getTagsRemoveMaterial();
        Material material = getMaterialFromString(materialName);
        String name = tagManager.getTagsRemoveName();
        List<String> lore = tagManager.getTagsRemoveLore();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTagSeparator(TagManager tagManager) {
        String materialName = tagManager.getTagsSeparatorMaterial();
        Material material = getMaterialFromString(materialName);
        String name = tagManager.getTagsSeparatorName();
        List<String> lore = new ArrayList<>();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTitleResetItem(TitlesManager titlesManager) {
        String materialName = titlesManager.getTitlesRemoveMaterial();
        Material material = getMaterialFromString(materialName);
        String name = titlesManager.getTitlesRemoveName();
        List<String> lore = titlesManager.getTitlesRemoveLore();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTitleSeparator(TitlesManager titlesManager) {
        String materialName = titlesManager.getTitlesSeparatorMaterial();
        Material material = getMaterialFromString(materialName);
        String name = titlesManager.getTitlesSeparatorName();
        List<String> lore = new ArrayList<>();

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTagItem(String tagId, TagManager.TagInfo tagInfo, Player player, TagManager tagManager) {
        Material material = getMaterialFromString(tagInfo.getMaterial());
        String name = ChatColor.translateAlternateColorCodes('&', tagInfo.getName());
        List<String> lore = new ArrayList<>();
        
        // Check if player has permission for this tag
        boolean hasPermission = tagManager.hasTagPermission(player, tagId);
        
        if (hasPermission) {
            // Player has access - show normal lore
            for (String loreLine : tagInfo.getLore()) {
                lore.add(ChatColor.translateAlternateColorCodes('&', loreLine));
            }
            
            String currentTag = tagManager.getPlayerTag(player);
            if (tagId.equals(currentTag)) {
                lore.add("");
                lore.add(ChatColor.translateAlternateColorCodes('&', "&a&l✓ Currently Selected"));
            }
        } else {
            // Player doesn't have access - use configurable locked lore
            lore.addAll(tagManager.getTagsLockedLore(tagInfo.getPermission()));
        }

        return createMenuItem(material, name, lore);
    }

    private ItemStack createTitleItem(String titleId, TitlesManager.TitleInfo titleInfo, Player player, TitlesManager titlesManager) {
        Material material = getMaterialFromString(titleInfo.getMaterial());
        String name = ChatColor.translateAlternateColorCodes('&', titleInfo.getName());
        List<String> lore = new ArrayList<>();
        
        // Check if player has permission for this title
        boolean hasPermission = titlesManager.hasTitlePermission(player, titleId);
        
        if (hasPermission) {
            // Player has access - show normal lore
            for (String loreLine : titleInfo.getLore()) {
                lore.add(ChatColor.translateAlternateColorCodes('&', loreLine));
            }
            
            String currentTitle = titlesManager.getPlayerTitle(player);
            if (titleId.equals(currentTitle)) {
                lore.add("");
                lore.add(ChatColor.translateAlternateColorCodes('&', "&a&l✓ Currently Selected"));
            }
        } else {
            // Player doesn't have access - use configurable locked lore
            lore.addAll(titlesManager.getTitlesLockedLore(titleInfo.getPermission()));
        }

        return createMenuItem(material, name, lore);
    }

    private ItemStack createColorItem(String colorName, ChatColorManager.ColorInfo colorInfo, Player player, ChatColorManager chatColorManager) {
        Material material = getMaterialFromString(colorInfo.getMaterial());
        String name = ChatColor.translateAlternateColorCodes('&', colorInfo.getName());
        List<String> lore = new ArrayList<>();
        
        // Check if player has permission for this color
        boolean hasPermission = chatColorManager.hasColorPermission(player, colorName);
        
        if (hasPermission) {
            // Player has access - show normal lore
            for (String loreLine : colorInfo.getLore()) {
                lore.add(ChatColor.translateAlternateColorCodes('&', loreLine));
            }
            
            String currentColor = chatColorManager.getPlayerColor(player);
            if (colorName.equals(currentColor)) {
                lore.add("");
                lore.add(ChatColor.translateAlternateColorCodes('&', "&a&l✓ Currently Selected"));
            }
        } else {
            // Player doesn't have access - show custom locked lore
            lore.add(ChatColor.translateAlternateColorCodes('&', "&c&l✗ LOCKED"));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7You don't have permission"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7to use this color!"));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7Required Permission:"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&f" + colorInfo.getPermission()));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7Contact an administrator"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7to unlock this color."));
        }

        return createMenuItem(material, name, lore);
    }

    private ItemStack createGradientItem(String gradientName, ChatColorManager.GradientInfo gradientInfo, Player player, ChatColorManager chatColorManager) {
        Material material = getMaterialFromString(gradientInfo.getMaterial());
        
        // Apply gradient effect to the item name using the ChatColorManager
        String rawName = gradientInfo.getName();
        String name = chatColorManager.translateColors(rawName);
        
        List<String> lore = new ArrayList<>();
        
        // Check if player has permission for this gradient
        boolean hasPermission = chatColorManager.hasColorPermission(player, gradientName);
        
        if (hasPermission) {
            // Player has access - show normal lore with gradient formatting
            for (String loreLine : gradientInfo.getLore()) {
                // Check if the lore line contains gradient colors or special formatting
                String formattedLore = chatColorManager.translateColors(loreLine);
                lore.add(formattedLore);
            }
            
            String currentColor = chatColorManager.getPlayerColor(player);
            if (gradientName.equals(currentColor)) {
                lore.add("");
                lore.add(ChatColor.translateAlternateColorCodes('&', "&a&l✓ Currently Selected"));
            }
        } else {
            // Player doesn't have access - show custom locked lore
            lore.add(ChatColor.translateAlternateColorCodes('&', "&c&l✗ LOCKED"));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7You don't have permission"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7to use this gradient!"));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7Required Permission:"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&f" + gradientInfo.getPermission()));
            lore.add("");
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7Contact an administrator"));
            lore.add(ChatColor.translateAlternateColorCodes('&', "&7to unlock this gradient."));
        }

        return createMenuItem(material, name, lore);
    }

    private ItemStack createMenuItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            if (name != null && !name.equals(" ")) {
                meta.setDisplayName(name);
            }
            
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            
            item.setItemMeta(meta);
        }
        
        return item;
    }

    private Material getMaterialFromString(String materialName) {
        try {
            return Material.valueOf(materialName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid material name in config: " + materialName + ". Using WHITE_WOOL as fallback.");
            return Material.WHITE_WOOL;
        }
    }

    public void clearPlayerData(Player player) {
        playerPages.remove(player.getUniqueId());
        playerGUIType.remove(player.getUniqueId());
    }

    // Helper class to store slot and item information
    private static class SlotItem {
        private final int slot;
        private final ItemStack item;
        private final String id;
        private final String type;

        public SlotItem(int slot, ItemStack item, String id, String type) {
            this.slot = slot;
            this.item = item;
            this.id = id;
            this.type = type;
        }

        public int getSlot() { return slot; }
        public ItemStack getItem() { return item; }
        public String getId() { return id; }
        public String getType() { return type; }
    }
}