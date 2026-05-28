package org.banana_republic.board.building;

import java.util.Map;

import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class TransportPipe extends Building {
    public static final Map<ResourceType, Integer> COST = Map.of(
            ResourceType.WOOD, 1,
            ResourceType.BRICK, 1
    );

    public TransportPipe(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 0;
    }

    @Override
    public String getBuildingName() {
        return "Transport Pipe";
    }

    @Override
    public Map<ResourceType, Integer> getResourceNeeded() {
        return COST;
    }
}
