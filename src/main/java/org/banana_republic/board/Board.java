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
    
    // Tiap corner heksagon dibagi oleh hingga 3 petak. Penggabungan dilakukan
    // berdasarkan POSISI GEOMETRIS corner (flat-top hex) agar topologi benar:
    // satu titik fisik = satu Intersection, derajat simpul <= 3.
    private void generateIntersections(){
        Map<Long, Intersection> byPosition = new HashMap<>();
        for (Tile tile : this.tiles.values()){
            for (Tile.Corner corner : Tile.Corner.values()){
                long key = cornerKey(tile.getHexCoordinate(), corner.ordinal());
                Intersection intersection = byPosition.get(key);

                if (intersection == null){
                    intersection = new Intersection();
                    byPosition.put(key, intersection);
                    this.intersections.add(intersection);
                }

                tile.setIntersection(corner, intersection);
                if (!intersection.getAdjTiles().contains(tile)){
                    intersection.getAdjTiles().add(tile);
                }
            }
        }
    }

    // Sisi s menghubungkan corner s dan corner (s+1) — dua corner berurutan yang
    // memang bertetangga pada hex. Path di-dedup per pasangan Intersection.
    private void generatePath(){
        for (Tile tile : this.tiles.values()){
            for (Tile.Side side : Tile.Side.values()){
                Intersection intersectionA = tile.getIntersection(Tile.Corner.values()[side.ordinal()]);
                Intersection intersectionB = tile.getIntersection(Tile.Corner.values()[(side.ordinal()+1) % 6]);

                Path path = findPath(intersectionA, intersectionB);
                if (path == null){
                    path = new Path(intersectionA, intersectionB);
                    intersectionA.getAdjIntersection().add(intersectionB);
                    intersectionB.getAdjIntersection().add(intersectionA);
                    intersectionA.getAdjPath().add(path);
                    intersectionB.getAdjPath().add(path);
                    this.paths.add(path);
                }
                tile.setPath(side, path);
            }
        }
    }

    private Path findPath(Intersection a, Intersection b){
        for (Path p : a.getAdjPath()){
            if ((p.getIntersectionA() == a && p.getIntersectionB() == b)
                    || (p.getIntersectionA() == b && p.getIntersectionB() == a)){
                return p;
            }
        }
        return null;
    }

    // Kunci posisi corner (flat-top hex). Skala/orientasi bebas asalkan konsisten;
    // corner yang berimpit dari petak berbeda menghasilkan kunci sama.
    private long cornerKey(HexCoordinate hc, int cornerOrdinal){
        double sqrt3 = Math.sqrt(3.0);
        double cx = 1.5 * hc.x;
        double cy = -(hc.y + 0.5 * hc.x) * sqrt3;
        double angle = Math.toRadians(60.0 * cornerOrdinal);
        long kx = Math.round((cx + Math.cos(angle)) * 1000.0);
        long ky = Math.round((cy + Math.sin(angle)) * 1000.0);
        return kx * 1_000_003L + ky;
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

}
