package org.banana_republic.board.harbor;

import java.util.List;

import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Tile;

public class HarborConfig {
    public final HexCoordinate coordinate;

    public final HarborType type;

    public final HexCoordinate tileCoordinate;

    public final List<Tile.Corner> tileCorners;

    public HarborConfig(HexCoordinate coordinate, HarborType type, HexCoordinate tileCoordinate, List<Tile.Corner> tileCorners) {
        this.coordinate = coordinate;
        this.type = type;
        this.tileCoordinate = tileCoordinate;
        this.tileCorners = tileCorners;
    }
}
