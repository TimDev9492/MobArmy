package me.timwastaken.mobarmy.game;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.arena.ArenaManager;
import me.timwastaken.mobarmy.phases.FightingPhase;
import me.timwastaken.mobarmy.phases.GamePhase;
import me.timwastaken.mobarmy.phases.KillingPhase;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntitySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GameManager {
    private final MobArmy plugin;
    private final ArenaManager arenaManager;
    private GameState currentState;
    private final Map<UUID, List<EntitySnapshot>> collectedMobs;
    private GamePhase currentPhaseHandler;

    public GameManager(MobArmy plugin) {
        this.plugin = plugin;
        this.arenaManager = new ArenaManager(plugin);
        this.currentState = GameState.WAITING;
        this.collectedMobs = new HashMap<>();
    }

    public void startGame(int durationMinutes) {
        if (this.currentState != GameState.WAITING) {
            return;
        }
        this.currentState = GameState.PHASE_1_KILLING;
        this.plugin.getLogger().info("Game started! Phase 1: Killing Phase.");
        
        this.currentPhaseHandler = new KillingPhase(this, durationMinutes);
        this.currentPhaseHandler.start();
    }
    
    public void startGame() {
        startGame(90); // Default to 90 minutes
    }

    public void stopGame() {
        this.currentState = GameState.ENDING;
        this.plugin.getLogger().info("Game stopped.");
        
        if (this.currentPhaseHandler != null) {
            this.currentPhaseHandler.end();
            this.currentPhaseHandler = null;
        }
        
        this.collectedMobs.clear();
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
        this.collectedMobs.computeIfAbsent(playerUUID, k -> new ArrayList<>()).add(snapshot);
    }
    
    public List<EntitySnapshot> getCollectedMobs(UUID playerUUID) {
        return this.collectedMobs.getOrDefault(playerUUID, new ArrayList<>());
    }
    
    public MobArmy getPlugin() {
        return plugin;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }
}
