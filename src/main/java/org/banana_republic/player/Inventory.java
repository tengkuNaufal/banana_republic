package org.banana_republic.player;

import org.banana_republic.resource.ResourceBundle;
import org.banana_republic.resource.ResourceType;

import java.util.EnumMap;
import java.util.Map;

public class Inventory {
    private final EnumMap<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);

    public Inventory(){
        for (ResourceType t : ResourceType.values()) counts.put(t, 0);
    }

    public int get(ResourceType type){
        return counts.get(type);
    }

    public int total(){
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void add(ResourceType type, int count){
        if (count <= 0) return;
        counts.put(type, counts.get(type) + count);
    }

    public void add(ResourceBundle bundle){
        for (Map.Entry<ResourceType, Integer> e : bundle.asMap().entrySet()){
            add(e.getKey(), e.getValue());
        }
    }

    public void remove(ResourceType type, int count){
        counts.merge(type, -count, Integer::sum);
    }

    public boolean canAfford(ResourceBundle cost) {
        for (Map.Entry<ResourceType, Integer> e : cost.asMap().entrySet()) {
            if (counts.get(e.getKey()) < e.getValue()) return false;
        }
        return true;
    }

    public void deduct(ResourceBundle cost) {
        assert canAfford(cost) : "Player cannot afford " + cost;
        for (Map.Entry<ResourceType, Integer> e : cost.asMap().entrySet()) {
            remove(e.getKey(), e.getValue());
        }
    }

    public ResourceBundle asBundle() {
        ResourceBundle.Builder b = new ResourceBundle.Builder();
        for (Map.Entry<ResourceType, Integer> e : counts.entrySet()) {
            if (e.getValue() > 0) b.add(e.getKey(), e.getValue());
        }
        return b.build();
    }
}
