package org.banana_republic.board;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.board.harbor.HarborConfig;

public final class Board {
    private final Map<HexCoordinate, Tile> tiles = new HashMap<>();
    private final List<Intersection> intersections = new ArrayList<>();
    private final List<Path> paths = new ArrayList<>();
    private final List<Harbor> harbors = new ArrayList<>();
    private Tile robberTile;

    public Board(List<Tile> tileDefinitions, List<HarborConfig> harborDefinitions){
        for (Tile tile : tileDefinitions){
            if (this.tiles.containsKey(tile.getHexCoordinate())){
                throw new IllegalArgumentException("Tile untuk kordinat yang sama terdefinisi dua kali");
            }

            this.tiles.put(tile.getHexCoordinate(), tile);
            if (tile.hasRobber()){
                this.robberTile = tile;
            }
        }

        generateIntersections();
        generatePath();
        placeHarbor(harborDefinitions); 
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


    public void moveRobber(HexCoordinate hexCoord){
        this.robberTile.setRobber(false);
        this.robberTile = getTile(hexCoord);
        this.robberTile.setRobber(true);
    }

    public void setRobberTile(Tile tile) {
        this.robberTile = tile;
    }
    
    private void generateIntersections(){
        for (Tile tile : this.tiles.values()){
            for (Tile.Corner corner : Tile.Corner.values()){
                Intersection intersection = getIntersectionIfExist(tile, corner);

                if (intersection == null){
                    intersection = new Intersection();
                    this.intersections.add(intersection);
                }
                
                tile.setIntersection(corner, intersection);
                intersection.getAdjTiles().add(tile);
            }
        }
    }

    private void generatePath(){
        for (Tile tile : this.tiles.values()){
            for (Tile.Side side : Tile.Side.values()){
                Intersection intersectionA = tile.getIntersection(Tile.Corner.values()[side.ordinal()]);
                Intersection intersectionB = tile.getIntersection(Tile.Corner.values()[(side.ordinal()+1) % 6]);

                if (!intersectionA.getAdjIntersection().contains(intersectionB)){
                    Path path = new Path(intersectionA, intersectionB);
                    tile.setPath(side, path);
                    intersectionA.getAdjIntersection().add(intersectionB);
                    intersectionB.getAdjIntersection().add(intersectionA);
                    intersectionA.getAdjPath().add(path);
                    intersectionB.getAdjPath().add(path);
                    this.paths.add(path);
                }
                else{
                    Path path = intersectionA.getAdjPath().stream()
                        .filter(p -> p.getIntersectionA() == intersectionB || p.getIntersectionB() == intersectionB).findAny().get();
                    tile.setPath(side, path);
                }
            }
        }
    }

    private void placeHarbor(List<HarborConfig> harbors){
        for (HarborConfig harbor : harbors){
            List<Intersection> accessPoints = new ArrayList<>();
            for (Tile.Corner corner : harbor.tileCorners){
                Intersection intersection = getIntersection(harbor.tileCoordinate, corner);
                accessPoints.add(intersection);
            }

            Harbor newHarbor = new Harbor(harbor.tileCoordinate, harbor.type, accessPoints);
            this.harbors.add(newHarbor);
            for (Intersection point : accessPoints){
                point.setHarbor(newHarbor);
            }
        }
    }

    private void validateTile(){
        //TODO:
    }

    private void validateHarbor(){
        //TODO:
    }

    //Helper Function
    private Intersection getIntersectionIfExist(Tile tile, Tile.Corner corner){
        //Cari tile yang bersebelahan dengan intersection
        HexCoordinate coord = tile.getHexCoordinate();

        Tile tile1 = getTile(coord.neighbor(HexDirection.values()[(corner.ordinal())]));
        Tile tile2 = getTile(coord.neighbor(HexDirection.values()[((corner.ordinal()) - 1 + 6) % 6]));

        //Cek corner dari tile
        if (tile1 != null) {
            Intersection intersection1 = tile1.getIntersection(Tile.Corner.values()[(corner.ordinal() + 2) % 6]);
            if (intersection1 != null){
                return intersection1;
            }
        }

        if (tile2 != null) {
            Intersection intersection2 = tile2.getIntersection(Tile.Corner.values()[(corner.ordinal() + 4) % 6]);
            if (intersection2 != null){
                return intersection2;
            }
        }

        return null;
    }
}
