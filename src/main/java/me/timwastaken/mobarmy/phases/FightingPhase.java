package me.timwastaken.mobarmy.phases;

import me.timwastaken.mobarmy.arena.Arena;
import me.timwastaken.mobarmy.game.ArenaSession;
import me.timwastaken.mobarmy.game.GameManager;
import me.timwastaken.mobarmy.game.Team;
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

import java.util.*;

public class FightingPhase extends GamePhase implements Listener {

    private final Map<UUID, ArenaSession> teamSessions; // Map TeamUUID -> Session
    private BukkitRunnable gameLoop;

    public FightingPhase(GameManager gameManager) {
        super(gameManager);
        this.teamSessions = new HashMap<>();
    }

    @Override
    public void start() {
        gameManager.getPlugin().getServer().getPluginManager().registerEvents(this, gameManager.getPlugin());
        
        List<Team> teams = gameManager.getTeams();
        List<String> arenaIds = new ArrayList<>(gameManager.getArenaManager().getAllArenaIds());
        
        if (arenaIds.size() < teams.size()) {
            gameManager.getPlugin().getLogger().warning("Not enough arenas for all teams!");
            Bukkit.broadcastMessage(ChatColor.RED + "Error: Not enough arenas configured for " + teams.size() + " teams!");
        }

        for (int i = 0; i < teams.size(); i++) {
            if (i >= arenaIds.size()) break;
            
            Team team = teams.get(i);
            String arenaId = arenaIds.get(i);
            Arena arena = gameManager.getArenaManager().getArena(arenaId);
            
            if (arena == null || !arena.isSetup()) {
                team.getOnlineMembers().forEach(p -> p.sendMessage(ChatColor.RED + "Arena " + arenaId + " is not set up correctly!"));
                continue;
            }

            // Create opponents list (all other teams)
            List<Team> opponentTeams = new ArrayList<>(teams);
            opponentTeams.remove(team);
            Collections.shuffle(opponentTeams);

            ArenaSession session = new ArenaSession(gameManager, team, arena, opponentTeams);
            teamSessions.put(team.getId(), session);
            gameManager.getPlugin().getServer().getPluginManager().registerEvents(session, gameManager.getPlugin());
            
            // Prep players
            for (Player p : team.getOnlineMembers()) {
                p.setGameMode(GameMode.SURVIVAL);
                p.setHealth(20.0);
                p.setSaturation(5);
                p.setFoodLevel(20);
                p.getInventory().clear();
            }
            session.start();
        }

        startGameLoop();
    }

    @Override
    public void end() {
        if (gameLoop != null && !gameLoop.isCancelled()) {
            gameLoop.cancel();
        }
        
        for (ArenaSession session : teamSessions.values()) {
            session.cleanup();
        }
        teamSessions.clear();
        
        EntityDeathEvent.getHandlerList().unregister(this);
        PlayerDeathEvent.getHandlerList().unregister(this);
        PlayerRespawnEvent.getHandlerList().unregister(this);
    }

    private void startGameLoop() {
        gameLoop = new BukkitRunnable() {
            @Override
            public void run() {
                for (ArenaSession session : teamSessions.values()) {
                    session.tick();
                }
            }
        };
        gameLoop.runTaskTimer(gameManager.getPlugin(), 0L, 1L);
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        // Find which session this mob belonged to
        for (ArenaSession session : teamSessions.values()) {
            if (session.isMobInSession(event.getEntity().getUniqueId())) {
                session.removeMob(event.getEntity().getUniqueId());
                break;
            }
        }
    }

//    @EventHandler
//    public void onPlayerDeath(PlayerDeathEvent event) {
//        Player p = event.getEntity();
//        Team team = gameManager.getTeam(p.getUniqueId());
//
//        if (team != null && teamSessions.containsKey(team.getId())) {
//            event.setDeathMessage(null);
//            event.getDrops().clear();
//            event.setDroppedExp(0);
//        }
//    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        Team team = gameManager.getTeam(p.getUniqueId());

        if (team != null && teamSessions.containsKey(team.getId())) {
            ArenaSession session = teamSessions.get(team.getId());
            event.setRespawnLocation(session.getArena().getPlayerSpawn());
            
            // Re-equip or reset stats if needed after respawn
            new BukkitRunnable() {
                @Override
                public void run() {
                    p.setHealth(20.0);
                    p.setFoodLevel(20);
                    p.setSaturation(5);
                }
            }.runTaskLater(gameManager.getPlugin(), 1L);
        }
    }
}
