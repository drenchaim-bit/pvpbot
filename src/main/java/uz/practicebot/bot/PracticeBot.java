package uz.practicebot.bot;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import uz.practicebot.PracticeBotPlugin;
import uz.practicebot.data.BotSettings;
import uz.practicebot.data.BotStats;
import uz.practicebot.data.Difficulty;
import uz.practicebot.utils.DifficultyConfig;
import uz.practicebot.utils.MessageUtil;

import java.util.Objects;
import java.util.Random;

public class PracticeBot {

    private final PracticeBotPlugin plugin;
    private final Player owner;
    private Zombie entity;
    private BotSettings settings;
    private BotStats stats;
    private BukkitTask combatTask;
    private BukkitTask targetTask;
    private final Random random = new Random();

    private long lastAttackTime = 0;
    private int comboCount = 0;

    public PracticeBot(PracticeBotPlugin plugin, Player owner, BotSettings settings) {
        this.plugin = plugin;
        this.owner = owner;
        this.settings = settings;
        this.stats = new BotStats();
    }

    public void spawn() {
        Location loc = owner.getLocation().clone();
        loc.add(loc.getDirection().normalize().multiply(3));

        entity = (Zombie) owner.getWorld().spawnEntity(loc, EntityType.ZOMBIE);

        setupEntity();
        equipBot();
        startAI();

        stats.addSpawn();
    }

    private void setupEntity() {
        entity.setCustomName(MessageUtil.color(
                plugin.getConfig().getString("general.bot-name", "&c%player%'s Bot")
                        .replace("%player%", owner.getName())
        ));
        entity.setCustomNameVisible(true);

        // AI TRUE - Vanilla pathfinding ishlaydi!
        entity.setAI(true);
        entity.setSilent(true);
        entity.setRemoveWhenFarAway(false);
        entity.setBaby(false);
        entity.setShouldBurnInDay(false);
        entity.setCanBreakDoors(false);

        // Health
        Objects.requireNonNull(entity.getAttribute(Attribute.MAX_HEALTH))
                .setBaseValue(settings.getHealth());
        entity.setHealth(settings.getHealth());

        // Speed
        Objects.requireNonNull(entity.getAttribute(Attribute.MOVEMENT_SPEED))
                .setBaseValue(DifficultyConfig.getMoveSpeed(settings.getDifficulty()));

        // Follow range
        Objects.requireNonNull(entity.getAttribute(Attribute.FOLLOW_RANGE))
                .setBaseValue(32.0);

        // Attack damage
        Objects.requireNonNull(entity.getAttribute(Attribute.ATTACK_DAMAGE))
                .setBaseValue(getBaseDamage());

        // Attack speed
        Objects.requireNonNull(entity.getAttribute(Attribute.ATTACK_SPEED))
                .setBaseValue(getAttackSpeed());

        // Drops yo'q
        entity.setClearEntityDrops(true);

        // Target - darhol ownerga qarab yursin
        entity.setTarget(owner);
    }

    private double getAttackSpeed() {
        return switch (settings.getDifficulty()) {
            case EASY -> 1.5;
            case MEDIUM -> 2.5;
            case HARD -> 3.5;
            case HACKER -> 4.0;
        };
    }

    private void equipBot() {
        ItemStack sword;
        ItemStack helmet, chestplate, leggings, boots;

        switch (settings.getDifficulty()) {
            case EASY -> {
                sword = new ItemStack(Material.STONE_SWORD);
                helmet = new ItemStack(Material.LEATHER_HELMET);
                chestplate = new ItemStack(Material.LEATHER_CHESTPLATE);
                leggings = new ItemStack(Material.LEATHER_LEGGINGS);
                boots = new ItemStack(Material.LEATHER_BOOTS);
            }
            case MEDIUM -> {
                sword = new ItemStack(Material.IRON_SWORD);
                helmet = new ItemStack(Material.IRON_HELMET);
                chestplate = new ItemStack(Material.IRON_CHESTPLATE);
                leggings = new ItemStack(Material.IRON_LEGGINGS);
                boots = new ItemStack(Material.IRON_BOOTS);
            }
            case HARD -> {
                sword = new ItemStack(Material.DIAMOND_SWORD);
                helmet = new ItemStack(Material.DIAMOND_HELMET);
                chestplate = new ItemStack(Material.DIAMOND_CHESTPLATE);
                leggings = new ItemStack(Material.DIAMOND_LEGGINGS);
                boots = new ItemStack(Material.DIAMOND_BOOTS);
            }
            default -> {
                sword = new ItemStack(Material.NETHERITE_SWORD);
                helmet = new ItemStack(Material.NETHERITE_HELMET);
                chestplate = new ItemStack(Material.NETHERITE_CHESTPLATE);
                leggings = new ItemStack(Material.NETHERITE_LEGGINGS);
                boots = new ItemStack(Material.NETHERITE_BOOTS);
            }
        }

        entity.getEquipment().setItemInMainHand(sword);
        entity.getEquipment().setHelmet(helmet);
        entity.getEquipment().setChestplate(chestplate);
        entity.getEquipment().setLeggings(leggings);
        entity.getEquipment().setBoots(boots);

        entity.getEquipment().setItemInMainHandDropChance(0f);
        entity.getEquipment().setHelmetDropChance(0f);
        entity.getEquipment().setChestplateDropChance(0f);
        entity.getEquipment().setLeggingsDropChance(0f);
        entity.getEquipment().setBootsDropChance(0f);
    }

    private void startAI() {
        long attackCooldown = DifficultyConfig.getAttackCooldown(settings.getDifficulty());
        double critChance = DifficultyConfig.getCritChance(settings.getDifficulty());
        double wtapChance = DifficultyConfig.getWtapChance(settings.getDifficulty());
        double comboChance = DifficultyConfig.getComboChance(settings.getDifficulty());

        // Target har 10 tickda yangilanadi
        targetTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (entity == null || entity.isDead() || !entity.isValid()) {
                    cancel();
                    return;
                }
                if (!owner.isOnline()) {
                    remove();
                    cancel();
                    return;
                }

                // Target doim owner
                if (entity.getTarget() == null || !entity.getTarget().equals(owner)) {
                    entity.setTarget(owner);
                }

                // 25 blokdan uzoq ketsa teleport
                double dist = entity.getLocation().distanceSquared(owner.getLocation());
                if (dist > 625) {
                    Location behind = owner.getLocation().clone()
                            .subtract(owner.getLocation().getDirection().normalize().multiply(3));
                    entity.teleport(behind);
                    entity.setTarget(owner);
                }
            }
        }.runTaskTimer(plugin, 5L, 10L);

        // Combat task - crit, wtap, combo
        combatTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (entity == null || entity.isDead() || !entity.isValid()) {
                    cancel();
                    return;
                }
                if (!owner.isOnline()) return;

                long now = System.currentTimeMillis();
                if (now - lastAttackTime < attackCooldown) return;

                double distSq = entity.getLocation().distanceSquared(owner.getLocation());
                double reach = settings.getReach() + 0.8;
                if (distSq > reach * reach) return;

                if (random.nextDouble() < critChance) {
                    doCriticalHit();
                } else if (random.nextDouble() < wtapChance) {
                    doWTap();
                } else {
                    doNormalAttack();
                }

                if (random.nextDouble() < comboChance && comboCount < 3) {
                    comboCount++;
                    lastAttackTime = now - (attackCooldown / 2);
                } else {
                    comboCount = 0;
                    lastAttackTime = now;
                }
            }
        }.runTaskTimer(plugin, 20L, 4L);
    }

    private void doCriticalHit() {
        entity.setVelocity(entity.getVelocity().setY(0.42));

        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                tick++;
                if (tick >= 8) {
                    if (!entity.isDead() && owner.isOnline() && entity.isValid()) {
                        double damage = getBaseDamage() * 1.5;
                        owner.damage(damage, entity);
                        stats.addDamageDealt(damage);
                        owner.getWorld().spawnParticle(
                                Particle.CRIT,
                                owner.getLocation().add(0, 1, 0),
                                10, 0.3, 0.3, 0.3, 0.1
                        );
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void doWTap() {
        double damage = getBaseDamage() * 1.1;
        owner.damage(damage, entity);
        stats.addDamageDealt(damage);
        entity.setVelocity(entity.getVelocity().multiply(0.5));
    }

    private void doNormalAttack() {
        double damage = getBaseDamage();
        owner.damage(damage, entity);
        stats.addDamageDealt(damage);
    }

    private double getBaseDamage() {
        return switch (settings.getDifficulty()) {
            case EASY -> 2.0;
            case MEDIUM -> 3.0;
            case HARD -> 4.0;
            case HACKER -> 5.0;
        };
    }

    public void remove() {
        if (targetTask != null) targetTask.cancel();
        if (combatTask != null) combatTask.cancel();
        if (entity != null && !entity.isDead() && entity.isValid()) {
            entity.getWorld().spawnParticle(
                    Particle.EXPLOSION,
                    entity.getLocation(),
                    3, 0.2, 0.2, 0.2, 0.05
            );
            entity.remove();
        }
    }

    public void onBotKilled() {
        stats.addDeath();
        new BukkitRunnable() {
            @Override
            public void run() {
                if (owner.isOnline()) {
                    PracticeBot newBot = new PracticeBot(plugin, owner, settings);
                    newBot.stats = stats;
                    newBot.spawn();
                    plugin.getBotManager().registerBotEntity(owner.getUniqueId(), newBot);
                    MessageUtil.sendRaw(owner, "&aBot qayta tug'ildi!");
                }
            }
        }.runTaskLater(plugin, 60L);
    }

    public void onPlayerKilledBot() {
        stats.addKill();
    }

    public void updateSettings(BotSettings newSettings) {
        this.settings = newSettings;
        if (entity != null && !entity.isDead() && entity.isValid()) {
            Objects.requireNonNull(entity.getAttribute(Attribute.MAX_HEALTH))
                    .setBaseValue(newSettings.getHealth());
            if (entity.getHealth() > newSettings.getHealth()) {
                entity.setHealth(newSettings.getHealth());
            }
            Objects.requireNonNull(entity.getAttribute(Attribute.MOVEMENT_SPEED))
                    .setBaseValue(DifficultyConfig.getMoveSpeed(newSettings.getDifficulty()));
            Objects.requireNonNull(entity.getAttribute(Attribute.ATTACK_DAMAGE))
                    .setBaseValue(getBaseDamage());
            Objects.requireNonNull(entity.getAttribute(Attribute.ATTACK_SPEED))
                    .setBaseValue(getAttackSpeed());
            equipBot();
            restartAI();
        }
    }

    private void restartAI() {
        if (targetTask != null) targetTask.cancel();
        if (combatTask != null) combatTask.cancel();
        startAI();
    }

    public Player getOwner() { return owner; }
    public Zombie getEntity() { return entity; }
    public BotSettings getSettings() { return settings; }
    public BotStats getStats() { return stats; }

    public boolean isAlive() {
        return entity != null && !entity.isDead() && entity.isValid();
    }
}
