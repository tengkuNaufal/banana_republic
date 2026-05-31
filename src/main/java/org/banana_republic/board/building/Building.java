package org.banana_republic.board.building;

import java.util.Map;
import java.util.Objects;

import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public abstract class Building {
    private final Player owner;

    protected Building(Player owner) {
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
    }

    public Player getOwner() {
        return owner;
    }

    public abstract int getVictoryPointValue();

    public abstract String getBuildingName();

    public abstract Map<ResourceType, Integer> getResourceNeeded();
}
