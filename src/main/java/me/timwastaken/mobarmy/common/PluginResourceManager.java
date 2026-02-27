package me.timwastaken.mobarmy.common;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.CommandExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class PluginResourceManager implements Listener {
    private final JavaPlugin plugin;
    private final List<Integer> taskIds;
    private final List<World> loadedWorlds;
    private final Map<OptionalOnlinePlayer, String> playerListNames;

    public PluginResourceManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.taskIds = new ArrayList<>();
        this.loadedWorlds = new ArrayList<>();
        this.playerListNames = new HashMap<>();
    }
    
    public World loadWorld(String name) {
        World world = Bukkit.createWorld(new WorldCreator(name));
        if (world != null) {
            this.loadedWorlds.add(world);
        }
        return world;
    }
    
    public void unloadWorld(World world) {
        if (world == null) return;
        Bukkit.unloadWorld(world, false); // Don't save on unload since we reset every time
        this.loadedWorlds.remove(world);
    }
    
    public void unloadAllWorlds() {
        // Create a copy to avoid ConcurrentModificationException
        for (World world : new ArrayList<>(this.loadedWorlds)) {
            unloadWorld(world);
            
            // Delete the world folder after unloading
            File worldFolder = world.getWorldFolder();
            deleteDirectory(worldFolder);
        }
    }

    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            try {
                Files.walkFileTree(directory.toPath(), new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        Files.delete(file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                        Files.delete(dir);
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to delete directory: " + directory.getAbsolutePath());
                e.printStackTrace();
            }
        }
    }

    public void registerEventListener(Listener listener) {
        this.plugin.getServer().getPluginManager().registerEvents(listener, this.plugin);
    }

    public void registerEventListeners(Listener... listeners) {
        for (Listener listener : listeners) {
            this.registerEventListener(listener);
        }
    }

    public void unregisterEvents() {
        HandlerList.unregisterAll(this.plugin);
    }

    public void registerTask(int taskId) {
        this.taskIds.add(taskId);
    }

    public void runTaskLater(BukkitRunnable runnable, long delay) {
        this.registerTask(runnable.runTaskLater(this.plugin, delay).getTaskId());
    }

    public void runTaskTimerAsynchronously(BukkitRunnable runnable, long delay, long period) {
        this.registerTask(runnable.runTaskTimerAsynchronously(this.plugin, delay, period).getTaskId());
    }

    public void runTaskTimer(BukkitRunnable runnable, long delay, long period) {
        this.registerTask(runnable.runTaskTimer(this.plugin, delay, period).getTaskId());
    }

    public void unregisterTasks() {
        for (int taskId : this.taskIds) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
    }

    public void registerCommand(String commandName, CommandExecutor executor) {
        Optional.ofNullable(this.plugin.getCommand(commandName))
                .ifPresent(command -> command.setExecutor(executor));
    }

    public void setPlayerListName(Player player, String name) {
        OptionalOnlinePlayer p = OptionalOnlinePlayer.of(player);
        playerListNames.put(p, name);
        player.setPlayerListName(name);
    }

    public void resetPlayerListName() {
        Bukkit.getOnlinePlayers().forEach(player -> player.setPlayerListName(player.getName()));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        OptionalOnlinePlayer p = OptionalOnlinePlayer.of(event.getPlayer());
        String listName = playerListNames.get(p);
        if (listName == null) return;
        event.getPlayer().setPlayerListName(listName);
    }
}
