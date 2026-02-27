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
            sender.sendMessage(ChatColor.GRAY + "- " + team.getName() +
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
            if (!sender.hasPermission("mobarmy.player")) {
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
        
        // Use GameManager to update map and team
        gameManager.joinTeam(target.getUniqueId(), team);
        
        sender.sendMessage(ChatColor.GREEN + "Added " + target.getName() + " to " + team.getName());
    }

    private void handleRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
             sender.sendMessage(ChatColor.RED + "Usage: /team remove <team_name> [player_name]");
             return;
        }
        
        String teamName = args[1];
        Player target;

        if (args.length > 2) {
             if (!sender.hasPermission("mobarmy.player")) {
                 sender.sendMessage(ChatColor.RED + "No permission.");
                 return;
             }
             target = Bukkit.getPlayer(args[2]);
        } else {
             if (!(sender instanceof Player)) {
                 sender.sendMessage(ChatColor.RED + "Console must specify a player.");
                 return;
             }
             target = (Player) sender;
        }
        
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found.");
            return;
        }

        Team team = findTeam(teamName);
        if (team == null) {
            sender.sendMessage(ChatColor.RED + "Team not found.");
            return;
        }
        
        if (!team.isMember(target.getUniqueId())) {
             sender.sendMessage(ChatColor.RED + target.getName() + " is not in that team.");
             return;
        }
        
        gameManager.leaveTeam(target.getUniqueId());
        sender.sendMessage(ChatColor.GREEN + "Removed " + target.getName() + " from " + team.getName());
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
