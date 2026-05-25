package org.banana_republic.board;

import java.util.ArrayList;
import java.util.List;

public class Tile {
    private Terrain type;
    private List<Intersection> adjTiles;
    private List<Path> adjPath;
    private int token;
    private boolean hasRobber;

    public Tile(Terrain type, int token){
        this.type = type;
        this.token = token;
        this.adjTiles = new ArrayList<>();
        this.adjPath = new ArrayList<>();
        this.hasRobber = type == null ? true : false; //TODO: ubah null menjadi tipe terrain gurun
    }

}
