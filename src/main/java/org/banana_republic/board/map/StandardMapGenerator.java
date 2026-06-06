package org.banana_republic.board.map;

import java.util.ArrayList;
import java.util.List;

import org.banana_republic.board.Board;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.TerrainType;
import org.banana_republic.board.Tile;
import org.banana_republic.board.harbor.HarborConfig;
import org.banana_republic.board.harbor.HarborType;

public class StandardMapGenerator implements MapGeneratorPlugin {

    @Override
    public Board generateBoard(){
        List<Tile> tileDefinitions = new ArrayList<>();
        List<HarborConfig> harborDefinitions = new ArrayList<>();
        tileDefinitions.add(new Tile(new HexCoordinate(0, -2), TerrainType.FARM, 6));
        tileDefinitions.add(new Tile(new HexCoordinate(1, -2), TerrainType.MOUNTAIN, 3));
        tileDefinitions.add(new Tile(new HexCoordinate(2, -2), TerrainType.FOREST, 11));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, -1), TerrainType.FOREST, 10));
        tileDefinitions.add(new Tile(new HexCoordinate(0, -1), TerrainType.HILL, 9));
        tileDefinitions.add(new Tile(new HexCoordinate(1, -1), TerrainType.FOREST, 4));
        tileDefinitions.add(new Tile(new HexCoordinate(2, -1), TerrainType.BANANA, 5));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 0), TerrainType.FOREST, 12));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 0), TerrainType.HILL, 11));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 0), TerrainType.DESERT, 7));
        tileDefinitions.add(new Tile(new HexCoordinate(1, 0), TerrainType.FARM, 4));
        tileDefinitions.add(new Tile(new HexCoordinate(2, 0), TerrainType.MOUNTAIN, 8));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 1), TerrainType.MOUNTAIN, 3));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 1), TerrainType.BANANA, 8));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 1), TerrainType.FARM, 10));
        tileDefinitions.add(new Tile(new HexCoordinate(1, 1), TerrainType.FOREST, 9));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 2), TerrainType.FOREST, 5));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 2), TerrainType.HILL, 2));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 2), TerrainType.FOREST, 6));

        harborDefinitions.add(new HarborConfig(new HexCoordinate(0, -3), HarborType.GENERIC_3_1, new HexCoordinate(0, -2), new ArrayList<>(List.of(Tile.Corner.TOPLEFT, Tile.Corner.TOPRIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(2, -3), HarborType.WHEAT_2_1, new HexCoordinate(1, -2), new ArrayList<>(List.of(Tile.Corner.LEFT, Tile.Corner.TOPLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(3, -2), HarborType.BRICK_2_1, new HexCoordinate(2, -1), new ArrayList<>(List.of(Tile.Corner.LEFT, Tile.Corner.TOPLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(3, 0), HarborType.GENERIC_3_1, new HexCoordinate(2, 0), new ArrayList<>(List.of(Tile.Corner.BOTTOMLEFT, Tile.Corner.LEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(1, 2), HarborType.WOOD_2_1, new HexCoordinate(1, 1), new ArrayList<>(List.of(Tile.Corner.BOTTOMRIGHT, Tile.Corner.BOTTOMLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-1, 3), HarborType.GENERIC_3_1, new HexCoordinate(-1, 2), new ArrayList<>(List.of(Tile.Corner.BOTTOMRIGHT, Tile.Corner.BOTTOMLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-3, 3), HarborType.GENERIC_3_1, new HexCoordinate(-2, 2), new ArrayList<>(List.of(Tile.Corner.RIGHT, Tile.Corner.BOTTOMRIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-3, 1), HarborType.ORE_2_1, new HexCoordinate(-2, 1), new ArrayList<>(List.of(Tile.Corner.TOPRIGHT, Tile.Corner.RIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-2, -1), HarborType.BANANA_2_1, new HexCoordinate(-1, -1), new ArrayList<>(List.of(Tile.Corner.TOPRIGHT, Tile.Corner.RIGHT))));
        return new Board(tileDefinitions, harborDefinitions);
    }
}
