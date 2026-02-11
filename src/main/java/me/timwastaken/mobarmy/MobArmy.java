package me.timwastaken.mobarmy;

import me.timwastaken.mobarmy.common.PluginResourceManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class MobArmy extends JavaPlugin {
    private PluginResourceManager resourceManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        resourceManager = new PluginResourceManager(this);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        resourceManager.unregisterTasks();
        resourceManager.unregisterEvents();
    }
}
