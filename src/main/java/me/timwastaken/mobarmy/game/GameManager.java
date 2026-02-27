package me.timwastaken.mobarmy.game;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.arena.ArenaManager;
import me.timwastaken.mobarmy.phases.FightingPhase;
import me.timwastaken.mobarmy.phases.GamePhase;
import me.timwastaken.mobarmy.phases.KillingPhase;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class GameManager {
    private final MobArmy plugin;
    private final ArenaManager arenaManager;
    private GameState currentState;
    private GamePhase currentPhaseHandler;

    // Team management
    private final List<Team> teams;
    private final Map<UUID, Team> playerTeamMap;

    public GameManager(MobArmy plugin) {
        this.plugin = plugin;
        this.arenaManager = new ArenaManager(plugin);
        this.currentState = GameState.WAITING;
        this.teams = new ArrayList<>();
        this.playerTeamMap = new HashMap<>();
    }

    public void startGame(int durationMinutes, int teamSize) {
        if (this.currentState != GameState.WAITING) {
            return;
        }

        // Auto-assign teams before starting
        assignTeams(teamSize);

        if (teams.isEmpty()) {
            // Should theoretically only happen if 0 players online
            plugin.getLogger().warning("No players online to start game.");
            return;
        }

        if (teams.size() < 2) {
            Bukkit.broadcastMessage(ChatColor.RED + "Not enough teams to start! Need at least 2 teams.");
            // We can decide to stop here or proceed. For testing, maybe proceed.
            // But usually, a competition needs 2 sides.
            // Let's allow 1 team for testing purposes but warn.
            Bukkit.broadcastMessage(ChatColor.YELLOW + "Proceeding with single team for testing.");
        }

        this.currentState = GameState.PHASE_1_KILLING;
        this.plugin.getLogger().info("Game started! Phase 1: Killing Phase.");

        broadcastTeamInfo();

        this.currentPhaseHandler = new KillingPhase(this, durationMinutes);
        this.currentPhaseHandler.start();
    }

    public void startGame() {
        startGame(90, 1); // Default to 90 minutes, solo teams
    }

    public void stopGame() {
        this.currentState = GameState.ENDING;
        this.plugin.getLogger().info("Game stopped.");

        if (this.currentPhaseHandler != null) {
            this.currentPhaseHandler.end();
            this.currentPhaseHandler = null;
        }

        this.teams.clear();
        this.playerTeamMap.clear();
        this.currentState = GameState.WAITING;
    }

    public void advancePhase() {
        if (this.currentPhaseHandler != null) {
            this.currentPhaseHandler.end();
        }

        if (this.currentState == GameState.PHASE_1_KILLING) {
            this.currentState = GameState.PHASE_2_FIGHTING;
            this.plugin.getLogger().info("Phase 2 started! Fighting Phase.");

            this.currentPhaseHandler = new FightingPhase(this);
            this.currentPhaseHandler.start();

        } else if (this.currentState == GameState.PHASE_2_FIGHTING) {
            stopGame();
        }
    }

    public GameState getCurrentState() {
        return currentState;
    }

    public void addMobSnapshot(UUID playerUUID, EntitySnapshot snapshot) {
        Team team = playerTeamMap.get(playerUUID);
        if (team != null) {
            team.addMob(snapshot);
        }
    }

    public List<EntitySnapshot> getTeamCollectedMobs(Team team) {
        return team != null ? team.getCollectedMobs() : new ArrayList<>();
    }

    public MobArmy getPlugin() {
        return plugin;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }
    
    public Team getTeam(UUID playerUUID) {
        return playerTeamMap.get(playerUUID);
    }
    
    public List<Team> getTeams() {
        return new ArrayList<>(teams);
    }

    private void assignTeams(int teamSize) {
        teams.clear();
        playerTeamMap.clear();

        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.isEmpty()) return;

        Collections.shuffle(players);

        // Logic: Try to fill teams up to teamSize
        // Example: 5 players, size 2 -> [2, 2, 1] (3 teams)
        
        Team currentTeam = null;
        int teamCounter = 1;

        for (Player p : players) {
            if (currentTeam == null || currentTeam.getMembers().size() >= teamSize) {
                currentTeam = new Team("Team " + teamCounter++);
                teams.add(currentTeam);
            }
            
            currentTeam.addMember(p.getUniqueId());
            playerTeamMap.put(p.getUniqueId(), currentTeam);
        }
    }

    private void broadcastTeamInfo() {
        Bukkit.broadcastMessage(ChatColor.GOLD + "=== TEAMS ASSIGNED ===");
        for (Team team : teams) {
            String members = team.getMembers().stream()
                    .map(uuid -> {
                        Player p = Bukkit.getPlayer(uuid);
                        return (p != null) ? p.getName() : "Unknown";
                    })
                    .collect(Collectors.joining(", "));
            Bukkit.broadcastMessage(ChatColor.YELLOW + team.getName() + ": " + ChatColor.WHITE + members);
        }
    }
}
