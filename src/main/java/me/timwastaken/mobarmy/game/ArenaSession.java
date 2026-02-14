package me.timwastaken.mobarmy.game;

import me.timwastaken.mobarmy.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;

public class ArenaSession implements Listener {
    private final GameManager gameManager;
    private final Player player;
    private final Arena arena;
    private final Queue<UUID> opponentQueue;
    
    private final Queue<EntitySnapshot> currentArmyQueue;
    private final List<UUID> activeMobs;
    private String currentOpponentName;
    private boolean isWaveActive;
    private boolean isFinished;
    
    // Configurable settings
    private final int maxActiveMobs;
    private final int spawnRateTicks;
    private int tickCounter;

    public ArenaSession(GameManager gameManager, Player player, Arena arena, List<UUID> opponents) {
        this.gameManager = gameManager;
        this.player = player;
        this.arena = arena;
        this.opponentQueue = new LinkedList<>(opponents);
        
        this.currentArmyQueue = new LinkedList<>();
        this.activeMobs = new ArrayList<>();
        this.isWaveActive = false;
        this.isFinished = false;
        
        // Load settings
        this.maxActiveMobs = gameManager.getPlugin().getConfig().getInt("game.max-active-mobs", 20);
        this.spawnRateTicks = gameManager.getPlugin().getConfig().getInt("game.spawn-rate-ticks", 20);
        this.tickCounter = 0;
    }

    public void start() {
        player.teleport(arena.getPlayerSpawn());
        player.sendMessage(ChatColor.GOLD + "The Fighting Phase has begun!");
        player.sendMessage(ChatColor.YELLOW + "Prepare to fight the armies of your opponents!");
    }

    public void tick() {
        if (isFinished) return;

        // Clean up invalid entities from active list
        activeMobs.removeIf(uuid -> Bukkit.getEntity(uuid) == null || Bukkit.getEntity(uuid).isDead());

        if (!isWaveActive) {
            startNextWave();
        } else {
            processWave();
        }
    }

    private void startNextWave() {
        if (opponentQueue.isEmpty()) {
            finish();
            return;
        }

        UUID opponentId = opponentQueue.poll();
        Player opponent = Bukkit.getPlayer(opponentId);
        // Fallback name if offline
        this.currentOpponentName = (opponent != null) ? opponent.getName() : Bukkit.getOfflinePlayer(opponentId).getName();
        if (this.currentOpponentName == null) this.currentOpponentName = "Unknown";

        List<EntitySnapshot> army = gameManager.getCollectedMobs(opponentId);
        
        if (army.isEmpty()) {
            player.sendMessage(ChatColor.GREEN + currentOpponentName + " has no army! Skipping...");
            return; // Loop will catch this next tick
        }

        this.currentArmyQueue.addAll(army);
        this.isWaveActive = true;
        
        player.sendMessage(ChatColor.RED + "⚔ WAVE STARTED: " + ChatColor.GOLD + "Army of " + currentOpponentName + " (" + army.size() + " mobs)");
        player.playSound(player.getLocation(), org.bukkit.Sound.EVENT_RAID_HORN, 1.0f, 1.0f);
    }

    private void processWave() {
        // Win condition for current wave
        if (currentArmyQueue.isEmpty() && activeMobs.isEmpty()) {
            completeWave();
            return;
        }

        // Spawning logic
        if (!currentArmyQueue.isEmpty() && activeMobs.size() < maxActiveMobs) {
            tickCounter++;
            if (tickCounter >= spawnRateTicks) {
                tickCounter = 0;
                spawnNextMob(player);
            }
        }
    }

    private void spawnNextMob(Player aggressiveTowards) {
        EntitySnapshot snapshot = currentArmyQueue.poll();
        if (snapshot == null) return;

        try {
            Entity entity = snapshot.createEntity(arena.getMobSpawn());
            if (entity instanceof LivingEntity living) {
                // Ensure they target the player if possible? 
                // Vanilla AI should handle it mostly, but we could force target if needed.
                living.setRemoveWhenFarAway(false);
                AttributeInstance maxHealth = living.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null)
                    living.setHealth(maxHealth.getValue());
                living.setVelocity(new Vector(0, 0, 0));
                if (living instanceof Mob mob) mob.setTarget(aggressiveTowards);
            }
            activeMobs.add(entity.getUniqueId());
        } catch (Exception e) {
            gameManager.getPlugin().getLogger().warning("Failed to spawn a mob snapshot for arena " + arena.getId());
        }
    }

    private void completeWave() {
        player.sendMessage(ChatColor.GREEN + "✔ DEFEATED: " + ChatColor.YELLOW + "Army of " + currentOpponentName);
        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        
        // Small heal reward?
        double newHealth = Math.min(player.getHealth() + 4.0, 20.0);
        player.setHealth(newHealth);
        
        isWaveActive = false;
    }

    private void finish() {
        isFinished = true;
        player.sendMessage(ChatColor.GOLD + "🏆 VICTORY! You have defeated all armies!");
        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.5f);
        gameManager.getPlugin().getServer().broadcastMessage(ChatColor.GOLD + player.getName() + " has finished the gauntlet!");
    }

    public void cleanup() {
        // Kill remaining mobs
        for (UUID uuid : activeMobs) {
            Entity e = Bukkit.getEntity(uuid);
            if (e != null) e.remove();
        }
        activeMobs.clear();
        currentArmyQueue.clear();

        EntityTargetEvent.getHandlerList().unregister(this);
    }
    
    public Player getPlayer() {
        return player;
    }

    public boolean isMobInSession(UUID entityUUID) {
        return activeMobs.contains(entityUUID);
    }
    
    public void removeMob(UUID entityUUID) {
        activeMobs.remove(entityUUID);
    }
    
    public Arena getArena() {
        return arena;
    }

    @EventHandler
    public void onTargetChange(EntityTargetEvent event) {
        if (!activeMobs.contains(event.getEntity().getUniqueId())) return;
        event.setTarget(player);
    }
}
