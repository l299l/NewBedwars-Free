package com.l299l.newbedwars.arena.team;

import org.bukkit.Location;

public class TeamBed {
    private final Location location;
    private final Team team;
    private boolean isAlive = true;
    private long brokenAt = -1;

    public TeamBed(Location location, Team team) {
        this.location = location;
        this.team = team;
    }

    public void destroy() {
        if (isAlive) brokenAt = System.currentTimeMillis();
        isAlive = false;
    }

    public boolean isAlive() {
        return isAlive;
    }

    public Location getLocation() {
        return location;
    }

    public Team getTeam() {
        return team;
    }

    public long getBrokenAt() {
        return isAlive ? -1 : brokenAt;
    }

    public void respawn() {
        isAlive = true;
        brokenAt = -1;
    }

}
