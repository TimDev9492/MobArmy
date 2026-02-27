package me.timwastaken.mobarmy.commands;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.arena.Arena;
import me.timwastaken.mobarmy.game.GameManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class MobArmyCommand implements CommandExecutor {

    private final MobArmy plugin;
    private final GameManager gameManager;

    public MobArmyCommand() {
        this.plugin = JavaPlugin.getPlugin(MobArmy.class);
        this.gameManager = plugin.getGameManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /mobarmy <start|stop|setarena>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "start":
                handleStart(sender, args);
                break;
            case "stop":
                handleStop(sender);
                break;
            case "setarena":
                handleSetArena(sender, args);
                break;
            default:
                sender.sendMessage(ChatColor.RED + "Unknown command.");
                break;
        }
        return true;
    }

    private void handleStart(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mobarmy.admin")) {
            sender.sendMessage(ChatColor.RED + "No permission.");
            return;
        }
        
        int duration = 90;
        int teamSize = 1;
        
        if (args.length > 1) {
            try {
                duration = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Invalid duration. Using default 90 minutes.");
            }
        }
        
        if (args.length > 2) {
            try {
                teamSize = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Invalid team size. Using default 1 (Solo).");
            }
        }
        
        gameManager.startGame(duration, teamSize);
        sender.sendMessage(ChatColor.GREEN + "Game started! Phase 1: " + duration + "m, Team Size: " + teamSize);
    }

    private void handleStop(CommandSender sender) {
        if (!sender.hasPermission("mobarmy.admin")) {
            sender.sendMessage(ChatColor.RED + "No permission.");
            return;
        }
        gameManager.stopGame();
        sender.sendMessage(ChatColor.YELLOW + "Game stopped.");
    }

    private void handleSetArena(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return;
        }

        if (!player.hasPermission("mobarmy.admin")) {
            player.sendMessage(ChatColor.RED + "No permission.");
            return;
        }

        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "Usage: /mobarmy setarena <id> <player|mob>");
            return;
        }

        String id = args[1];
        String type = args[2].toLowerCase();

        Arena arena = gameManager.getArenaManager().getOrCreateArena(id);

        if (type.equals("player")) {
            arena.setPlayerSpawn(player.getLocation());
            player.sendMessage(ChatColor.GREEN + "Set player spawn for Arena " + id);
        } else if (type.equals("mob")) {
            arena.setMobSpawn(player.getLocation());
            player.sendMessage(ChatColor.GREEN + "Set mob spawn for Arena " + id);
        } else {
            player.sendMessage(ChatColor.RED + "Invalid type. Use 'player' or 'mob'.");
            return;
        }
        
        gameManager.getArenaManager().saveArena(arena);
    }
}
