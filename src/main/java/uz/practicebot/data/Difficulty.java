package uz.practicebot.data;

public enum Difficulty {
    EASY("&aEasy", "easy"),
    MEDIUM("&eMedium", "medium"),
    HARD("&cHard", "hard"),
    HACKER("&4&lHACKER", "hacker");

    private final String displayName;
    private final String configKey;

    Difficulty(String displayName, String configKey) {
        this.displayName = displayName;
        this.configKey = configKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getConfigKey() {
        return configKey;
    }

    public static Difficulty fromString(String s) {
        for (Difficulty d : values()) {
            if (d.name().equalsIgnoreCase(s) || d.configKey.equalsIgnoreCase(s)) {
                return d;
            }
        }
        return null;
    }
}
