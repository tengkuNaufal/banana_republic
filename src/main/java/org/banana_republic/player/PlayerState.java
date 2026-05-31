package org.banana_republic.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.banana_republic.board.building.BuildingSupply;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.resource.ResourceType;

public class PlayerState implements Player{
    private final String name;
    private final Inventory resources;
    private final List<ExperimentCard> cards;
    private final BuildingSupply supply;
    private int usedKnights;
    private int longestRoad;

    public PlayerState(String name){
        this.name = Objects.requireNonNull(name);
        this.resources = new Inventory();
        this.cards = new ArrayList<>();
        this.supply = new BuildingSupply();
    }

    @Override
    public String getName(){
        return name;
    }

    @Override
    public int getResourceCount(ResourceType type){
        return resources.get(type);
    }

    @Override
    public void addResource(ResourceType type, int amount){
        resources.add(type, amount);
    }

    @Override
    public void removeResource(ResourceType type, int amount){ resources.remove(type, amount); }

    public int getRemaining(BuildingType type){ return supply.remaining(type); }
    public void takeBuilding(BuildingType type){ supply.take(type); }
    public void giveBackBuilding(BuildingType type){ supply.giveBack(type); }

    public List<ExperimentCard> getCards(){ return Collections.unmodifiableList(cards); }
    public void addCard(ExperimentCard c){ cards.add(Objects.requireNonNull(c)); }
    public boolean removeCard(ExperimentCard c){ return cards.remove(c); }

    public int getUsedKnights(){ return usedKnights; }
    public void incrementUsedKnights(){ usedKnights++; }

    public int getLongestRoad(){ return longestRoad; }
    public void updateLongestRoad(int l){
        if (l < 0) {
            throw new IllegalArgumentException();
        }
        this.longestRoad = l;
    }

}
