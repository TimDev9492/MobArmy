package me.timwastaken.mobarmy.game;

import me.timwastaken.mobarmy.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.util.Vector;

import java.util.*;

public class ArenaSession implements Listener {
    private final GameManager gameManager;
    private final Team team;
    private final Arena arena;
    private final Queue<Team> opponentQueue;
    
    private final Queue<EntitySnapshot> currentArmyQueue;
    private final List<UUID> activeMobs;
    private final Map<UUID, Player> mobTargets;
    private String currentOpponentName;
    private boolean isWaveActive;
    private boolean isFinished;
    
    // Configurable settings
    private final int maxActiveMobs;
    private final int spawnRateTicks;
    private int tickCounter;

    public ArenaSession(GameManager gameManager, Team team, Arena arena, List<Team> opponents) {
        this.gameManager = gameManager;
        this.team = team;
        this.arena = arena;
        this.opponentQueue = new LinkedList<>(opponents);
        
        this.currentArmyQueue = new LinkedList<>();
        this.activeMobs = new ArrayList<>();
        this.mobTargets = new HashMap<>();
        this.isWaveActive = false;
        this.isFinished = false;
        
        // Load settings
        this.maxActiveMobs = gameManager.getPlugin().getConfig().getInt("game.max-active-mobs", 20);
        this.spawnRateTicks = gameManager.getPlugin().getConfig().getInt("game.spawn-rate-ticks", 20);
        this.tickCounter = 0;
    }

    public void start() {
        for (Player p : team.getOnlineMembers()) {
            p.teleport(arena.getPlayerSpawn());
            p.sendMessage(ChatColor.GOLD + "The Fighting Phase has begun!");
            p.sendMessage(ChatColor.YELLOW + "Your team fights together!");
        }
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

        Team opponentTeam = opponentQueue.poll();
        this.currentOpponentName = opponentTeam.getName();

        List<EntitySnapshot> army = gameManager.getTeamCollectedMobs(opponentTeam);
        
        if (army.isEmpty()) {
            team.getOnlineMembers().forEach(p -> p.sendMessage(currentOpponentName + ChatColor.GREEN + " has no army! Skipping..."));
            return; // Loop will catch this next tick
        }

        this.currentArmyQueue.addAll(army);
        this.isWaveActive = true;
        
        String msg = ChatColor.RED + "⚔ WAVE STARTED: " + ChatColor.GOLD + "Army of " + currentOpponentName + ChatColor.GOLD + " (" + army.size() + " mobs)";
        team.getOnlineMembers().forEach(p -> {
            p.sendMessage(msg);
            p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, 1.0f, 1.0f);
        });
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
                spawnNextMob();
            }
        }
    }

    private void spawnNextMob() {
        EntitySnapshot snapshot = currentArmyQueue.poll();
        if (snapshot == null) return;

        try {
            Entity entity = snapshot.createEntity(arena.getMobSpawn());
            if (entity instanceof LivingEntity living) {
                living.setRemoveWhenFarAway(false);
                AttributeInstance maxHealth = living.getAttribute(Attribute.MAX_HEALTH);
                if (maxHealth != null)
                    living.setHealth(maxHealth.getValue());
                living.setVelocity(new Vector(0, 0, 0));
                
                // Target random team member
                if (living instanceof Mob mob) {
                    Player target = getRandomAliveMember();
                    mobTargets.put(mob.getUniqueId(), target);
                    if (target != null) mob.setTarget(target);
                }
            }
            activeMobs.add(entity.getUniqueId());
        } catch (Exception e) {
            gameManager.getPlugin().getLogger().warning("Failed to spawn a mob snapshot for arena " + arena.getId());
        }
    }
    
    private Player getRandomAliveMember() {
        List<Player> alive = team.getOnlineMembers().stream()
                .filter(p -> p.getGameMode() == GameMode.SURVIVAL && !p.isDead())
                .toList();
        if (alive.isEmpty()) return null;
        return alive.get(new Random().nextInt(alive.size()));
    }

    private void completeWave() {
        String msg = ChatColor.GREEN + "✔ DEFEATED: " + ChatColor.YELLOW + "Army of " + currentOpponentName;
        for (Player p : team.getOnlineMembers()) {
            p.sendMessage(msg);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
//            double newHealth = Math.min(p.getHealth() + 4.0, 20.0);
//            p.setHealth(newHealth);
        }
        isWaveActive = false;
    }

    private void finish() {
        isFinished = true;
        for (Player p : team.getOnlineMembers()) {
            p.sendMessage(ChatColor.GOLD + "🏆 VICTORY! Your team has defeated all armies!");
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.5f);
        }
        gameManager.getPlugin().getServer().broadcastMessage(team.getName() + ChatColor.GOLD + " has finished the gauntlet!");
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
    
    public Team getTeam() {
        return team;
    }

    public boolean isMobInSession(UUID entityUUID) {
        return activeMobs.contains(entityUUID);
    }
    
    public void removeMob(UUID entityUUID) {
        activeMobs.remove(entityUUID);
        mobTargets.remove(entityUUID);
    }
    
    public Arena getArena() {
        return arena;
    }

    @EventHandler
    public void onTargetChange(EntityTargetEvent event) {
        if (!activeMobs.contains(event.getEntity().getUniqueId())) return;
        
        // Ensure mobs only target team members
        if (event.getTarget() instanceof Player p) {
            if (!team.isMember(p.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
            mobTargets.put(event.getEntity().getUniqueId(), p);
        } else {
            Player target = mobTargets.get(event.getEntity().getUniqueId());
            if (target == null) return;
            event.setTarget(target);
        }
    }

    @EventHandler
    public void onEntityDamageByPlayer(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (!activeMobs.contains(mob.getUniqueId())) return;
        if (!(event.getDamager() instanceof Player damager)) return;
        if (!team.isMember(damager.getUniqueId())) return;
        mob.setTarget(damager);
    }
}
