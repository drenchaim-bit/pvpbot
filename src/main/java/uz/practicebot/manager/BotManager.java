package uz.practicebot.manager;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import uz.practicebot.PracticeBotPlugin;
import uz.practicebot.bot.PracticeBot;
import uz.practicebot.data.BotSettings;

import java.util.*;

public class BotManager implements Listener {

    private final PracticeBotPlugin plugin;
    // ownerUUID -> PracticeBot
    private final Map<UUID, PracticeBot> bots = new HashMap<>();
    // entityUUID -> ownerUUID  (for fast lookup)
    private final Map<UUID, UUID> entityOwnerMap = new HashMap<>();

    public BotManager(PracticeBotPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean hasBot(Player player) {
        PracticeBot bot = bots.get(player.getUniqueId());
        return bot != null && bot.isAlive();
    }

    public PracticeBot getBot(Player player) {
        return bots.get(player.getUniqueId());
    }

    public boolean spawnBot(Player player) {
        int maxBots = plugin.getConfig().getInt("general.max-bots-per-player", 1);
        if (bots.containsKey(player.getUniqueId())) {
            return false; // already has bot
        }

        BotSettings settings = new BotSettings();
        settings.setHealth(plugin.getConfig().getDouble("general.default-health", 20.0));

        PracticeBot bot = new PracticeBot(plugin, player, settings);
        bot.spawn();

        bots.put(player.getUniqueId(), bot);
        if (bot.getEntity() != null) {
            entityOwnerMap.put(bot.getEntity().getUniqueId(), player.getUniqueId());
        }
        return true;
    }

    public boolean removeBot(Player player) {
        PracticeBot bot = bots.remove(player.getUniqueId());
        if (bot == null) return false;
        if (bot.getEntity() != null) {
            entityOwnerMap.remove(bot.getEntity().getUniqueId());
        }
        bot.remove();
        return true;
    }

    public void removeAllBots() {
        for (PracticeBot bot : bots.values()) {
            bot.remove();
        }
        bots.clear();
        entityOwnerMap.clear();
    }

    // ---- Events ----

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) return;

        UUID ownerUUID = entityOwnerMap.remove(zombie.getUniqueId());
        if (ownerUUID == null) return;

        event.getDrops().clear();
        event.setDroppedExp(0);

        PracticeBot bot = bots.remove(ownerUUID);
        if (bot == null) return;

        Player owner = bot.getOwner();
        // Check who killed it
        if (zombie.getKiller() instanceof Player killer && killer.equals(owner)) {
            bot.onPlayerKilledBot();
        }

        bot.onBotKilled();

        // Re-register after respawn (handled in onBotKilled with new spawn)
        // We re-add to map after spawn in onBotKilled via a helper
        // Actually we re-spawn inside PracticeBot, so re-register here:
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (owner.isOnline()) {
                PracticeBot existingBot = bots.get(ownerUUID);
                if (existingBot != null && existingBot.getEntity() != null) {
                    entityOwnerMap.put(existingBot.getEntity().getUniqueId(), ownerUUID);
                }
            }
        }, 65L);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Track damage dealt by player TO bot
        if (event.getDamager() instanceof Player player && event.getEntity() instanceof Zombie zombie) {
            UUID ownerUUID = entityOwnerMap.get(zombie.getUniqueId());
            if (ownerUUID != null && ownerUUID.equals(player.getUniqueId())) {
                PracticeBot bot = bots.get(ownerUUID);
                if (bot != null) {
                    bot.getStats().addDamageDealt(event.getFinalDamage());
                }
            }
        }

        // Prevent other players from damaging the bot
        if (event.getEntity() instanceof Zombie zombie) {
            UUID ownerUUID = entityOwnerMap.get(zombie.getUniqueId());
            if (ownerUUID != null) {
                if (event.getDamager() instanceof Player damager) {
                    if (!damager.getUniqueId().equals(ownerUUID)) {
                        event.setCancelled(true); // Only owner can damage their bot
                    }
                }
            }
        }

        // Track damage dealt by bot TO owner
        if (event.getDamager() instanceof Zombie zombie && event.getEntity() instanceof Player player) {
            UUID ownerUUID = entityOwnerMap.get(zombie.getUniqueId());
            if (ownerUUID != null && ownerUUID.equals(player.getUniqueId())) {
                PracticeBot bot = bots.get(ownerUUID);
                if (bot != null) {
                    bot.getStats().addDamageTaken(event.getFinalDamage());
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        removeBot(event.getPlayer());
    }

    // Called after respawn to re-register entity
    public void registerBotEntity(UUID ownerUUID, PracticeBot bot) {
        bots.put(ownerUUID, bot);
        if (bot.getEntity() != null) {
            entityOwnerMap.put(bot.getEntity().getUniqueId(), ownerUUID);
        }
    }
}
