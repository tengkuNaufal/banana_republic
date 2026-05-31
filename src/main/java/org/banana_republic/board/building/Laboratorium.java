package org.banana_republic.board.building;

import java.util.Map;

import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class Laboratorium extends Building {
    public static final Map<ResourceType, Integer> COST = Map.of(
            ResourceType.IRON, 3,
            ResourceType.WHEAT, 2
    );

    public Laboratorium(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 2;
    }

    @Override
    public String getBuildingName() {
        return "Laboratorium";
    }

    @Override
    public Map<ResourceType, Integer> getResourceNeeded() {
        return COST;
    }
}
