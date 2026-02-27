package me.timwastaken.mobarmy.game;

import org.bukkit.Bukkit;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class Team {
    private final UUID id;
    private final String name;
    private final List<UUID> members;
    private final List<EntitySnapshot> collectedMobs;

    public Team(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.members = new ArrayList<>();
        this.collectedMobs = new ArrayList<>();
    }

    public void addMember(UUID playerUUID) {
        if (!members.contains(playerUUID)) {
            members.add(playerUUID);
        }
    }
    
    public void removeMember(UUID playerUUID) {
        members.remove(playerUUID);
    }

    public void addMob(EntitySnapshot snapshot) {
        collectedMobs.add(snapshot);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<UUID> getMembers() {
        return new ArrayList<>(members);
    }

    public List<Player> getOnlineMembers() {
        return members.stream()
                .map(Bukkit::getPlayer)
                .filter(p -> p != null && p.isOnline())
                .collect(Collectors.toList());
    }

    public List<EntitySnapshot> getCollectedMobs() {
        return new ArrayList<>(collectedMobs);
    }

    public boolean isMember(UUID playerUUID) {
        return members.contains(playerUUID);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Team team = (Team) o;
        return Objects.equals(id, team.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
