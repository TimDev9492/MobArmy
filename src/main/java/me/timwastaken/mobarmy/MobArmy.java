package me.timwastaken.mobarmy;

import me.timwastaken.mobarmy.common.PluginResourceManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class MobArmy extends JavaPlugin {
    private PluginResourceManager resourceManager;
    private me.timwastaken.mobarmy.game.GameManager gameManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        resourceManager = new PluginResourceManager(this);
        gameManager = new me.timwastaken.mobarmy.game.GameManager(this);
        
        resourceManager.registerCommand("mobarmy", new me.timwastaken.mobarmy.commands.MobArmyCommand());
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (gameManager != null) {
            gameManager.stopGame();
        }
        resourceManager.unregisterTasks();
        resourceManager.unregisterEvents();
    }

    public me.timwastaken.mobarmy.game.GameManager getGameManager() {
        return gameManager;
    }
}
