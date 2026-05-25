package org.banana_republic.board;

import java.util.ArrayList;
import java.util.List;

public class Tile {
    private TerrainType type;
    // private ResourceType resource; //TODO: uncomment this
    private List<Intersection> adjTiles;
    private List<Path> adjPath;
    private int token;
    private boolean hasRobber;

    public Tile(TerrainType type, int token){
        this.type = type;
        this.token = token;
        this.adjTiles = new ArrayList<>();
        this.adjPath = new ArrayList<>();
        this.hasRobber = type == TerrainType.DESERT ? true : false;
        // switch (type) { //TODO: uncomment this
        //     case TerrainType.FOREST:
        //         this.resource = ResourceType.WOOD;
        //         break;
        //     case TerrainType.HILL:
        //         this.resource = ResourceType.BRICK;
        //         break;
        //     case TerrainType.FARM:
        //         this.resource = ResourceType.WHEAT;
        //         break;
        //     case TerrainType.MOUNTAIN:
        //         this.resource = ResourceType.ORE;
        //         break;
        //     case TerrainType.BANANA:
        //         this.resource = ResourceType.BANANA;
        //         break;
        //     case TerrainType.DESERT:
        //         this.resource = ResourceType.NONE;
        //         break;
        //     default:
        //         throw new AssertionError();
        // }
    }

}
