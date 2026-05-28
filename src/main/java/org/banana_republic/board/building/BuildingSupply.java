package org.banana_republic.board.building;

import java.util.EnumMap;
import java.util.Map;

public class BuildingSupply {

    public static final int MAX_WATCHPOST = 5;
    public static final int MAX_LABORATORY = 4;
    public static final int MAX_PIPE = 15;

    private final Map<BuildingType, Integer> remaining = new EnumMap<>(BuildingType.class);

    public BuildingSupply(){
        remaining.put(BuildingType.WATCHPOST, MAX_WATCHPOST);
        remaining.put(BuildingType.LABORATORY, MAX_LABORATORY);
        remaining.put(BuildingType.TRANSPORT_PIPE, MAX_PIPE);
    }

    public int remaining(BuildingType type){
        return remaining.get(type);
    }

    public boolean canTake(BuildingType type){
        return remaining.get(type) > 0;
    }

    public void take(BuildingType t){
        remaining.merge(t, -1, Integer::sum);
    }

    public void giveBack(BuildingType t){
        remaining.merge(t, 1, Integer::sum);
    }
}
