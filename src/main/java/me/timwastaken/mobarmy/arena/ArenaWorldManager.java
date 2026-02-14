package me.timwastaken.mobarmy.arena;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.common.PluginResourceManager;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Map;

public class ArenaWorldManager {
    private final MobArmy plugin;
    private final PluginResourceManager resourceManager;

    public ArenaWorldManager(MobArmy plugin, PluginResourceManager resourceManager) {
        this.plugin = plugin;
        this.resourceManager = resourceManager;
    }

    public void loadWorlds() {
        ConfigurationSection config = plugin.getConfig().getConfigurationSection("template-worlds");
        if (config == null) return;

        File serverRoot = Bukkit.getWorldContainer(); // This is typically the server root

        for (String templatePath : config.getKeys(false)) {
            String targetWorldName = config.getString(templatePath);
            if (targetWorldName == null) continue;

            File templateDir = new File(serverRoot, templatePath);
            File targetDir = new File(serverRoot, targetWorldName);

            if (!templateDir.exists() || !templateDir.isDirectory()) {
                plugin.getLogger().warning("Template world directory not found: " + templateDir.getAbsolutePath());
                continue;
            }

            // 1. Delete target if exists (clean state)
            if (targetDir.exists()) {
                plugin.getLogger().info("Deleting existing target world: " + targetWorldName);
                deleteDirectory(targetDir);
            }

            // 2. Copy template to target
            try {
                plugin.getLogger().info("Copying template " + templatePath + " to " + targetWorldName);
                copyDirectory(templateDir, targetDir);
            } catch (IOException e) {
                plugin.getLogger().severe("Failed to copy world template: " + templatePath);
                e.printStackTrace();
                continue;
            }

            // 3. Load the world
            plugin.getLogger().info("Loading world: " + targetWorldName);
            resourceManager.loadWorld(targetWorldName);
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
            }
        }
    }

    private void copyDirectory(File source, File target) throws IOException {
        Path sourcePath = source.toPath();
        Path targetPath = target.toPath();

        Files.walkFileTree(sourcePath, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path relativePath = sourcePath.relativize(dir);
                Path targetDir = targetPath.resolve(relativePath);
                if (!Files.exists(targetDir)) {
                    Files.createDirectories(targetDir);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                // Skip uid.dat to prevent UUID conflicts
                if (file.getFileName().toString().equals("uid.dat")) {
                    return FileVisitResult.CONTINUE;
                }
                
                Path relativePath = sourcePath.relativize(file);
                Path targetFile = targetPath.resolve(relativePath);
                Files.copy(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
