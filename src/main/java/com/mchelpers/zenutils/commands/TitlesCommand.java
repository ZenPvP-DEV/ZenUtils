package com.mchelpers.zenutils.commands;

import com.mchelpers.zenutils.Util;
import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.managers.ConfigManager;
import com.mchelpers.zenutils.managers.ModuleManager;
import com.mchelpers.zenutils.managers.TitlesManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TitlesCommand implements CommandExecutor {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private final ModuleManager moduleManager;
    private final TitlesManager titlesManager;

    public TitlesCommand(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.moduleManager = plugin.getModuleManager();
        this.titlesManager = plugin.getTitlesManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(configManager.getPrefix() + configManager.getMessage("errors.player-only"));
            return true;
        }

        Player player = (Player) sender;

        // Check if titles module is enabled
        if (!moduleManager.isModuleEnabled("titles")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("module-disabled"));
            return true;
        }

        // Check permission
        if (!player.hasPermission("zenutils.titles.use")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            // Open titles GUI
            plugin.getGUIManager().openTitlesGUI(player);
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.gui-opened"));
            return true;
        }

        if (args.length == 1) {
            String subCommand = args[0].toLowerCase();

            switch (subCommand) {
                case "gui":
                case "menu":
                    plugin.getGUIManager().openTitlesGUI(player);
                    player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.gui-opened"));
                    break;

                case "list":
                    sendTitlesList(player);
                    break;

                case "reset":
                case "clear":
                    titlesManager.removePlayerTitle(player);
                    player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.reset"));
                    break;

                case "help":
                    sendHelpMessage(player);
                    break;

                default:
                    // Try to set the title
                    setPlayerTitle(player, args[0]);
                    break;
            }
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            setPlayerTitle(player, args[1]);
            return true;
        }

        sendHelpMessage(player);
        return true;
    }

    private void setPlayerTitle(Player player, String titleId) {
        if (!titlesManager.isValidTitle(titleId)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.invalid-title"));
            return;
        }

        if (!titlesManager.hasTitlePermission(player, titleId)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.no-permission-title"));
            return;
        }

        titlesManager.setPlayerTitle(player, titleId);
        String titleDisplay = titlesManager.getPlayerTitleDisplay(player);
        String message = configManager.getMessage("titles.set").replace("%title%", titleDisplay);
        player.sendMessage(Util.colorize(configManager.getPrefix() + message));
    }

    private void sendTitlesList(Player player) {
        java.util.List<String> unlockedTitles = titlesManager.getUnlockedTitles(player);
        
        if (unlockedTitles.isEmpty()) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.no-titles-unlocked"));
            return;
        }

        player.sendMessage(configManager.getPrefix() + configManager.getMessage("titles.list-header"));
        
        for (String titleId : unlockedTitles) {
            TitlesManager.TitleInfo titleInfo = titlesManager.getAvailableTitles().get(titleId);
            if (titleInfo != null) {
                String currentTitle = titlesManager.getPlayerTitle(player);
                String prefix = (titleId.equals(currentTitle)) ? "&a✓ " : "&7- ";
                String message = prefix + titleInfo.getDisplay() + " &7(" + titleId + ")";
                player.sendMessage(Util.colorize(configManager.getPrefix() + message));
            }
        }
    }

    private void sendHelpMessage(Player player) {
        java.util.List<String> helpMessages = configManager.getMessageList("titles.help");
        for (String message : helpMessages) {
            player.sendMessage(message);
        }
    }
}