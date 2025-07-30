package com.mchelpers.zenutils.commands;

import com.mchelpers.zenutils.Util;
import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.managers.ConfigManager;
import com.mchelpers.zenutils.managers.ModuleManager;
import com.mchelpers.zenutils.managers.TagManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TagsCommand implements CommandExecutor {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private final ModuleManager moduleManager;
    private final TagManager tagManager;

    public TagsCommand(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.moduleManager = plugin.getModuleManager();
        this.tagManager = plugin.getTagManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(configManager.getPrefix() + configManager.getMessage("errors.player-only"));
            return true;
        }

        Player player = (Player) sender;

        // Check if tags module is enabled
        if (!moduleManager.isModuleEnabled("tags")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("module-disabled"));
            return true;
        }

        // Check permission
        if (!player.hasPermission("zenutils.tags.use")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            // Open tags GUI
            plugin.getGUIManager().openTagsGUI(player);
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.gui-opened"));
            return true;
        }

        if (args.length == 1) {
            String subCommand = args[0].toLowerCase();

            switch (subCommand) {
                case "gui":
                case "menu":
                    plugin.getGUIManager().openTagsGUI(player);
                    player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.gui-opened"));
                    break;

                case "list":
                    sendTagsList(player);
                    break;

                case "reset":
                case "clear":
                    tagManager.removePlayerTag(player);
                    player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.reset"));
                    break;

                case "help":
                    sendHelpMessage(player);
                    break;

                default:
                    // Try to set the tag
                    setPlayerTag(player, args[0]);
                    break;
            }
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            setPlayerTag(player, args[1]);
            return true;
        }

        sendHelpMessage(player);
        return true;
    }

    private void setPlayerTag(Player player, String tagId) {
        if (!tagManager.isValidTag(tagId)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.invalid-tag"));
            return;
        }

        if (!tagManager.hasTagPermission(player, tagId)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.no-permission-tag"));
            return;
        }

        tagManager.setPlayerTag(player, tagId);
        String tagDisplay = tagManager.getPlayerTagDisplay(player);
        String message = configManager.getMessage("tags.set").replace("%tag%", tagDisplay);
        player.sendMessage(Util.colorize(configManager.getPrefix() + message));
    }

    private void sendTagsList(Player player) {
        java.util.List<String> unlockedTags = tagManager.getUnlockedTags(player);
        
        if (unlockedTags.isEmpty()) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.no-tags-unlocked"));
            return;
        }

        player.sendMessage(configManager.getPrefix() + configManager.getMessage("tags.list-header"));
        
        for (String tagId : unlockedTags) {
            TagManager.TagInfo tagInfo = tagManager.getAvailableTags().get(tagId);
            if (tagInfo != null) {
                String currentTag = tagManager.getPlayerTag(player);
                String prefix = (tagId.equals(currentTag)) ? "&a✓ " : "&7- ";
                String message = prefix + tagInfo.getDisplay() + " &7(" + tagId + ")";
                player.sendMessage(configManager.getPrefix() + Util.colorize(message));
            }
        }
    }

    private void sendHelpMessage(Player player) {
        java.util.List<String> helpMessages = configManager.getMessageList("tags.help");
        for (String message : helpMessages) {
            player.sendMessage(message);
        }
    }
}