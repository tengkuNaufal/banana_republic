package org.banana_republic.board;

import java.util.List;
import java.util.Map;

import org.banana_republic.board.harbor.Harbor;

public class Board {
    private Map<HexCoordinate, Tile> tiles;
    private List<Harbor> harbors;
    private Tile robberTile;

    public enum Corner {
        UP, RIGHTUP, RIGHTDOWN,
        DOWN, LEFTDOWN, LEFTUP
    }

    public enum Side {
        RIGHTUP, RIGHT, RIGHTDOWN,
        LEFTDOWN, LEFT, LEFTUP
    }

    // private getIntersection(HexCoordinate, Corner){

    // }

    // private getPath(HexCoordinate, Side){

    // }

}
