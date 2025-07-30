package com.mchelpers.zenutils.managers;

import com.mchelpers.zenutils.ZenUtils;
import me.clip.placeholderapi.PlaceholderAPI;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AnnouncementManager {

    private final ZenUtils plugin;
    private BukkitTask announcementTask;
    private int currentIndex = 0;
    private List<List<String>> allAnnouncements;
    private final Pattern maskedLinkPattern = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
    private final Pattern urlPattern = Pattern.compile("(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)");

    public AnnouncementManager(ZenUtils plugin) {
        this.plugin = plugin;
        this.allAnnouncements = new ArrayList<>();
    }

    public void start() {
        if (announcementTask != null) {
            stop();
        }

        loadAnnouncements();
        if (allAnnouncements.isEmpty()) {
            return;
        }

        int interval = plugin.getConfigManager().getAnnouncementInterval();
        boolean random = plugin.getConfigManager().isAnnouncementRandom();

        if (random) {
            Collections.shuffle(allAnnouncements);
        }

        announcementTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (allAnnouncements.isEmpty()) {
                    return;
                }

                List<String> announcementGroup = allAnnouncements.get(currentIndex);
                
                // Process each line in the announcement group
                for (String message : announcementGroup) {
                    if (message.trim().isEmpty()) {
                        // Send empty line
                        Bukkit.broadcastMessage(" ");
                        continue;
                    }
                    
                    // Apply PlaceholderAPI if available
                    if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                        message = PlaceholderAPI.setPlaceholders(null, message);
                    }
                    
                    // Translate color codes
                    message = ChatColor.translateAlternateColorCodes('&', message);
                    
                    // Check if message contains masked links or regular URLs
                    if (maskedLinkPattern.matcher(message).find() || urlPattern.matcher(message).find()) {
                        broadcastClickableMessage(message);
                    } else {
                        // Broadcast regular message
                        Bukkit.broadcastMessage(message);
                    }
                }

                // Move to next announcement group
                currentIndex++;
                if (currentIndex >= allAnnouncements.size()) {
                    currentIndex = 0;
                    if (random) {
                        Collections.shuffle(allAnnouncements);
                    }
                }
            }
        }.runTaskTimer(plugin, interval * 20L, interval * 20L);
    }

    private void loadAnnouncements() {
        allAnnouncements.clear();
        
        // Try to load new format first (multi-line announcements)
        ConfigurationSection messagesSection = plugin.getConfigManager().getAnnouncementsConfig().getConfigurationSection("messages");
        if (messagesSection != null) {
            for (String key : messagesSection.getKeys(false)) {
                List<String> announcementLines = messagesSection.getStringList(key);
                if (!announcementLines.isEmpty()) {
                    allAnnouncements.add(announcementLines);
                }
            }
        }
        
        // Fallback to old format if new format is empty
        if (allAnnouncements.isEmpty()) {
            List<String> simpleMessages = plugin.getConfigManager().getAnnouncements();
            for (String message : simpleMessages) {
                List<String> singleLineAnnouncement = new ArrayList<>();
                singleLineAnnouncement.add(message);
                allAnnouncements.add(singleLineAnnouncement);
            }
        }
        
        // Also try simple_messages if available
        List<String> simpleMessages = plugin.getConfigManager().getAnnouncementsConfig().getStringList("simple_messages");
        for (String message : simpleMessages) {
            List<String> singleLineAnnouncement = new ArrayList<>();
            singleLineAnnouncement.add(message);
            allAnnouncements.add(singleLineAnnouncement);
        }
    }

    private void broadcastClickableMessage(String message) {
        List<TextComponent> components = new ArrayList<>();
        
        // First, handle masked links [display](url)
        Matcher maskedMatcher = maskedLinkPattern.matcher(message);
        int lastEnd = 0;

        while (maskedMatcher.find()) {
            // Add text before masked link
            if (maskedMatcher.start() > lastEnd) {
                String beforeLink = message.substring(lastEnd, maskedMatcher.start());
                // Process any regular URLs in this text
                processRegularUrls(beforeLink, components);
            }

            // Add masked clickable link
            String displayText = maskedMatcher.group(1);
            String url = maskedMatcher.group(2);
            
            TextComponent linkComponent = new TextComponent(displayText);
            linkComponent.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
            linkComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                TextComponent.fromLegacyText("§7Click to open: §b" + url)));
            linkComponent.setColor(net.md_5.bungee.api.ChatColor.AQUA);
            linkComponent.setUnderlined(true);
            components.add(linkComponent);

            lastEnd = maskedMatcher.end();
        }

        // Add remaining text after last masked link
        if (lastEnd < message.length()) {
            String afterLinks = message.substring(lastEnd);
            processRegularUrls(afterLinks, components);
        }

        // If no masked links were found, process the entire message for regular URLs
        if (lastEnd == 0) {
            processRegularUrls(message, components);
        }

        // Create main component
        TextComponent mainComponent = new TextComponent("");
        for (TextComponent component : components) {
            mainComponent.addExtra(component);
        }

        // Broadcast to all players
        Bukkit.getOnlinePlayers().forEach(player -> player.spigot().sendMessage(mainComponent));
        
        // Send to console (without click functionality)
        Bukkit.getConsoleSender().sendMessage(ChatColor.stripColor(mainComponent.toLegacyText()));
    }

    private void processRegularUrls(String text, List<TextComponent> components) {
        Matcher urlMatcher = urlPattern.matcher(text);
        int lastEnd = 0;

        while (urlMatcher.find()) {
            // Add text before URL
            if (urlMatcher.start() > lastEnd) {
                String beforeUrl = text.substring(lastEnd, urlMatcher.start());
                components.add(new TextComponent(beforeUrl));
            }

            // Add clickable URL
            String url = urlMatcher.group(1);
            TextComponent urlComponent = new TextComponent(url);
            urlComponent.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
            urlComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                TextComponent.fromLegacyText("§7Click to open: §b" + url)));
            urlComponent.setColor(net.md_5.bungee.api.ChatColor.AQUA);
            urlComponent.setUnderlined(true);
            components.add(urlComponent);

            lastEnd = urlMatcher.end();
        }

        // Add remaining text after last URL
        if (lastEnd < text.length()) {
            String afterUrl = text.substring(lastEnd);
            components.add(new TextComponent(afterUrl));
        }

        // If no URLs were found, add the entire text as a regular component
        if (lastEnd == 0 && !text.isEmpty()) {
            components.add(new TextComponent(text));
        }
    }

    public void stop() {
        if (announcementTask != null) {
            announcementTask.cancel();
            announcementTask = null;
        }
        currentIndex = 0;
    }

    public boolean isRunning() {
        return announcementTask != null && !announcementTask.isCancelled();
    }
}