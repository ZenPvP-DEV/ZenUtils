package com.mchelpers.zenutils.commands;

import com.mchelpers.zenutils.ZenUtils;
import com.mchelpers.zenutils.managers.ChatColorManager;
import com.mchelpers.zenutils.managers.ConfigManager;
import com.mchelpers.zenutils.managers.GUIManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class ChatColorCommand implements CommandExecutor, TabCompleter {

    private final ZenUtils plugin;
    private final ConfigManager configManager;
    private final ChatColorManager chatColorManager;
    private final GUIManager guiManager;

    public ChatColorCommand(ZenUtils plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.chatColorManager = plugin.getChatColorManager();
        this.guiManager = plugin.getGUIManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        if (!plugin.getModuleManager().isModuleEnabled("chat-color")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("module-disabled"));
            return true;
        }

        if (!player.hasPermission("zenutils.chatcolor.use")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            // Open GUI by default
            guiManager.openChatColorGUI(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "gui":
                guiManager.openChatColorGUI(player);
                break;
            case "list":
                listColors(player);
                break;
            case "set":
                if (args.length < 2) {
                    player.sendMessage(configManager.getPrefix() + "&cUsage: /chatcolor set <color>");
                    return true;
                }
                setColor(player, args[1]);
                break;
            case "hex":
                if (args.length < 2) {
                    player.sendMessage(configManager.getPrefix() + "&cUsage: /chatcolor hex <#RRGGBB>");
                    return true;
                }
                setHexColor(player, args[1]);
                break;
            case "reset":
                resetColor(player);
                break;
            default:
                sendHelpMessage(player);
                break;
        }

        return true;
    }

    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&8&m────────────────────────────────────────\n" +
            "&6&lChat Colors\n" +
            "&8&m────────────────────────────────────────\n" +
            "&e/chatcolor &7- Open color selection GUI\n" +
            "&e/chatcolor gui &7- Open color selection GUI\n" +
            "&e/chatcolor list &7- List available colors\n" +
            "&e/chatcolor set <color> &7- Set your chat color\n" +
            "&e/chatcolor hex <#RRGGBB> &7- Set HEX color\n" +
            "&e/chatcolor reset &7- Reset to default color\n" +
            "&8&m────────────────────────────────────────"
        ));
    }

    private void listColors(Player player) {
        Set<String> colors = chatColorManager.getAvailableColors();
        List<String> availableColors = new ArrayList<>();

        for (String color : colors) {
            if (chatColorManager.hasColorPermission(player, color)) {
                availableColors.add(color);
            }
        }

        if (availableColors.isEmpty()) {
            player.sendMessage(configManager.getPrefix() + "&cYou don't have access to any chat colors!");
            return;
        }

        String colorList = String.join("&7, &e", availableColors);
        String message = configManager.getMessage("chat-color.list").replace("%colors%", colorList);
        player.sendMessage(configManager.getPrefix() + message);
    }

    private void setColor(Player player, String color) {
        if (!chatColorManager.isValidColor(color)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("chat-color.invalid-color"));
            return;
        }

        if (!chatColorManager.hasColorPermission(player, color)) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("chat-color.not-unlocked"));
            return;
        }

        chatColorManager.setPlayerColor(player, color);
        String message = configManager.getMessage("chat-color-set").replace("%color%", color);
        player.sendMessage(configManager.getPrefix() + message);
    }

    private void setHexColor(Player player, String hexColor) {
        if (!player.hasPermission("zenutils.chatcolor.hex")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("chat-color.no-permission-hex"));
            return;
        }

        if (!hexColor.matches("^#[0-9A-Fa-f]{6}$")) {
            player.sendMessage(configManager.getPrefix() + configManager.getMessage("chat-color.invalid-hex"));
            return;
        }

        chatColorManager.setPlayerHexColor(player, hexColor);
        String message = configManager.getMessage("chat-color-set").replace("%color%", hexColor);
        player.sendMessage(configManager.getPrefix() + message);
    }

    private void resetColor(Player player) {
        chatColorManager.resetPlayerColor(player);
        player.sendMessage(configManager.getPrefix() + configManager.getMessage("chat-color-reset"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) {
            return new ArrayList<>();
        }

        Player player = (Player) sender;

        if (!player.hasPermission("zenutils.chatcolor.use")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("gui", "list", "set", "hex", "reset");
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            List<String> availableColors = new ArrayList<>();
            for (String color : chatColorManager.getAvailableColors()) {
                if (chatColorManager.hasColorPermission(player, color)) {
                    availableColors.add(color);
                }
            }
            return availableColors;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("hex")) {
            return Arrays.asList("#FF5555", "#00FF00", "#0000FF", "#FFFF00", "#FF00FF", "#00FFFF");
        }

        return new ArrayList<>();
    }
}