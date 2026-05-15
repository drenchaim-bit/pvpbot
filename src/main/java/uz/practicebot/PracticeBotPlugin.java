package uz.practicebot;

import org.bukkit.plugin.java.JavaPlugin;
import uz.practicebot.commands.BotCommand;
import uz.practicebot.manager.BotManager;
import uz.practicebot.utils.MessageUtil;

public class PracticeBotPlugin extends JavaPlugin {

    private static PracticeBotPlugin instance;
    private BotManager botManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        this.botManager = new BotManager(this);

        getCommand("bot").setExecutor(new BotCommand(this));
        getCommand("bot").setTabCompleter(new BotCommand(this));

        getServer().getPluginManager().registerEvents(botManager, this);

        getLogger().info("PracticeBot v" + getDescription().getVersion() + " yoqildi!");
        getLogger().info("1.21.1 uchun tayyor.");
    }

    @Override
    public void onDisable() {
        if (botManager != null) {
            botManager.removeAllBots();
        }
        getLogger().info("PracticeBot o'chirildi.");
    }

    public static PracticeBotPlugin getInstance() {
        return instance;
    }

    public BotManager getBotManager() {
        return botManager;
    }

    public String getPrefix() {
        return MessageUtil.color(getConfig().getString("general.prefix", "&8[&bPracticeBot&8] "));
    }
}
