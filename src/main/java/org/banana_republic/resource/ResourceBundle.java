package org.banana_republic.resource;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class ResourceBundle {

    private final Map<ResourceType, Integer> resources;

    private ResourceBundle(Map<ResourceType, Integer> resources){
        EnumMap<ResourceType, Integer> safe = new EnumMap<>(ResourceType.class);

        for (ResourceType t : ResourceType.values()) safe.put(t, 0);

        resources.forEach((k, v) -> {
            if (v != null && v > 0) safe.put(k, v);
        });

        this.resources = Collections.unmodifiableMap(safe);
    }

    public static ResourceBundle empty() {
        return new ResourceBundle(new EnumMap<>(ResourceType.class));
    }

    public static ResourceBundle of(ResourceType t, int count){
        EnumMap<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);
        map.put(t, count);
        return new ResourceBundle(map);
    }

    public int get(ResourceType type){
        return resources.getOrDefault(type, 0);
    }

    public int total() {
        return resources.values().stream().mapToInt(Integer::intValue).sum();
    }

    public ResourceBundle add(ResourceBundle other){
        EnumMap<ResourceType, Integer> result = new EnumMap<>(ResourceType.class);
        for (ResourceType t : ResourceType.values()){
            result.put(t, this.get(t) + other.get(t));
        }
        return new ResourceBundle(result);
    }

    public ResourceBundle subtract(ResourceBundle other){
        EnumMap<ResourceType, Integer> result = new EnumMap<>(ResourceType.class);
        for (ResourceType t : ResourceType.values()){
            result.put(t, this.get(t) - other.get(t));
        }
        return new ResourceBundle(result);
    }

    public boolean contains(ResourceBundle other){
        for (ResourceType t : ResourceType.values()){
            if (this.get(t) < other.get(t)) return false;
        }
        return true;
    }

    public Map<ResourceType, Integer> asMap(){
        return resources;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (ResourceType t : ResourceType.values()) {
            int v = get(t);
            if (v > 0) {
                if (!first) sb.append(", ");
                sb.append(t.name()).append("=").append(v);
                first = false;
            }
        }
        return sb.append("}").toString();
    }

    public static class Builder {
        private final EnumMap<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);

        public Builder add(ResourceType type, int amount) {
            map.merge(type, amount, Integer::sum);
            return this;
        }

        public ResourceBundle build() {
            return new ResourceBundle(map);
        }
    }
}
