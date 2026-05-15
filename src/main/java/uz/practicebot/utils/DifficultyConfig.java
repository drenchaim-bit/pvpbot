package uz.practicebot.utils;

import org.bukkit.configuration.ConfigurationSection;
import uz.practicebot.PracticeBotPlugin;
import uz.practicebot.data.Difficulty;

public class DifficultyConfig {

    public static long getAttackCooldown(Difficulty difficulty) {
        return getLong(difficulty, "attack-cooldown-ms", 800);
    }

    public static double getCritChance(Difficulty difficulty) {
        return getDouble(difficulty, "crit-chance", 0.3);
    }

    public static double getWtapChance(Difficulty difficulty) {
        return getDouble(difficulty, "wtap-chance", 0.2);
    }

    public static double getComboChance(Difficulty difficulty) {
        return getDouble(difficulty, "combo-chance", 0.3);
    }

    public static double getMoveSpeed(Difficulty difficulty) {
        return getDouble(difficulty, "move-speed", 0.25);
    }

    public static double getAggression(Difficulty difficulty) {
        return getDouble(difficulty, "aggression", 0.7);
    }

    private static double getDouble(Difficulty difficulty, String key, double def) {
        ConfigurationSection section = getSection(difficulty);
        if (section == null) return def;
        return section.getDouble(key, def);
    }

    private static long getLong(Difficulty difficulty, String key, long def) {
        ConfigurationSection section = getSection(difficulty);
        if (section == null) return def;
        return section.getLong(key, def);
    }

    private static ConfigurationSection getSection(Difficulty difficulty) {
        return PracticeBotPlugin.getInstance().getConfig()
                .getConfigurationSection("difficulty." + difficulty.getConfigKey());
    }
}
