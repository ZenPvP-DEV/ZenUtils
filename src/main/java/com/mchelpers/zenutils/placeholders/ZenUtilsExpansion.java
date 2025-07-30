package com.mchelpers.zenutils.placeholders;

import com.mchelpers.zenutils.ZenUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ZenUtilsExpansion extends PlaceholderExpansion {

    private final ZenUtils plugin;

    public ZenUtilsExpansion(ZenUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "zenutils";
    }

    @Override
    public @NotNull String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        // Player title placeholders
        if (params.equals("player_title")) {
            String title = plugin.getTitlesManager().getPlayerTitleDisplay(player);
            return title != null ? title : "";
        }

        if (params.equals("player_title_id")) {
            String titleId = plugin.getTitlesManager().getPlayerTitle(player);
            return titleId != null ? titleId : "";
        }

        if (params.equals("player_has_title")) {
            return plugin.getTitlesManager().hasPlayerTitle(player) ? "true" : "false";
        }

        // Player tag placeholders
        if (params.equals("player_tag")) {
            String tag = plugin.getTagManager().getPlayerTagDisplay(player);
            return tag != null ? tag : "";
        }

        if (params.equals("player_tag_id")) {
            String tagId = plugin.getTagManager().getPlayerTag(player);
            return tagId != null ? tagId : "";
        }

        if (params.equals("player_has_tag")) {
            return plugin.getTagManager().hasPlayerTag(player) ? "true" : "false";
        }

        // Chat color placeholders
        if (params.equals("player_chat_color")) {
            String color = plugin.getChatColorManager().getPlayerColor(player);
            String hexColor = plugin.getChatColorManager().getPlayerHexColor(player);
            if (hexColor != null) {
                return hexColor;
            }
            return color != null ? color : "";
        }

        if (params.equals("player_has_chat_color")) {
            return plugin.getChatColorManager().hasPlayerColor(player) ? "true" : "false";
        }

        // Module status placeholders
        if (params.startsWith("module_")) {
            String moduleName = params.substring(7); // Remove "module_" prefix
            return plugin.getModuleManager().isModuleEnabled(moduleName) ? "enabled" : "disabled";
        }

        // Statistics placeholders
        if (params.equals("total_titles")) {
            return String.valueOf(plugin.getTitlesManager().getAvailableTitles().size());
        }

        if (params.equals("total_tags")) {
            return String.valueOf(plugin.getTagManager().getAvailableTags().size());
        }

        if (params.equals("total_chat_colors")) {
            return String.valueOf(plugin.getChatColorManager().getAvailableColors().size());
        }

        if (params.equals("unlocked_titles")) {
            return String.valueOf(plugin.getTitlesManager().getUnlockedTitles(player).size());
        }

        if (params.equals("unlocked_tags")) {
            return String.valueOf(plugin.getTagManager().getUnlockedTags(player).size());
        }

        if (params.equals("announcements_running")) {
            return plugin.getAnnouncementManager().isRunning() ? "true" : "false";
        }

        return null; // Placeholder not found
    }
}