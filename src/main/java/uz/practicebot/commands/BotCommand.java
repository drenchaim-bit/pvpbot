package uz.practicebot.commands;

import org.bukkit.command.*;
import org.bukkit.entity.Player;
import uz.practicebot.PracticeBotPlugin;
import uz.practicebot.bot.PracticeBot;
import uz.practicebot.data.BotSettings;
import uz.practicebot.data.BotStats;
import uz.practicebot.data.Difficulty;
import uz.practicebot.manager.BotManager;
import uz.practicebot.utils.MessageUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BotCommand implements CommandExecutor, TabCompleter {

    private final PracticeBotPlugin plugin;
    private final BotManager botManager;

    public BotCommand(PracticeBotPlugin plugin) {
        this.plugin = plugin;
        this.botManager = plugin.getBotManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu buyruq faqat o'yinchilar uchun!");
            return true;
        }

        if (!player.hasPermission("practicebot.use")) {
            MessageUtil.send(player, "no-permission");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player, label);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "spawn", "create", "summon" -> handleSpawn(player);
            case "remove", "delete", "despawn" -> handleRemove(player);
            case "respawn", "reset" -> handleRespawn(player);
            case "difficulty", "diff", "level" -> handleDifficulty(player, args);
            case "reach", "range" -> handleReach(player, args);
            case "health", "hp", "hearts" -> handleHealth(player, args);
            case "info", "status", "stats" -> handleInfo(player);
            case "tp", "teleport" -> handleTeleport(player);
            case "reload" -> handleReload(player);
            case "help", "?" -> sendHelp(player, label);
            default -> {
                MessageUtil.sendRaw(player, "&cNoma'lum buyruq. &e/" + label + " help");
            }
        }

        return true;
    }

    private void handleSpawn(Player player) {
        if (botManager.hasBot(player)) {
            MessageUtil.send(player, "bot-already-exists");
            return;
        }
        boolean spawned = botManager.spawnBot(player);
        if (spawned) {
            MessageUtil.send(player, "bot-spawned");
        }
    }

    private void handleRemove(Player player) {
        boolean removed = botManager.removeBot(player);
        if (removed) {
            MessageUtil.send(player, "bot-removed");
        } else {
            MessageUtil.send(player, "no-bot");
        }
    }

    private void handleRespawn(Player player) {
        PracticeBot bot = botManager.getBot(player);
        BotSettings oldSettings = null;
        if (bot != null) {
            oldSettings = bot.getSettings();
            botManager.removeBot(player);
        }
        boolean spawned = botManager.spawnBot(player);
        if (spawned && oldSettings != null) {
            PracticeBot newBot = botManager.getBot(player);
            if (newBot != null) {
                newBot.updateSettings(oldSettings);
            }
        }
        if (spawned) {
            MessageUtil.sendRaw(player, "&aBot qayta chiqarildi!");
        }
    }

    private void handleDifficulty(Player player, String[] args) {
        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&eIshlating: /bot difficulty <easy|medium|hard|hacker>");
            return;
        }

        Difficulty diff = Difficulty.fromString(args[1]);
        if (diff == null) {
            MessageUtil.send(player, "invalid-difficulty");
            return;
        }

        // Permission check for hard/hacker
        if (diff == Difficulty.HARD && !player.hasPermission("practicebot.difficulty.hard")) {
            MessageUtil.send(player, "no-permission");
            return;
        }
        if (diff == Difficulty.HACKER && !player.hasPermission("practicebot.difficulty.hacker")) {
            MessageUtil.send(player, "no-permission");
            return;
        }

        PracticeBot bot = botManager.getBot(player);
        if (bot == null) {
            MessageUtil.send(player, "no-bot");
            return;
        }

        bot.getSettings().setDifficulty(diff);
        bot.updateSettings(bot.getSettings());

        String msg = plugin.getConfig().getString("messages.difficulty-set", "&aDifficulty o'rnatildi.")
                .replace("%difficulty%", MessageUtil.color(diff.getDisplayName()));
        MessageUtil.sendRaw(player, msg);
    }

    private void handleReach(Player player, String[] args) {
        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&eIshlating: /bot reach <3.0-6.0>");
            return;
        }

        double reach;
        try {
            reach = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            MessageUtil.sendRaw(player, "&cNoto'g'ri son!");
            return;
        }

        if (reach < 2.0 || reach > 6.0) {
            MessageUtil.sendRaw(player, "&cMasofasi 2.0 dan 6.0 gacha bo'lishi kerak!");
            return;
        }

        PracticeBot bot = botManager.getBot(player);
        if (bot == null) {
            MessageUtil.send(player, "no-bot");
            return;
        }

        bot.getSettings().setReach(reach);

        String msg = plugin.getConfig().getString("messages.reach-set", "&aMasofasi o'rnatildi.")
                .replace("%reach%", String.valueOf(reach));
        MessageUtil.sendRaw(player, msg);
    }

    private void handleHealth(Player player, String[] args) {
        if (args.length < 2) {
            MessageUtil.sendRaw(player, "&eIshlating: /bot health <20-100>");
            return;
        }

        double health;
        try {
            health = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            MessageUtil.sendRaw(player, "&cNoto'g'ri son!");
            return;
        }

        if (health < 5 || health > 100) {
            MessageUtil.sendRaw(player, "&cSalomatlik 5 dan 100 gacha bo'lishi kerak!");
            return;
        }

        PracticeBot bot = botManager.getBot(player);
        if (bot == null) {
            MessageUtil.send(player, "no-bot");
            return;
        }

        bot.getSettings().setHealth(health);
        bot.updateSettings(bot.getSettings());

        String msg = plugin.getConfig().getString("messages.health-set", "&aSalomatlik o'rnatildi.")
                .replace("%health%", String.valueOf(health));
        MessageUtil.sendRaw(player, msg);
    }

    private void handleInfo(Player player) {
        PracticeBot bot = botManager.getBot(player);
        if (bot == null) {
            MessageUtil.send(player, "no-bot");
            return;
        }

        BotSettings settings = bot.getSettings();
        BotStats stats = bot.getStats();

        MessageUtil.sendDirect(player, "");
        MessageUtil.sendDirect(player, "&8&m------------------");
        MessageUtil.sendDirect(player, "  &bPracticeBot &7- Ma'lumot");
        MessageUtil.sendDirect(player, "&8&m------------------");
        MessageUtil.sendDirect(player, " &7Qiyinchilik: " + MessageUtil.color(settings.getDifficulty().getDisplayName()));
        MessageUtil.sendDirect(player, " &7Masofasi: &e" + settings.getReach() + " blok");
        MessageUtil.sendDirect(player, " &7Salomatlik: &c" + settings.getHealth() + " ❤");
        MessageUtil.sendDirect(player, " &7Bot holati: " + (bot.isAlive() ? "&aYashayapti" : "&cO'lgan"));
        MessageUtil.sendDirect(player, "");
        MessageUtil.sendDirect(player, " &7Statistika:");
        MessageUtil.sendDirect(player, "  &7O'ldirdi: &a" + stats.getKills());
        MessageUtil.sendDirect(player, "  &7O'ldi: &c" + stats.getDeaths());
        MessageUtil.sendDirect(player, "  &7K/D: &e" + stats.getKDRatio());
        MessageUtil.sendDirect(player, "  &7Bergan zarar: &c" + String.format("%.1f", stats.getDamageDealt()));
        MessageUtil.sendDirect(player, "  &7Olgan zarar: &e" + String.format("%.1f", stats.getDamageTaken()));
        MessageUtil.sendDirect(player, "  &7Jami spawn: &b" + stats.getTotalSpawns());
        MessageUtil.sendDirect(player, "&8&m------------------");
        MessageUtil.sendDirect(player, "");
    }

    private void handleTeleport(Player player) {
        PracticeBot bot = botManager.getBot(player);
        if (bot == null || !bot.isAlive()) {
            MessageUtil.send(player, "no-bot");
            return;
        }
        bot.getEntity().teleport(player.getLocation().clone().add(2, 0, 0));
        MessageUtil.sendRaw(player, "&aBot sizning oldingizga teleport qilindi.");
    }

    private void handleReload(Player player) {
        if (!player.hasPermission("practicebot.admin")) {
            MessageUtil.send(player, "no-permission");
            return;
        }
        plugin.reloadConfig();
        MessageUtil.sendRaw(player, "&aConfig qayta yuklandi!");
    }

    private void sendHelp(Player player, String label) {
        MessageUtil.sendDirect(player, "");
        MessageUtil.sendDirect(player, "&8&m===================");
        MessageUtil.sendDirect(player, "  &bPracticeBot &7- Buyruqlar");
        MessageUtil.sendDirect(player, "&8&m===================");
        MessageUtil.sendDirect(player, " &e/" + label + " spawn &7- Bot chiqarish");
        MessageUtil.sendDirect(player, " &e/" + label + " remove &7- Botni olib tashlash");
        MessageUtil.sendDirect(player, " &e/" + label + " respawn &7- Qayta chiqarish");
        MessageUtil.sendDirect(player, " &e/" + label + " difficulty <easy|medium|hard|hacker> &7- Qiyinchilik");
        MessageUtil.sendDirect(player, " &e/" + label + " reach <2.0-6.0> &7- Hujum masofasi");
        MessageUtil.sendDirect(player, " &e/" + label + " health <5-100> &7- Bot salomatligi");
        MessageUtil.sendDirect(player, " &e/" + label + " info &7- Bot ma'lumotlari");
        MessageUtil.sendDirect(player, " &e/" + label + " tp &7- Botni yoningizga teleport");
        MessageUtil.sendDirect(player, "&8&m===================");
        MessageUtil.sendDirect(player, "");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subs = Arrays.asList(
                    "spawn", "remove", "respawn", "difficulty",
                    "reach", "health", "info", "tp", "help"
            );
            for (String s : subs) {
                if (s.startsWith(args[0].toLowerCase())) {
                    completions.add(s);
                }
            }
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "difficulty", "diff" -> {
                    for (String d : Arrays.asList("easy", "medium", "hard", "hacker")) {
                        if (d.startsWith(args[1].toLowerCase())) completions.add(d);
                    }
                }
                case "reach", "range" -> {
                    for (String r : Arrays.asList("3.0", "3.5", "4.0", "4.5", "5.0", "5.5", "6.0")) {
                        if (r.startsWith(args[1])) completions.add(r);
                    }
                }
                case "health", "hp" -> {
                    for (String h : Arrays.asList("20", "40", "60", "80", "100")) {
                        if (h.startsWith(args[1])) completions.add(h);
                    }
                }
            }
        }

        return completions;
    }
}
