package uz.practicebot.data;

public class BotSettings {

    private Difficulty difficulty;
    private double reach;
    private double health;

    public BotSettings() {
        this.difficulty = Difficulty.MEDIUM;
        this.reach = 3.5;
        this.health = 20.0;
    }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public double getReach() { return reach; }
    public void setReach(double reach) { this.reach = Math.max(2.0, Math.min(6.0, reach)); }

    public double getHealth() { return health; }
    public void setHealth(double health) { this.health = Math.max(5.0, Math.min(100.0, health)); }
}
