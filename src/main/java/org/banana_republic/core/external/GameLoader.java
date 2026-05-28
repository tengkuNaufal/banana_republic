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

import org.banana_republic.core.GameStorage;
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

        return new SaveMetadata(version, currentPlayerIndex, gameOver, playerCount, winnerIndex,
                playerNames, playerResources, playerCardTypeIds, playerUsedKnights, playerLongestRoads,
                deckInitialSize, deckCardTypeIds);
    }

    public GameStorage load(String filePath) throws IOException {
        loadMetadata(filePath);
        throw unsupportedFullReconstruction();
    }

    public GameStorage load(Path filePath) throws IOException {
        loadMetadata(filePath);
        throw unsupportedFullReconstruction();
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

    private UnsupportedOperationException unsupportedFullReconstruction() {
        // Players: reconstruction is now possible — PlayerState(name) constructor exists,
        //          addResource() restores inventory, updateLongestRoad() and incrementUsedKnights() restore stats.
        //          Cards restoration is partial: built-in cards can be loaded via Class.forName(),
        //          but plugin cards require PluginLoader to have the JAR loaded first (Faiz's module).
        // TODO: reconstruct Board from saved tile data — Tile(HexCoordinate, TerrainType, int) constructor exists,
        //       but Board constructor has a NullPointerException bug (field 'tiles' not initialized before use).
        //       Fix needed in Ashkar's Board module.
        // TODO: reconstruct BankStorage — no constructor accepts preset stock values.
        //       Workaround: create new BankStorage and use takeResource() to reduce from initial values,
        //       but blocked by hasResource() bug (uses '>' instead of '>=') in Naufal's BankStorage.
        // TODO: restore robber/Nimon Ungu position — Board.getRobberTile() exists but no setter is available
        //       to change the robber tile after construction. Need Board.moveRobber() or equivalent — Ashkar's module.
        return new UnsupportedOperationException(
                "Full GameStorage reconstruction is not implemented yet. Remaining blockers: Board constructor NPE, BankStorage preset constructor, robber position setter."
        );
    }

    public static class SaveMetadata {
        private final String version;
        private final int currentPlayerIndex;
        private final boolean gameOver;
        private final int playerCount;
        private final int winnerIndex;
        private final List<String> playerNames;
        private final List<Map<ResourceType, Integer>> playerResources;
        private final List<List<String>> playerCardTypeIds;
        private final List<Integer> playerUsedKnights;
        private final List<Integer> playerLongestRoads;
        private final int deckInitialSize;
        private final List<String> deckCardTypeIds;

        public SaveMetadata(
                String version,
                int currentPlayerIndex,
                boolean gameOver,
                int playerCount,
                int winnerIndex,
                List<String> playerNames,
                List<Map<ResourceType, Integer>> playerResources,
                List<List<String>> playerCardTypeIds,
                List<Integer> playerUsedKnights,
                List<Integer> playerLongestRoads,
                int deckInitialSize,
                List<String> deckCardTypeIds
        ) {
            this.version = Objects.requireNonNull(version, "version must not be null");
            this.currentPlayerIndex = currentPlayerIndex;
            this.gameOver = gameOver;
            this.playerCount = playerCount;
            this.winnerIndex = winnerIndex;
            this.playerNames = List.copyOf(playerNames);
            this.playerResources = List.copyOf(playerResources);
            this.playerCardTypeIds = List.copyOf(playerCardTypeIds);
            this.playerUsedKnights = List.copyOf(playerUsedKnights);
            this.playerLongestRoads = List.copyOf(playerLongestRoads);
            this.deckInitialSize = deckInitialSize;
            this.deckCardTypeIds = List.copyOf(deckCardTypeIds);
        }

        public String getVersion() { return version; }
        public int getCurrentPlayerIndex() { return currentPlayerIndex; }
        public boolean isGameOver() { return gameOver; }
        public int getPlayerCount() { return playerCount; }
        public int getWinnerIndex() { return winnerIndex; }
        public List<String> getPlayerNames() { return playerNames; }
        public List<Map<ResourceType, Integer>> getPlayerResources() { return playerResources; }
        public List<List<String>> getPlayerCardTypeIds() { return playerCardTypeIds; }
        public List<Integer> getPlayerUsedKnights() { return playerUsedKnights; }
        public List<Integer> getPlayerLongestRoads() { return playerLongestRoads; }
        public int getDeckInitialSize() { return deckInitialSize; }
        public List<String> getDeckCardTypeIds() { return deckCardTypeIds; }
    }
}
