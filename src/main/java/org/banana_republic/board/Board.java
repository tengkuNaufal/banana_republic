package org.banana_republic.board;

import java.util.List;
import java.util.Map;

import org.banana_republic.board.harbor.Harbor;

public final class Board {
    private Map<HexCoordinate, Tile> tiles;
    private List<Harbor> harbors;
    private Tile robberTile;

    public Tile getTile(HexCoordinate hexCoord){
        return tiles.get(hexCoord);
    }

    public Intersection getIntersection(HexCoordinate hexCoord, Tile.Corner corner){
        return tiles.get(hexCoord).getIntersection(corner);
    }

    public Path getPath(HexCoordinate hexCoord, Tile.Side side){
        return tiles.get(hexCoord).getPath(side);
    }

}
