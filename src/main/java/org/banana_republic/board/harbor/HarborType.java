package org.banana_republic.board.harbor;

import java.util.Objects;

import org.banana_republic.resource.ResourceType;

public enum HarborType {
    GENERIC_3_1(null, 3),
    WOOD_2_1(ResourceType.WOOD, 2),
    BRICK_2_1(ResourceType.BRICK, 2),
    WHEAT_2_1(ResourceType.WHEAT, 2),
    ORE_2_1(ResourceType.IRON, 2),
    BANANA_2_1(ResourceType.BANANA, 2);

    private final ResourceType resourceType;
    private final int ratio;

    HarborType(ResourceType resourceType, int ratio) {
        this.resourceType = resourceType;
        this.ratio = ratio;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public int getRatio() {
        return ratio;
    }

    public boolean isGeneric() {
        return resourceType == null;
    }

    public boolean accepts(ResourceType resourceType) {
        Objects.requireNonNull(resourceType, "resource type must not be null");
        return isGeneric() || this.resourceType == resourceType;
    }
}
