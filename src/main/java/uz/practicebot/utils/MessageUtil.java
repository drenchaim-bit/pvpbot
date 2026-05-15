package uz.practicebot.utils;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import uz.practicebot.PracticeBotPlugin;

public class MessageUtil {

    public static String color(String message) {
        if (message == null) return "";
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static void send(CommandSender sender, String key) {
        PracticeBotPlugin plugin = PracticeBotPlugin.getInstance();
        String msg = plugin.getConfig().getString("messages." + key, "&cMessage not found: " + key);
        sender.sendMessage(plugin.getPrefix() + color(msg));
    }

    public static void sendRaw(CommandSender sender, String message) {
        PracticeBotPlugin plugin = PracticeBotPlugin.getInstance();
        sender.sendMessage(plugin.getPrefix() + color(message));
    }

    public static void sendDirect(CommandSender sender, String message) {
        sender.sendMessage(color(message));
    }
}
