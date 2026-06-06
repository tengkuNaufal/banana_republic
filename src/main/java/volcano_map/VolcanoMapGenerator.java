package volcano_map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.banana_republic.board.Board;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.TerrainType;
import org.banana_republic.board.Tile;
import org.banana_republic.board.harbor.HarborConfig;
import org.banana_republic.board.harbor.HarborType;
import org.banana_republic.board.map.MapGeneratorPlugin;

public class VolcanoMapGenerator implements MapGeneratorPlugin {
    private final Random random = new Random();

    @Override
    public Board generateBoard(){
        Map<Integer, Integer> tokenUsageTable = new HashMap<>(Map.ofEntries(
            Map.entry(2, 1),
            Map.entry(3, 2),
            Map.entry(4, 2),
            Map.entry(5, 2),
            Map.entry(6, 2),
            Map.entry(7, 0),
            Map.entry(8, 2),
            Map.entry(9, 2),
            Map.entry(10, 2),
            Map.entry(11, 2),
            Map.entry(12, 1)
        ));

        Map<HarborType, Integer> harborTypeTable = new HashMap<>(Map.ofEntries(
            Map.entry(HarborType.GENERIC_3_1, 4),
            Map.entry(HarborType.WOOD_2_1, 1),
            Map.entry(HarborType.BRICK_2_1, 1),
            Map.entry(HarborType.WHEAT_2_1, 1),
            Map.entry(HarborType.ORE_2_1, 1),
            Map.entry(HarborType.BANANA_2_1, 1)
        ));

        Map<TerrainType, Boolean> terrainExistTable = new HashMap<>(Map.of(
            TerrainType.FOREST, false,
            TerrainType.HILL, false,
            TerrainType.FARM, false,
            TerrainType.MOUNTAIN, false,
            TerrainType.BANANA, false,
            TerrainType.DESERT, false
        ));

        List<Tile> tileDefinitions = new ArrayList<>();
        List<HarborConfig> harborDefinitions = new ArrayList<>();

        tileDefinitions.add(new Tile(new HexCoordinate(0, -2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(1, -2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(2, -2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, -1), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(0, -1), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(1, -1), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(2, -1), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 0), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 0), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 0), TerrainType.DESERT, 7));
        tileDefinitions.add(new Tile(new HexCoordinate(1, 0), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(2, 0), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 1), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 1), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 1), TerrainType.MOUNTAIN, generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(1, 1), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-2, 2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(-1, 2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));
        tileDefinitions.add(new Tile(new HexCoordinate(0, 2), generateRandomTerrain(terrainExistTable), generateRandomToken(tokenUsageTable)));

        harborDefinitions.add(new HarborConfig(new HexCoordinate(0, -3), generateRandomHarbor(harborTypeTable), new HexCoordinate(0, -2), new ArrayList<>(List.of(Tile.Corner.TOPLEFT, Tile.Corner.TOPRIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(2, -3), generateRandomHarbor(harborTypeTable), new HexCoordinate(1, -2), new ArrayList<>(List.of(Tile.Corner.LEFT, Tile.Corner.TOPLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(3, -2), generateRandomHarbor(harborTypeTable), new HexCoordinate(2, -1), new ArrayList<>(List.of(Tile.Corner.LEFT, Tile.Corner.TOPLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(3, 0), generateRandomHarbor(harborTypeTable), new HexCoordinate(2, 0), new ArrayList<>(List.of(Tile.Corner.BOTTOMLEFT, Tile.Corner.LEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(1, 2), generateRandomHarbor(harborTypeTable), new HexCoordinate(1, 1), new ArrayList<>(List.of(Tile.Corner.BOTTOMRIGHT, Tile.Corner.BOTTOMLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-1, 3), generateRandomHarbor(harborTypeTable), new HexCoordinate(-1, 2), new ArrayList<>(List.of(Tile.Corner.BOTTOMRIGHT, Tile.Corner.BOTTOMLEFT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-3, 3), generateRandomHarbor(harborTypeTable), new HexCoordinate(-2, 2), new ArrayList<>(List.of(Tile.Corner.RIGHT, Tile.Corner.BOTTOMRIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-3, 1), generateRandomHarbor(harborTypeTable), new HexCoordinate(-2, 1), new ArrayList<>(List.of(Tile.Corner.TOPRIGHT, Tile.Corner.RIGHT))));
        harborDefinitions.add(new HarborConfig(new HexCoordinate(-2, -1), generateRandomHarbor(harborTypeTable), new HexCoordinate(-1, -1), new ArrayList<>(List.of(Tile.Corner.TOPRIGHT, Tile.Corner.RIGHT))));

        return new Board(tileDefinitions, harborDefinitions);
    }

    private int generateRandomToken(Map<Integer, Integer> table){
        int token = 7;

        while (table.get(token) == 0){
            token = random.nextInt(11) + 2;
        }

        table.replace(token, table.get(token) - 1);

        assert token <= 12 && token >= 2 && token != 7;
        return token;
    }

    private TerrainType generateRandomTerrain(Map<TerrainType, Boolean> table){
        TerrainType terrain = TerrainType.values()[random.nextInt(6)];

        while ((table.containsValue(false) && table.get(terrain)) || terrain == TerrainType.DESERT || terrain == TerrainType.MOUNTAIN){
            terrain = TerrainType.values()[random.nextInt(6)];
        }

        assert terrain.ordinal() <= 5 && terrain.ordinal() >= 0;
        return terrain;
    }

    private HarborType generateRandomHarbor(Map<HarborType, Integer> table){
        HarborType type = HarborType.values()[random.nextInt(6)];

        while (table.get(type) == 0){
            type = HarborType.values()[random.nextInt(6)];
        }

        table.replace(type, table.get(type) - 1);

        assert type.ordinal() <= 5 && type.ordinal() >= 0;
        return type;
    }
}
