package org.banana_republic.board;

import org.banana_republic.resource.ResourceType;

public final class Tile {
    private TerrainType type;
    private ResourceType resource;
    private Intersection[] adjIntersections;
    private Path[] adjPath;
    private int token;
    private boolean hasRobber;

    public enum Corner {
        UP, RIGHTUP, RIGHTDOWN,
        DOWN, LEFTDOWN, LEFTUP
    }

    public enum Side {
        RIGHTUP, RIGHT, RIGHTDOWN,
        LEFTDOWN, LEFT, LEFTUP
    }

    public Tile(TerrainType type, int token){
        this.type = type;
        this.token = token;
        this.adjIntersections = new Intersection[6];
        this.adjPath = new Path[6];
        this.hasRobber = (type == TerrainType.DESERT ? true : false);
        switch (type) {
            case TerrainType.FOREST:
                this.resource = ResourceType.WOOD;
                break;
            case TerrainType.HILL:
                this.resource = ResourceType.BRICK;
                break;
            case TerrainType.FARM:
                this.resource = ResourceType.WHEAT;
                break;
            case TerrainType.MOUNTAIN:
                this.resource = ResourceType.IRON;
                break;
            case TerrainType.BANANA:
                this.resource = ResourceType.BANANA;
                break;
            case TerrainType.DESERT:
                this.resource = null;
                break;
            default:
                throw new AssertionError();
        }
    }

    public TerrainType getType(){
        return this.type;
    }

    public ResourceType getResource(){
        return this.resource;
    } 

    public int getToken(){
        return this.token;
    }

    public Intersection getIntersection(Corner corner){
        return this.adjIntersections[corner.ordinal()];
    }
    
    public Path getPath(Side side){
        return this.adjPath[side.ordinal()];
    }

    public Intersection[] getAdjIntersections() {
        return this.adjIntersections;
    }

    public Path[] getAdjPath() {
        return this.adjPath;
    }

    public boolean hasRobber() {
        return this.hasRobber;
    }
}
