package org.banana_republic.board;

import org.banana_republic.board.building.Building;

public class Intersection {
    private Building building;

    public Building getBuilding() {
        return building;
    }

    public boolean hasBuilding() {
        return building != null;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }
}
