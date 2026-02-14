package me.timwastaken.mobarmy.arena;

import me.timwastaken.mobarmy.MobArmy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

public class ArenaManager {
    private final MobArmy plugin;
    private final Map<String, Arena> arenas;
    private final File arenasFolder;

    public ArenaManager(MobArmy plugin) {
        this.plugin = plugin;
        this.arenas = new HashMap<>();
        this.arenasFolder = new File(plugin.getDataFolder(), "arenas");
        
        if (!arenasFolder.exists()) {
            arenasFolder.mkdirs();
        }
        
        loadArenas();
    }

    public void loadArenas() {
        arenas.clear();
        File[] files = arenasFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        
        if (files == null) return;
        
        for (File file : files) {
            String id = file.getName().replace(".yml", "");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            
            Arena arena = new Arena(id);
            arena.setPlayerSpawn(loadLocation(config.getConfigurationSection("player-spawn")));
            arena.setMobSpawn(loadLocation(config.getConfigurationSection("mob-spawn")));
            
            if (arena.isSetup()) {
                arenas.put(id, arena);
                plugin.getLogger().info("Loaded arena: " + id);
            } else {
                System.out.println(arena);
                plugin.getLogger().warning("Arena " + id + " loaded but is missing spawn points or world not loaded!");
                // Still add it so it can be fixed
                arenas.put(id, arena);
            }
        }
    }

    public void saveArena(Arena arena) {
        File file = new File(arenasFolder, arena.getId() + ".yml");
        YamlConfiguration config = new YamlConfiguration();
        
        config.set("id", arena.getId());
        saveLocation(config.createSection("player-spawn"), arena.getPlayerSpawn());
        saveLocation(config.createSection("mob-spawn"), arena.getMobSpawn());
        
        try {
            config.save(file);
            arenas.put(arena.getId(), arena);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save arena " + arena.getId(), e);
        }
    }
    
    public Arena getArena(String id) {
        return arenas.get(id);
    }
    
    public Arena getOrCreateArena(String id) {
        return arenas.computeIfAbsent(id, Arena::new);
    }
    
    public Set<String> getAllArenaIds() {
        return arenas.keySet();
    }

    private void saveLocation(ConfigurationSection section, Location loc) {
        if (loc == null) return;
        section.set("world", loc.getWorld().getName());
        section.set("x", loc.getX());
        section.set("y", loc.getY());
        section.set("z", loc.getZ());
        section.set("yaw", loc.getYaw());
        section.set("pitch", loc.getPitch());
    }

    private Location loadLocation(ConfigurationSection section) {
        if (section == null) return null;
        String worldName = section.getString("world");
        if (worldName == null) return null;
        
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            plugin.getLogger().warning("World '" + worldName + "' not found for arena spawn point!");
            return null; // World might not be loaded yet or invalid
        }
        
        double x = section.getDouble("x");
        double y = section.getDouble("y");
        double z = section.getDouble("z");
        float yaw = (float) section.getDouble("yaw");
        float pitch = (float) section.getDouble("pitch");
        
        return new Location(world, x, y, z, yaw, pitch);
    }
}
