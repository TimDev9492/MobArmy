package me.timwastaken.mobarmy.arena;

import org.bukkit.Location;

public class Arena {
    private final String id;
    private Location playerSpawn;
    private Location mobSpawn;

    public Arena(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public Location getPlayerSpawn() {
        return playerSpawn;
    }

    public void setPlayerSpawn(Location playerSpawn) {
        this.playerSpawn = playerSpawn;
    }

    public Location getMobSpawn() {
        return mobSpawn;
    }

    public void setMobSpawn(Location mobSpawn) {
        this.mobSpawn = mobSpawn;
    }
    
    public boolean isSetup() {
        return playerSpawn != null && mobSpawn != null;
    }
}
