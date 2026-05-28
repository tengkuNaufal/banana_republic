package org.banana_republic.resource;

public enum ResourceType {
    WOOD("Kayu"),
    BRICK("Batu Bata"),
    WHEAT("Gandum"),
    ORE("Bijih"),
    BANANA("Pisang");

    private final String displayName;

    ResourceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
