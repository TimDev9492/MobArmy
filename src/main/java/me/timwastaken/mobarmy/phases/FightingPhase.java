package me.timwastaken.mobarmy.phases;

import me.timwastaken.mobarmy.arena.Arena;
import me.timwastaken.mobarmy.game.ArenaSession;
import me.timwastaken.mobarmy.game.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FightingPhase extends GamePhase implements Listener {

    private final Map<UUID, ArenaSession> sessions;
    private BukkitRunnable gameLoop;

    public FightingPhase(GameManager gameManager) {
        super(gameManager);
        this.sessions = new HashMap<>();
    }

    @Override
    public void start() {
        gameManager.getPlugin().getServer().getPluginManager().registerEvents(this, gameManager.getPlugin());
        
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        List<String> arenaIds = new ArrayList<>(gameManager.getArenaManager().getAllArenaIds());
        
        if (arenaIds.size() < players.size()) {
            gameManager.getPlugin().getLogger().warning("Not enough arenas for all players! Some players will not participate.");
            Bukkit.broadcastMessage(ChatColor.RED + "Error: Not enough arenas configured!");
        }

        for (int i = 0; i < players.size(); i++) {
            if (i >= arenaIds.size()) break;
            
            Player p = players.get(i);
            String arenaId = arenaIds.get(i);
            Arena arena = gameManager.getArenaManager().getArena(arenaId);
            
            if (arena == null || !arena.isSetup()) {
                p.sendMessage(ChatColor.RED + "Arena " + arenaId + " is not set up correctly!");
                continue;
            }

            // Create opponents list (everyone except self)
            List<UUID> opponents = new ArrayList<>();
            for (Player other : players) {
                if (!other.getUniqueId().equals(p.getUniqueId())) {
                    opponents.add(other.getUniqueId());
                }
            }
            // Shuffle for random order
            Collections.shuffle(opponents);

            ArenaSession session = new ArenaSession(gameManager, p, arena, opponents);
            sessions.put(p.getUniqueId(), session);
            gameManager.getPlugin().getServer().getPluginManager().registerEvents(session, gameManager.getPlugin());
            
            // Prep player
            p.setGameMode(GameMode.SURVIVAL);
            p.setHealth(20.0);
            p.setFoodLevel(20);
            session.start();
        }

        startGameLoop();
    }

    @Override
    public void end() {
        if (gameLoop != null && !gameLoop.isCancelled()) {
            gameLoop.cancel();
        }
        
        for (ArenaSession session : sessions.values()) {
            session.cleanup();
        }
        sessions.clear();
        
        EntityDeathEvent.getHandlerList().unregister(this);
        PlayerDeathEvent.getHandlerList().unregister(this);
        PlayerRespawnEvent.getHandlerList().unregister(this);
    }

    private void startGameLoop() {
        gameLoop = new BukkitRunnable() {
            @Override
            public void run() {
                for (ArenaSession session : sessions.values()) {
                    session.tick();
                }
            }
        };
        gameLoop.runTaskTimer(gameManager.getPlugin(), 0L, 1L);
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        // Find which session this mob belonged to
        for (ArenaSession session : sessions.values()) {
            if (session.isMobInSession(event.getEntity().getUniqueId())) {
                session.removeMob(event.getEntity().getUniqueId());
                // Drop nothing to keep arena clean? Or let drops happen.
                // event.getDrops().clear(); 
                break;
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player p = event.getEntity();
        if (sessions.containsKey(p.getUniqueId())) {
            event.setDeathMessage(null);
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        if (sessions.containsKey(p.getUniqueId())) {
            ArenaSession session = sessions.get(p.getUniqueId());
            event.setRespawnLocation(session.getArena().getPlayerSpawn());
            
            // Re-equip or reset stats if needed after respawn
            new BukkitRunnable() {
                @Override
                public void run() {
                    p.setHealth(20.0);
                    p.setFoodLevel(20);
                }
            }.runTaskLater(gameManager.getPlugin(), 1L);
        }
    }
}
