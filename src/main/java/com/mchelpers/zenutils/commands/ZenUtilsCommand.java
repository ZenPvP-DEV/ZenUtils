package com.mchelpers.zenutils.commands;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.managers.ConfigManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ZenUtilsCommand implements CommandExecutor, TabCompleter {

    private final ZenUtils plugin;
    private final ConfigManager configManager;

    public ZenUtilsCommand(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("zenutils.admin")) {
            sender.sendMessage(configManager.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                reloadConfig(sender);
                break;
            case "help":
                sendHelpMessage(sender);
                break;
            case "modules":
                sendModulesInfo(sender);
                break;
            case "debug-chat":
                debugChatInfo(sender);
                break;
            case "gradients":
                showGradientExamples(sender);
                break;

            default:
                sendHelpMessage(sender);
                break;
        }

        return true;
    }

    private void reloadConfig(CommandSender sender) {
        try {
            // Use the main plugin reload method which handles everything properly
            plugin.reloadPlugin();
            sender.sendMessage(configManager.getPrefix() + configManager.getMessage("config-reloaded"));
        } catch (Exception e) {
            sender.sendMessage(configManager.getPrefix() + "&cError reloading configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendHelpMessage(CommandSender sender) {
        String authors = String.join(", ", plugin.getDescription().getAuthors());
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', 
            "&8&m────────────────────────────────────────\n" +
            "&6&lZenUtils &7v" + plugin.getDescription().getVersion() + "\n" +
            "&7By " + authors + "\n" +
            "&8&m────────────────────────────────────────\n" +
            "&e/zenutils reload &7- Reload the configuration\n" +
            "&e/zenutils modules &7- Show detailed module status\n" +
            "&e/zenutils debug-chat &7- Debug chat format issues (LPC compatibility)\n" +
            "&e/zenutils gradients &7- Show MiniMessage gradient examples\n" +
            "&e/zenutils explore-molten &7- Explore MoltenGangs structure (Admin only)\n" +
            "&e/zenutils help &7- Show this help message\n" +
            "&e/chatcolor &7- Manage your chat colors\n" +
            "&e/tags &7- Manage your player tags\n" +
            "&e/titles &7- Manage your player titles\n" +
            "&8&m────────────────────────────────────────\n" +
            "&7Modules:\n" +
            "&8• &7Chat: " + getModuleStatus("chat") + "\n" +
            "&8• &7Auto Announcements: " + getModuleStatus("auto-announcements") + "\n" +
            "&8• &7Chat Color: " + getModuleStatus("chat-color") + "\n" +
            "&8• &7Chat Item: " + getModuleStatus("chat-item") + "\n" +
            "&8• &7Tags: " + getModuleStatus("tags") + "\n" +
            "&8• &7Titles: " + getModuleStatus("titles") + "\n" +
            "&8&m────────────────────────────────────────"
        ));
    }

    private void sendModulesInfo(CommandSender sender) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&8&m────────────────────────────────────────\n" +
            "&6&lZenUtils Modules Status\n" +
            "&8&m────────────────────────────────────────\n" +
            "&e&lChat Module: " + getModuleStatus("chat") + "\n" +
            "&7  └ Custom chat formatting with LuckPerms & PlaceholderAPI\n" +
            "&7  └ Hover info and click-to-message features\n" +
            "\n" +
            "&e&lAuto Announcements: " + getModuleStatus("auto-announcements") + "\n" +
            "&7  └ Automated server announcements in chat\n" +
            "&7  └ Configurable intervals and random order\n" +
            "\n" +
            "&e&lChat Color: " + getModuleStatus("chat-color") + "\n" +
            "&7  └ Custom chat colors and gradients for players\n" +
            "&7  └ GUI-based color selection system\n" +
            "\n" +
            "&e&lChat Item: " + getModuleStatus("chat-item") + "\n" +
            "&7  └ Show items, inventory, and ender chest in chat\n" +
            "&7  └ Keywords: [item], [inv], [ender]\n" +
            "\n" +
            "&e&lTags: " + getModuleStatus("tags") + "\n" +
            "&7  └ Custom player tags system\n" +
            "&7  └ Permission-based tag unlocking\n" +
            "\n" +
            "&e&lTitles: " + getModuleStatus("titles") + "\n" +
            "&7  └ Custom player titles system\n" +
            "&7  └ Permission-based title unlocking\n" +
            "&8&m────────────────────────────────────────"
        ));
    }

    private String getModuleStatus(String module) {
        return plugin.getModuleManager().isModuleEnabled(module) ? "&a&lENABLED" : "&c&lDISABLED";
    }

    private void debugChatInfo(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(configManager.getPrefix() + "&cThis command can only be used by players!");
            return;
        }
        
        Player player = (Player) sender;
        plugin.getChatListener().debugChatInfo(player);
    }

    private void showGradientExamples(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return;
        }
        
        Player player = (Player) sender;
        
        // Import the MiniMessageHandler utility
        String[] examples = com.mchelpers.zenutils.utils.MiniMessageHandler.getGradientExamples();
        
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', 
            "&8&m────────────────────────────────────────\n" +
            "&6&lMiniMessage Gradient Examples\n" +
            "&8&m────────────────────────────────────────\n" +
            "&7Use these syntaxes in your chatcolor.yml:\n"
        ));
        
        // Show each example with both the syntax and the result
        for (int i = 0; i < examples.length; i++) {
            String example = examples[i];
            String processed = plugin.getChatColorManager().getMiniMessageHandler().parseMiniMessage(example);
            
            player.sendMessage(ChatColor.GRAY + "" + (i + 1) + ". " + ChatColor.YELLOW + "Syntax:");
            player.sendMessage(ChatColor.WHITE + "   " + example);
            player.sendMessage(ChatColor.GRAY + "   Result: " + processed);
            player.sendMessage("");
        }
        
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', 
            "&7To use these in your config:\n" +
            "&e1. &7Edit chatcolor.yml\n" +
            "&e2. &7Add 'minimessage: \"<gradient:...>\"' to any gradient\n" +
            "&e3. &7Use /zenutils reload\n" +
            "&8&m────────────────────────────────────────"
        ));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("zenutils.admin")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("reload", "help", "modules", "debug-chat", "gradients");
        }

        return new ArrayList<>();
    }
}