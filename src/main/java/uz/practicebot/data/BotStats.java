package uz.practicebot.data;

public class BotStats {

    private int kills;
    private int deaths;
    private double damageDealt;
    private double damageTaken;
    private int totalSpawns;

    public BotStats() {
        this.kills = 0;
        this.deaths = 0;
        this.damageDealt = 0;
        this.damageTaken = 0;
        this.totalSpawns = 0;
    }

    public void addKill() { kills++; }
    public void addDeath() { deaths++; }
    public void addDamageDealt(double d) { damageDealt += d; }
    public void addDamageTaken(double d) { damageTaken += d; }
    public void addSpawn() { totalSpawns++; }

    public int getKills() { return kills; }
    public int getDeaths() { return deaths; }
    public double getDamageDealt() { return damageDealt; }
    public double getDamageTaken() { return damageTaken; }
    public int getTotalSpawns() { return totalSpawns; }

    public double getKDRatio() {
        if (deaths == 0) return kills;
        return Math.round((double) kills / deaths * 100.0) / 100.0;
    }
}
