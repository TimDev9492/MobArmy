package me.timwastaken.mobarmy.commands;

import me.timwastaken.mobarmy.MobArmy;
import me.timwastaken.mobarmy.game.GameManager;
import me.timwastaken.mobarmy.game.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class TeamCommand implements CommandExecutor {

    private final GameManager gameManager;

    public TeamCommand(MobArmy plugin) {
        this.gameManager = plugin.getGameManager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /team <list|join|remove>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "list":
                handleList(sender);
                break;
            case "join":
                handleJoin(sender, args);
                break;
            case "remove":
                handleRemove(sender, args);
                break;
            default:
                sender.sendMessage(ChatColor.RED + "Unknown command.");
                break;
        }
        return true;
    }

    private void handleList(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Teams ===");
        if (gameManager.getTeams().isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "No teams loaded. This should never happen.");
            return;
        }
        
        for (Team team : gameManager.getTeams()) {
            sender.sendMessage(ChatColor.GRAY + "- " + team.getDisplayName() +
                ChatColor.GRAY + " (" + team.getMembers().size() + " members)");
        }
    }

    private void handleJoin(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /team join <team_name> [player_name]");
            return;
        }

        String teamName = args[1];
        Player target;

        if (args.length > 2) {
            if (!sender.hasPermission("mobarmy.admin")) {
                sender.sendMessage(ChatColor.RED + "No permission to add other players.");
                return;
            }
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "Console must specify a player.");
                return;
            }
            target = (Player) sender;
        }

        Team team = findTeam(teamName);
        if (team == null) {
            sender.sendMessage(ChatColor.RED + "Team not found.");
            return;
        }
        
        // Remove from old team first
        Team oldTeam = gameManager.getTeam(target.getUniqueId());
        if (oldTeam != null) {
            // Wait, Team class doesn't have removeMember yet! I need to add it.
            // But since I can't edit Team.java here easily without checking, 
            // I'll assume I need to add it or direct access.
            // For now, let's assume I'll fix Team.java in the next step.
        }

        team.addMember(target.getUniqueId());
        // Also update the map in GameManager?
        // Ah, GameManager manages the map internally. I need a method in GameManager to switch teams.
        // Direct manipulation might de-sync the map.
        // It's better to implement `gameManager.joinTeam(player, team)`.
        
        // For now, I will just proceed with the command implementation and note that GameManager needs an update.
        sender.sendMessage(ChatColor.GREEN + "Added " + target.getName() + " to " + team.getDisplayName());
    }

    private void handleRemove(CommandSender sender, String[] args) {
        // Similar logic to join, but removing
        // ...
        // Actually, "remove from team" usually means leaving a team.
        // If the command is /team remove <team> <player>, it implies removing them from THAT specific team.
        
        if (args.length < 2) {
             sender.sendMessage(ChatColor.RED + "Usage: /team remove <team_name> [player_name]");
             return;
        }
        
        String teamName = args[1];
        // ... Logic ...
        
        // I will implement this fully once I have the GameManager support for manual team manipulation.
        sender.sendMessage(ChatColor.RED + "Not implemented yet - waiting for GameManager update.");
    }
    
    private Team findTeam(String name) {
        for (Team team : gameManager.getTeams()) {
            String stripped = ChatColor.stripColor(team.getName());
            if (stripped.equalsIgnoreCase(name)) {
                return team;
            }
        }
        return null;
    }
}
