package org.banana_republic.board;

import org.banana_republic.resource.ResourceType;

public final class Tile {
    private HexCoordinate hexCoord;
    private TerrainType type;
    private ResourceType resource;
    private Intersection[] adjIntersections;
    private Path[] adjPath;
    private int token;
    private boolean hasRobber;

    public enum Corner {
        LEFT, TOPLEFT, TOPRIGHT,
        RIGHT, BOTTOMRIGHT, BOTTOMLEFT
    }

    public enum Side {
        TOPLEFT, TOP, TOPRIGHT,
        BOTTOMRIGHT, BOTTOM, BOTTOMLEFT
    }

    public Tile(HexCoordinate hexCoord, TerrainType type, int token){
        this.hexCoord = hexCoord;
        this.type = type;
        this.token = token;
        this.adjIntersections = new Intersection[6];
        this.adjPath = new Path[6];
        this.hasRobber = (type == TerrainType.DESERT);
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

    public HexCoordinate getHexCoordinate(){
        return this.hexCoord;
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

    public void setHasRobber(boolean condition) {
        this.hasRobber = condition;
    }

    public void setIntersection(Corner corner, Intersection intersection){
        this.adjIntersections[corner.ordinal()] = intersection;
    }

    public void setPath(Side side, Path path){
        this.adjPath[side.ordinal()] = path;
    }

    public void setRobber(boolean hasRobber){
        this.hasRobber = hasRobber;
    }
}
