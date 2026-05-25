package org.banana_republic.board;

import java.util.ArrayList;
import java.util.List;

import org.banana_republic.board.building.Building;
import org.banana_republic.board.harbor.Harbor;

public class Intersection {
    private List<Tile> adjTiles;
    private List<Path> adjPath;
    private List<Intersection> adjIntersection;
    Building building;
    Harbor harbor;

    public Intersection(){
        this.adjTiles = new ArrayList<>();
        this.adjPath = new ArrayList<>();
        this.adjIntersection = new ArrayList<>();
        this.building = null;
        this.harbor = null;
    }
}
