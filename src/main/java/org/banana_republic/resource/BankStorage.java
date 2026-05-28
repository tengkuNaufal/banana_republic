package org.banana_republic.resource;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class BankStorage implements Bank {
    private EnumMap<ResourceType, Integer> stock = new EnumMap<>(ResourceType.class);

    public BankStorage(){
        for (ResourceType t : ResourceType.values()) stock.put(t, INITIAL_PER_TYPE);
    }

    @Override
    public boolean hasResource(ResourceType type, int amount){
        return stock.containsKey(type) && stock.get(type) >= amount;
    }

    @Override
    public void takeResource(ResourceType type, int amount){
        if (hasResource(type, amount)){
            stock.put(type, stock.get(type) - amount);
        }
    }

    @Override
    public void returnResource(ResourceType type, int amount) {
        if (amount <= 0) return;
        int next = stock.get(type) + amount;
        assert next <= INITIAL_PER_TYPE : "Bank cannot exceed initial " + INITIAL_PER_TYPE;
        stock.put(type, Math.min(next, INITIAL_PER_TYPE));
    }

    @Override
    public int getAvailable(ResourceType type){
        return stock.get(type);
    }

    public Map<Object, Integer> distribute(Map<Object, Integer> requests, ResourceType type) {
        Map<Object, Integer> result = new HashMap<>();
        int totalRequest = requests.values().stream().mapToInt(Integer::intValue).sum();
        int available = stock.get(type);

        if (totalRequest <= available) {
            requests.forEach((player, qty) -> {
                if (qty > 0) {
                    takeResource(type, qty);
                    result.put(player, qty);
                }
            });
        } else if (requests.size() == 1) {
            Map.Entry<Object, Integer> only = requests.entrySet().iterator().next();
            int given = Math.min(available, only.getValue());
            if (given > 0) {
                takeResource(type, given);
                result.put(only.getKey(), given);
            }
        }
        return result;
    }
}
