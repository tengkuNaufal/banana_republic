package org.banana_republic.board;

import java.util.ArrayList;
import java.util.List;

import org.banana_republic.board.building.Building;
import org.banana_republic.board.harbor.Harbor;

public class Intersection {
    private List<Tile> adjTiles;
    private List<Path> adjPath;
    private List<Intersection> adjIntersection;
    private Building building;
    private Harbor harbor;

    public Intersection() {
        this.adjTiles = new ArrayList<>();
        this.adjPath = new ArrayList<>();
        this.adjIntersection = new ArrayList<>();
        this.building = null;
        this.harbor = null;
    }

    public Building getBuilding() {
        return building;
    }

    public boolean hasBuilding() {
        return building != null;
    }

    public Harbor getHarbor() {
        return harbor;
    }

    public List<Tile> getAdjTiles() {
        return adjTiles;
    }

    public List<Path> getAdjPath() {
        return adjPath;
    }

    public List<Intersection> getAdjIntersection() {
        return adjIntersection;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public void setHarbor(Harbor harbor) {
        this.harbor = harbor;
    }

    public void setAdjTiles(List<Tile> adjTiles) {
        this.adjTiles = adjTiles;
    }

    public void setAdjPath(List<Path> adjPath) {
        this.adjPath = adjPath;
    }

    public void setAdjIntersection(List<Intersection> adjIntersection) {
        this.adjIntersection = adjIntersection;
    }
}
