package me.timwastaken.mobarmy.game;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.arena.ArenaManager;
import me.timwastaken.mobarmy.common.PluginResourceManager;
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
    private final PluginResourceManager resourceManager;

    // Team management
    private final List<Team> teams;
    private final Map<UUID, Team> playerTeamMap;

    public GameManager(MobArmy plugin, PluginResourceManager resourceManager) {
        this.plugin = plugin;
        this.resourceManager = resourceManager;
        this.arenaManager = new ArenaManager(plugin);
        this.currentState = GameState.WAITING;
        this.teams = loadTeams();
        this.playerTeamMap = new HashMap<>();
    }
    
    public void joinTeam(UUID playerUUID, Team newTeam) {
        if (newTeam == null) return;
        
        // Leave old team if exists
        Team oldTeam = playerTeamMap.get(playerUUID);
        if (oldTeam != null) {
            oldTeam.removeMember(playerUUID);
        }
        
        newTeam.addMember(playerUUID);
        playerTeamMap.put(playerUUID, newTeam);
        
        Player player = Bukkit.getPlayer(playerUUID);
        if (player != null) {
            updateTabList(player);
        }
    }
    
    public void leaveTeam(UUID playerUUID) {
        Team oldTeam = playerTeamMap.get(playerUUID);
        if (oldTeam != null) {
            oldTeam.removeMember(playerUUID);
            playerTeamMap.remove(playerUUID);
        }

        Player player = Bukkit.getPlayer(playerUUID);
        if (player != null) {
            updateTabList(player);
        }
    }

    public void updateTabList(Player player) {
        Team team = playerTeamMap.get(player.getUniqueId());
        if (team != null) {
            resourceManager.setPlayerListName(player, team.getName() + ChatColor.RESET + ChatColor.DARK_GRAY + " | " + ChatColor.RESET + player.getName());
        } else {
            resourceManager.setPlayerListName(player, player.getName());
        }
    }

    public void startGame(int durationMinutes, int teamSize) {
        if (this.currentState != GameState.WAITING) {
            return;
        }

        teams.removeIf(team -> team.getMembers().isEmpty());

        if (teams.isEmpty()) {
            plugin.getLogger().warning("No teams loaded!");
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

    private List<Team> loadTeams() {
        // Load team templates from config
        List<String> teamTemplates = plugin.getConfig().getStringList("teams");
        if (teamTemplates.isEmpty()) {
            // Fallback if config is broken
            teamTemplates.add("&aTeam 1");
            teamTemplates.add("&cTeam 2");
            teamTemplates.add("&9Team 3");
            teamTemplates.add("&eTeam 4");
        }

        ArrayList<Team> loadedTeams = new ArrayList<>();
        for (String teamTemplate : teamTemplates) {
            loadedTeams.add(new Team(ChatColor.translateAlternateColorCodes('&', teamTemplate)));
        }
        return loadedTeams;
    }

    private void broadcastTeamInfo() {
        Bukkit.broadcastMessage(ChatColor.GOLD + "=== TEAMS ASSIGNED ===");
        for (Team team : teams) {
            if (team.getMembers().isEmpty()) continue;
            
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
