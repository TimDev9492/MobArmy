package me.timwastaken.mobarmy;

import me.timwastaken.mobarmy.arena.ArenaWorldManager;
import me.timwastaken.mobarmy.commands.TeamCommand;
import me.timwastaken.mobarmy.common.PluginResourceManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class MobArmy extends JavaPlugin {
    private PluginResourceManager resourceManager;
    private me.timwastaken.mobarmy.game.GameManager gameManager;
    private ArenaWorldManager arenaWorldManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // Plugin startup logic
        resourceManager = new PluginResourceManager(this);
        
        // Initialize Arena World Manager and load worlds BEFORE GameManager
        arenaWorldManager = new ArenaWorldManager(this, resourceManager);
        arenaWorldManager.loadWorlds();
        
        gameManager = new me.timwastaken.mobarmy.game.GameManager(this, resourceManager);
        
        resourceManager.registerCommand("mobarmy", new me.timwastaken.mobarmy.commands.MobArmyCommand());
        resourceManager.registerCommand("team", new TeamCommand(this));

        resourceManager.registerEventListener(resourceManager);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (gameManager != null) {
            gameManager.stopGame();
        }
        resourceManager.unregisterTasks();
        resourceManager.unregisterEvents();
        resourceManager.resetPlayerListName();
        
        // Unload worlds last
        resourceManager.unloadAllWorlds();
    }

    public me.timwastaken.mobarmy.game.GameManager getGameManager() {
        return gameManager;
    }
    
    public PluginResourceManager getResourceManager() {
        return resourceManager;
    }
}
