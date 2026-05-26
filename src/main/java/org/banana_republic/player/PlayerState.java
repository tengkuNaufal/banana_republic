package org.banana_republic.player;

import org.banana_republic.board.building.BuildingSupply;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.resource.ResourceType;

import java.util.List;

public class PlayerState implements Player{
    private String name;
    private Inventory resources;
    private List<ExperimentCard> cards;
    private BuildingSupply supply;
    private int usedKnights;
    private int longestRoad;

    public String getName(){
        return name;
    }
    public int getResourceCount(ResourceType type){
        return resources.get(type);
    }

    public void addResource(ResourceType type, int amount){
        resources.add(type, amount);
    }

    public void removeResource(ResourceType type, int amount){
        resources.remove(type, amount);
    }
}
