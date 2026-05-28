package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Stack;

import org.banana_republic.board.Board;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Tile;
import org.banana_republic.board.TerrainType;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameStorage;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceType;

public class GameLoader {
    private static final String VERSION = "version";
    private static final String CURRENT_PLAYER_INDEX = "currentPlayerIndex";
    private static final String GAME_OVER = "gameOver";
    private static final String PLAYER_COUNT = "playerCount";
    private static final String WINNER_INDEX = "winnerIndex";

    public SaveMetadata loadMetadata(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }
        return loadMetadata(Path.of(filePath));
    }

    public SaveMetadata loadMetadata(Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "file path must not be null");
        if (filePath.toString().isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }
        if (!Files.exists(filePath)) {
            throw new IOException("save file does not exist: " + filePath);
        }
        if (Files.isDirectory(filePath)) {
            throw new IOException("save file path points to a directory: " + filePath);
        }

        Map<String, String> values = parseKeyValueFile(filePath);
        validateRequiredFields(values);

        String version = values.get(VERSION);
        int playerCount = parseInteger(values, PLAYER_COUNT);
        int currentPlayerIndex = parseInteger(values, CURRENT_PLAYER_INDEX);
        boolean gameOver = parseBoolean(values, GAME_OVER);
        int winnerIndex = parseInteger(values, WINNER_INDEX);

        validateMetadata(playerCount, currentPlayerIndex, gameOver, winnerIndex);

        Map<ResourceType, Integer> bankStock = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            String key = "bank." + type.name();
            bankStock.put(type, values.containsKey(key) ? parseInteger(values, key) : BankStorage.INITIAL_PER_TYPE);
        }

        List<String> playerNames = new ArrayList<>();
        List<Map<ResourceType, Integer>> playerResources = new ArrayList<>();
        List<List<String>> playerCardTypeIds = new ArrayList<>();
        List<Integer> playerUsedKnights = new ArrayList<>();
        List<Integer> playerLongestRoads = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            playerNames.add(values.getOrDefault("player." + i + ".name", "Player " + i));

            Map<ResourceType, Integer> resources = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                String key = "player." + i + ".resource." + type.name();
                resources.put(type, values.containsKey(key) ? parseInteger(values, key) : 0);
            }
            playerResources.add(resources);

            int cardCount = values.containsKey("player." + i + ".cardCount")
                    ? parseInteger(values, "player." + i + ".cardCount") : 0;
            List<String> cardIds = new ArrayList<>();
            for (int j = 0; j < cardCount; j++) {
                String cardKey = "player." + i + ".card." + j;
                if (values.containsKey(cardKey)) {
                    cardIds.add(values.get(cardKey));
                }
            }
            playerCardTypeIds.add(cardIds);

            playerUsedKnights.add(values.containsKey("player." + i + ".usedKnights")
                    ? parseInteger(values, "player." + i + ".usedKnights") : 0);
            playerLongestRoads.add(values.containsKey("player." + i + ".longestRoad")
                    ? parseInteger(values, "player." + i + ".longestRoad") : 0);
        }

        int deckSize = values.containsKey("deckRemaining") ? parseInteger(values, "deckRemaining") : 0;
        int deckInitialSize = values.containsKey("deckInitialSize")
                ? parseInteger(values, "deckInitialSize") : deckSize;
        List<String> deckCardTypeIds = new ArrayList<>();
        for (int i = 0; i < deckSize; i++) {
            String key = "deck." + i;
            if (values.containsKey(key)) {
                deckCardTypeIds.add(values.get(key));
            }
        }

        int tileCount = values.containsKey("tileCount") ? parseInteger(values, "tileCount") : 0;
        List<Integer> tileX = new ArrayList<>();
        List<Integer> tileY = new ArrayList<>();
        List<String> tileTerrain = new ArrayList<>();
        List<Integer> tileTokens = new ArrayList<>();
        List<Boolean> tileHasRobber = new ArrayList<>();
        for (int i = 0; i < tileCount; i++) {
            tileX.add(values.containsKey("tile." + i + ".x") ? parseInteger(values, "tile." + i + ".x") : 0);
            tileY.add(values.containsKey("tile." + i + ".y") ? parseInteger(values, "tile." + i + ".y") : 0);
            tileTerrain.add(values.getOrDefault("tile." + i + ".terrain", TerrainType.DESERT.name()));
            tileTokens.add(values.containsKey("tile." + i + ".token") ? parseInteger(values, "tile." + i + ".token") : 0);
            tileHasRobber.add(values.containsKey("tile." + i + ".hasRobber")
                    ? parseBoolean(values, "tile." + i + ".hasRobber") : false);
        }

        int robberX = values.containsKey("robber.x") ? parseInteger(values, "robber.x") : -1;
        int robberY = values.containsKey("robber.y") ? parseInteger(values, "robber.y") : -1;

        int buildingCount = values.containsKey("buildingCount") ? parseInteger(values, "buildingCount") : 0;
        List<Integer> buildingIntersectionIndices = new ArrayList<>();
        List<String> buildingTypes = new ArrayList<>();
        List<Integer> buildingOwnerIndices = new ArrayList<>();
        for (int i = 0; i < buildingCount; i++) {
            buildingIntersectionIndices.add(values.containsKey("building." + i + ".intersectionIndex")
                    ? parseInteger(values, "building." + i + ".intersectionIndex") : -1);
            buildingTypes.add(values.getOrDefault("building." + i + ".type", ""));
            buildingOwnerIndices.add(values.containsKey("building." + i + ".ownerIndex")
                    ? parseInteger(values, "building." + i + ".ownerIndex") : -1);
        }

        return new SaveMetadata(
                version, currentPlayerIndex, gameOver, playerCount, winnerIndex,
                bankStock,
                playerNames, playerResources, playerCardTypeIds, playerUsedKnights, playerLongestRoads,
                deckInitialSize, deckCardTypeIds,
                tileCount, tileX, tileY, tileTerrain, tileTokens, tileHasRobber,
                robberX, robberY,
                buildingIntersectionIndices, buildingTypes, buildingOwnerIndices
        );
    }

    public GameStorage load(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }
        return load(Path.of(filePath));
    }

    public GameStorage load(Path filePath) throws IOException {
        SaveMetadata metadata = loadMetadata(filePath);

        List<Player> players = reconstructPlayers(metadata);
        Board board = reconstructBoard(metadata);
        BankStorage bank = reconstructBank(metadata);
        CardDeck<ExperimentCard> deck = reconstructDeck(metadata);

        GameStorage storage = new GameStorage(players, board, bank, deck, metadata.getCurrentPlayerIndex());

        if (metadata.isGameOver() && metadata.getWinnerIndex() >= 0) {
            storage.declareWinner(players.get(metadata.getWinnerIndex()));
        }

        return storage;
    }

    private List<Player> reconstructPlayers(SaveMetadata metadata) {
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < metadata.getPlayerCount(); i++) {
            PlayerState player = new PlayerState(metadata.getPlayerNames().get(i));
            metadata.getPlayerResources().get(i).forEach(player::addResource);
            for (int k = 0; k < metadata.getPlayerUsedKnights().get(i); k++) {
                player.incrementUsedKnights();
            }
            player.updateLongestRoad(metadata.getPlayerLongestRoads().get(i));
            // TODO: restore player held cards — built-in cards can be loaded via Class.forName(),
            //       but plugin cards require PluginLoader to have the JAR files loaded (Faiz's module)
            players.add(player);
        }
        return players;
    }

    private Board reconstructBoard(SaveMetadata metadata) {
        if (metadata.getTileCount() == 0) {
            throw new UnsupportedOperationException(
                    "Cannot reconstruct Board: save file has no tile data. File may predate tile saving.");
        }
        List<Tile> tiles = new ArrayList<>();
        for (int i = 0; i < metadata.getTileCount(); i++) {
            HexCoordinate coord = new HexCoordinate(metadata.getTileX().get(i), metadata.getTileY().get(i));
            TerrainType terrain = TerrainType.valueOf(metadata.getTileTerrain().get(i));
            tiles.add(new Tile(coord, terrain, metadata.getTileTokens().get(i)));
        }
        // TODO: restore building positions on intersections — blocked until Board.generateIntersections() is implemented (Ashkar's module)
        return new Board(tiles);
    }

    private BankStorage reconstructBank(SaveMetadata metadata) {
        BankStorage bank = new BankStorage();
        for (ResourceType type : ResourceType.values()) {
            int saved = metadata.getBankStock().getOrDefault(type, BankStorage.INITIAL_PER_TYPE);
            int toRemove = BankStorage.INITIAL_PER_TYPE - saved;
            if (toRemove > 0) {
                // Note: if saved == 0 (toRemove == INITIAL_PER_TYPE), BankStorage.hasResource() bug
                // ('>' instead of '>=') will silently prevent the full removal. Fix needed in Naufal's module.
                bank.takeResource(type, toRemove);
            }
        }
        return bank;
    }

    private CardDeck<ExperimentCard> reconstructDeck(SaveMetadata metadata) {
        Stack<ExperimentCard> stack = new Stack<>();
        for (String typeId : metadata.getDeckCardTypeIds()) {
            ExperimentCard card = loadCardByTypeId(typeId);
            if (card != null) {
                stack.push(card);
            }
        }
        return new CardDeck<>(stack, metadata.getDeckInitialSize());
    }

    private ExperimentCard loadCardByTypeId(String typeId) {
        try {
            Class<?> cls = Class.forName(typeId);
            if (ExperimentCard.class.isAssignableFrom(cls)) {
                return (ExperimentCard) cls.getDeclaredConstructor().newInstance();
            }
        } catch (ReflectiveOperationException ignored) {
            // Not a built-in card, try plugin loaders
        }
        for (var loader : PluginLoader.getActiveLoaders()) {
            try {
                Class<?> cls = Class.forName(typeId, true, loader);
                if (ExperimentCard.class.isAssignableFrom(cls)) {
                    return (ExperimentCard) cls.getDeclaredConstructor().newInstance();
                }
            } catch (ReflectiveOperationException ignored) {
                // Not in this loader, try next
            }
        }
        // TODO: card class not found — plugin JAR may not be loaded in this session (Faiz's module)
        System.err.println("GameLoader: could not reconstruct card of type: " + typeId);
        return null;
    }

    private Map<String, String> parseKeyValueFile(Path filePath) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : Files.readAllLines(filePath, StandardCharsets.UTF_8)) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) {
                continue;
            }

            int separatorIndex = trimmedLine.indexOf('=');
            if (separatorIndex <= 0) {
                throw new IllegalArgumentException("invalid save line: " + line);
            }

            String key = trimmedLine.substring(0, separatorIndex).trim();
            String value = trimmedLine.substring(separatorIndex + 1).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("save key must not be blank");
            }

            values.put(key, value);
        }
        return values;
    }

    private void validateRequiredFields(Map<String, String> values) {
        requireField(values, VERSION);
        requireField(values, CURRENT_PLAYER_INDEX);
        requireField(values, GAME_OVER);
        requireField(values, PLAYER_COUNT);
        requireField(values, WINNER_INDEX);
    }

    private void requireField(Map<String, String> values, String fieldName) {
        if (!values.containsKey(fieldName) || values.get(fieldName).isBlank()) {
            throw new IllegalArgumentException("missing required save field: " + fieldName);
        }
    }

    private int parseInteger(Map<String, String> values, String fieldName) {
        try {
            return Integer.parseInt(values.get(fieldName));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("save field must be an integer: " + fieldName, exception);
        }
    }

    private boolean parseBoolean(Map<String, String> values, String fieldName) {
        String value = values.get(fieldName);
        if ("true".equals(value)) {
            return true;
        }
        if ("false".equals(value)) {
            return false;
        }
        throw new IllegalArgumentException("save field must be true or false: " + fieldName);
    }

    private void validateMetadata(int playerCount, int currentPlayerIndex, boolean gameOver, int winnerIndex) {
        if (playerCount <= 0) {
            throw new IllegalArgumentException("playerCount must be positive");
        }
        if (currentPlayerIndex < 0 || currentPlayerIndex >= playerCount) {
            throw new IllegalArgumentException("currentPlayerIndex is outside player count");
        }
        if (winnerIndex < -1 || winnerIndex >= playerCount) {
            throw new IllegalArgumentException("winnerIndex is outside player count");
        }
        if (gameOver && winnerIndex == -1) {
            throw new IllegalArgumentException("game over save must include winnerIndex");
        }
    }

    public static class SaveMetadata {
        private final String version;
        private final int currentPlayerIndex;
        private final boolean gameOver;
        private final int playerCount;
        private final int winnerIndex;
        private final Map<ResourceType, Integer> bankStock;
        private final List<String> playerNames;
        private final List<Map<ResourceType, Integer>> playerResources;
        private final List<List<String>> playerCardTypeIds;
        private final List<Integer> playerUsedKnights;
        private final List<Integer> playerLongestRoads;
        private final int deckInitialSize;
        private final List<String> deckCardTypeIds;
        private final int tileCount;
        private final List<Integer> tileX;
        private final List<Integer> tileY;
        private final List<String> tileTerrain;
        private final List<Integer> tileTokens;
        private final List<Boolean> tileHasRobber;
        private final int robberX;
        private final int robberY;
        private final List<Integer> buildingIntersectionIndices;
        private final List<String> buildingTypes;
        private final List<Integer> buildingOwnerIndices;

        public SaveMetadata(
                String version,
                int currentPlayerIndex,
                boolean gameOver,
                int playerCount,
                int winnerIndex,
                Map<ResourceType, Integer> bankStock,
                List<String> playerNames,
                List<Map<ResourceType, Integer>> playerResources,
                List<List<String>> playerCardTypeIds,
                List<Integer> playerUsedKnights,
                List<Integer> playerLongestRoads,
                int deckInitialSize,
                List<String> deckCardTypeIds,
                int tileCount,
                List<Integer> tileX,
                List<Integer> tileY,
                List<String> tileTerrain,
                List<Integer> tileTokens,
                List<Boolean> tileHasRobber,
                int robberX,
                int robberY,
                List<Integer> buildingIntersectionIndices,
                List<String> buildingTypes,
                List<Integer> buildingOwnerIndices
        ) {
            this.version = Objects.requireNonNull(version, "version must not be null");
            this.currentPlayerIndex = currentPlayerIndex;
            this.gameOver = gameOver;
            this.playerCount = playerCount;
            this.winnerIndex = winnerIndex;
            this.bankStock = Map.copyOf(bankStock);
            this.playerNames = List.copyOf(playerNames);
            this.playerResources = List.copyOf(playerResources);
            this.playerCardTypeIds = List.copyOf(playerCardTypeIds);
            this.playerUsedKnights = List.copyOf(playerUsedKnights);
            this.playerLongestRoads = List.copyOf(playerLongestRoads);
            this.deckInitialSize = deckInitialSize;
            this.deckCardTypeIds = List.copyOf(deckCardTypeIds);
            this.tileCount = tileCount;
            this.tileX = List.copyOf(tileX);
            this.tileY = List.copyOf(tileY);
            this.tileTerrain = List.copyOf(tileTerrain);
            this.tileTokens = List.copyOf(tileTokens);
            this.tileHasRobber = List.copyOf(tileHasRobber);
            this.robberX = robberX;
            this.robberY = robberY;
            this.buildingIntersectionIndices = List.copyOf(buildingIntersectionIndices);
            this.buildingTypes = List.copyOf(buildingTypes);
            this.buildingOwnerIndices = List.copyOf(buildingOwnerIndices);
        }

        public String getVersion() { return version; }
        public int getCurrentPlayerIndex() { return currentPlayerIndex; }
        public boolean isGameOver() { return gameOver; }
        public int getPlayerCount() { return playerCount; }
        public int getWinnerIndex() { return winnerIndex; }
        public Map<ResourceType, Integer> getBankStock() { return bankStock; }
        public List<String> getPlayerNames() { return playerNames; }
        public List<Map<ResourceType, Integer>> getPlayerResources() { return playerResources; }
        public List<List<String>> getPlayerCardTypeIds() { return playerCardTypeIds; }
        public List<Integer> getPlayerUsedKnights() { return playerUsedKnights; }
        public List<Integer> getPlayerLongestRoads() { return playerLongestRoads; }
        public int getDeckInitialSize() { return deckInitialSize; }
        public List<String> getDeckCardTypeIds() { return deckCardTypeIds; }
        public int getTileCount() { return tileCount; }
        public List<Integer> getTileX() { return tileX; }
        public List<Integer> getTileY() { return tileY; }
        public List<String> getTileTerrain() { return tileTerrain; }
        public List<Integer> getTileTokens() { return tileTokens; }
        public List<Boolean> getTileHasRobber() { return tileHasRobber; }
        public int getRobberX() { return robberX; }
        public int getRobberY() { return robberY; }
        public List<Integer> getBuildingIntersectionIndices() { return buildingIntersectionIndices; }
        public List<String> getBuildingTypes() { return buildingTypes; }
        public List<Integer> getBuildingOwnerIndices() { return buildingOwnerIndices; }
    }
}
