package org.banana_republic.board.building;

import java.util.Map;

import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class WatchPost extends Building {
    public static final Map<ResourceType, Integer> COST = Map.of(
            ResourceType.WOOD, 1,
            ResourceType.BRICK, 1,
            ResourceType.BANANA, 1,
            ResourceType.WHEAT, 1
    );

    public WatchPost(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 1;
    }

    @Override
    public String getBuildingName() {
        return "Watch Post";
    }

    @Override
    public Map<ResourceType, Integer> getResourceNeeded() {
        return COST;
    }
}
