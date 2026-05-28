package org.banana_republic.board;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.banana_republic.board.harbor.Harbor;

public final class Board {
    private Map<HexCoordinate, Tile> tiles;
    private List<Intersection> intersections;
    private List<Path> paths;
    private List<Harbor> harbors;
    private Tile robberTile;

    public Board(List<Tile> tileDefinitions){
        for (Tile tile : tileDefinitions){
            if (this.tiles.containsKey(tile.getHexCoordinate())){
                throw new IllegalArgumentException("Tile untuk kordinat yang sama terdefinisi dua kali");
            }

            this.tiles.put(tile.getHexCoordinate(), tile);
            if (tile.hasRobber()){
                robberTile = tile;
            }
        }

        linkTiles();
        generateIntersections();
        generatePath();
        linkPaths();
        linkIntersections();
        // placeHarbor(); //TODO: 
    }

    public List<Tile> getTiles(){
        return new ArrayList<>(tiles.values());
    }

    public Tile getTile(HexCoordinate hexCoord){
        return tiles.get(hexCoord);
    }

    public List<Intersection> getIntersections(){
        return this.intersections;
    }

    public Intersection getIntersection(HexCoordinate hexCoord, Tile.Corner corner){
        return tiles.get(hexCoord).getIntersection(corner);
    }

    public List<Path> getPaths(){
        return this.paths;
    }

    public Path getPath(HexCoordinate hexCoord, Tile.Side side){
        return tiles.get(hexCoord).getPath(side);
    }

    public List<Harbor> getHarbors(){
        return this.harbors;
    }

    public Tile getRobberTile(){
        return this.robberTile;
    }

    private void linkTiles(){
        //TODO: implement
    }
    
    private void generateIntersections(){
        //TODO: implement
    }

    private void linkIntersections(){
        //TODO: implement
    }

    private void generatePath(){
        //TODO: implement
    }

    private void linkPaths(){
        //TODO: implement
    }

    private void placeHarbor(){
        //TODO: implement
    }
}
