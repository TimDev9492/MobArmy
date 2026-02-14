package me.timwastaken.mobarmy.phases;

import me.timwastaken.mobarmy.game.GameManager;
import me.timwastaken.mobarmy.game.GameState;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class KillingPhase extends GamePhase implements Listener {

    private BukkitRunnable timerTask;
    private int secondsRemaining;
    private final int phaseDurationSeconds;

    public KillingPhase(GameManager gameManager, int durationMinutes) {
        super(gameManager);
        this.phaseDurationSeconds = durationMinutes * 60;
    }

    @Override
    public void start() {
        this.secondsRemaining = phaseDurationSeconds;
        
        // Register listener
        gameManager.getPlugin().getServer().getPluginManager().registerEvents(this, gameManager.getPlugin());

        // Reset world and players
        resetWorldAndPlayers();

        // Start Timer
        startTimer();
    }

    @Override
    public void end() {
        if (timerTask != null && !timerTask.isCancelled()) {
            timerTask.cancel();
        }
        EntityDeathEvent.getHandlerList().unregister(this);
    }

    private void resetWorldAndPlayers() {
        // Reset time to 0 (Day)
        World world = Bukkit.getWorlds().get(0); // Default world
        if (world != null) {
            world.setTime(0);
            world.setStorm(false);
            world.setThundering(false);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setGameMode(GameMode.SURVIVAL);
            player.setHealth(20.0);
            player.setFoodLevel(20);
            player.setSaturation(20);
            player.setExhaustion(0);
            player.getInventory().clear();
            player.setLevel(0);
            player.setExp(0);
            
            // Optional: Teleport to world spawn or spread players
            if (world != null) {
                player.teleport(world.getSpawnLocation());
            }
        }
    }

    private void startTimer() {
        timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (gameManager.getCurrentState() != GameState.PHASE_1_KILLING) {
                    this.cancel();
                    return;
                }

                if (secondsRemaining <= 0) {
                    this.cancel();
                    gameManager.advancePhase();
                    return;
                }

                updateActionBar();
                secondsRemaining--;
            }
        };
        timerTask.runTaskTimer(gameManager.getPlugin(), 0L, 20L);
    }

    private void updateActionBar() {
        int hours = secondsRemaining / 3600;
        int minutes = (secondsRemaining % 3600) / 60;
        int seconds = secondsRemaining % 60;

        String timeString = String.format("%02d:%02d:%02d", hours, minutes, seconds);
        String message = ChatColor.GRAY + "Phase 1 Ends in: " + ChatColor.YELLOW + timeString;

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) return;
        
        // Ignore players killing players
        if (entity instanceof Player) return;

        // Capture snapshot and store it
        gameManager.addMobSnapshot(killer.getUniqueId(), entity.createSnapshot());
    }
}
