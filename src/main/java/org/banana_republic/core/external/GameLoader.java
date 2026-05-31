package org.banana_republic.core.external;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class GameLoader {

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

        JsonObject root;
        try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        }

        validateRequiredFields(root);

        String version = root.get("version").getAsString();
        int currentPlayerIndex = root.get("currentPlayerIndex").getAsInt();
        boolean gameOver = root.get("gameOver").getAsBoolean();
        int playerCount;
        int winnerIndex = root.get("winnerIndex").getAsInt();

        JsonArray playersArray = root.getAsJsonArray("players");
        playerCount = playersArray.size();

        validateMetadata(playerCount, currentPlayerIndex, gameOver, winnerIndex);

        Map<ResourceType, Integer> bankStock = new EnumMap<>(ResourceType.class);
        if (root.has("bank")) {
            JsonObject bank = root.getAsJsonObject("bank");
            for (ResourceType type : ResourceType.values()) {
                bankStock.put(type, bank.has(type.name())
                        ? bank.get(type.name()).getAsInt()
                        : BankStorage.INITIAL_PER_TYPE);
            }
        } else {
            for (ResourceType type : ResourceType.values()) {
                bankStock.put(type, BankStorage.INITIAL_PER_TYPE);
            }
        }

        List<String> playerNames = new ArrayList<>();
        List<Map<ResourceType, Integer>> playerResources = new ArrayList<>();
        List<List<String>> playerCardTypeIds = new ArrayList<>();
        List<Integer> playerUsedKnights = new ArrayList<>();
        List<Integer> playerLongestRoads = new ArrayList<>();
        for (JsonElement element : playersArray) {
            JsonObject p = element.getAsJsonObject();
            playerNames.add(p.has("name") ? p.get("name").getAsString() : "Player");

            Map<ResourceType, Integer> resources = new EnumMap<>(ResourceType.class);
            JsonObject res = p.has("resources") ? p.getAsJsonObject("resources") : new JsonObject();
            for (ResourceType type : ResourceType.values()) {
                resources.put(type, res.has(type.name()) ? res.get(type.name()).getAsInt() : 0);
            }
            playerResources.add(resources);

            List<String> cardIds = new ArrayList<>();
            if (p.has("cards")) {
                for (JsonElement cardEl : p.getAsJsonArray("cards")) {
                    cardIds.add(cardEl.getAsString());
                }
            }
            playerCardTypeIds.add(cardIds);

            playerUsedKnights.add(p.has("usedKnights") ? p.get("usedKnights").getAsInt() : 0);
            playerLongestRoads.add(p.has("longestRoad") ? p.get("longestRoad").getAsInt() : 0);
        }

        int deckInitialSize = 0;
        List<String> deckCardTypeIds = new ArrayList<>();
        if (root.has("deck")) {
            JsonObject deck = root.getAsJsonObject("deck");
            deckInitialSize = deck.has("initialSize") ? deck.get("initialSize").getAsInt() : 0;
            if (deck.has("remaining")) {
                for (JsonElement el : deck.getAsJsonArray("remaining")) {
                    deckCardTypeIds.add(el.getAsString());
                }
            }
        }

        int tileCount = 0;
        List<Integer> tileX = new ArrayList<>();
        List<Integer> tileY = new ArrayList<>();
        List<String> tileTerrain = new ArrayList<>();
        List<Integer> tileTokens = new ArrayList<>();
        List<Boolean> tileHasRobber = new ArrayList<>();
        if (root.has("mapConfig")) {
            JsonObject mapConfig = root.getAsJsonObject("mapConfig");
            if (mapConfig.has("tiles")) {
                JsonArray tiles = mapConfig.getAsJsonArray("tiles");
                tileCount = tiles.size();
                for (JsonElement el : tiles) {
                    JsonObject t = el.getAsJsonObject();
                    tileX.add(t.has("x") ? t.get("x").getAsInt() : 0);
                    tileY.add(t.has("y") ? t.get("y").getAsInt() : 0);
                    tileTerrain.add(t.has("terrain") ? t.get("terrain").getAsString() : TerrainType.DESERT.name());
                    tileTokens.add(t.has("token") ? t.get("token").getAsInt() : 0);
                    tileHasRobber.add(t.has("hasRobber") && t.get("hasRobber").getAsBoolean());
                }
            }
        }

        int robberX = -1;
        int robberY = -1;
        if (root.has("robberPosition")) {
            JsonObject robber = root.getAsJsonObject("robberPosition");
            robberX = robber.has("x") ? robber.get("x").getAsInt() : -1;
            robberY = robber.has("y") ? robber.get("y").getAsInt() : -1;
        }

        List<Integer> buildingIntersectionIndices = new ArrayList<>();
        List<String> buildingTypes = new ArrayList<>();
        List<Integer> buildingOwnerIndices = new ArrayList<>();
        if (root.has("buildings")) {
            for (JsonElement el : root.getAsJsonArray("buildings")) {
                JsonObject b = el.getAsJsonObject();
                buildingIntersectionIndices.add(b.has("intersectionIndex") ? b.get("intersectionIndex").getAsInt() : -1);
                buildingTypes.add(b.has("type") ? b.get("type").getAsString() : "");
                buildingOwnerIndices.add(b.has("ownerIndex") ? b.get("ownerIndex").getAsInt() : -1);
            }
        }

        List<String> pluginPaths = new ArrayList<>();
        if (root.has("plugins")) {
            for (JsonElement el : root.getAsJsonArray("plugins")) {
                pluginPaths.add(el.getAsString());
            }
        }

        return new SaveMetadata(
                version, currentPlayerIndex, gameOver, playerCount, winnerIndex,
                bankStock,
                playerNames, playerResources, playerCardTypeIds, playerUsedKnights, playerLongestRoads,
                deckInitialSize, deckCardTypeIds,
                tileCount, tileX, tileY, tileTerrain, tileTokens, tileHasRobber,
                robberX, robberY,
                buildingIntersectionIndices, buildingTypes, buildingOwnerIndices,
                pluginPaths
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

        for (String jarPath : metadata.getPluginPaths()) {
            Path path = Path.of(jarPath);
            if (Files.exists(path)) {
                PluginLoader.loadJar(path);
            } else {
                System.err.println("GameLoader: plugin JAR not found, skipping: " + jarPath);
            }
        }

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
            for (String cardTypeId : metadata.getPlayerCardTypeIds().get(i)) {
                ExperimentCard card = loadCardByTypeId(cardTypeId);
                if (card != null) {
                    player.addCard(card);
                }
            }
            players.add(player);
        }
        return players;
    }

    private Board reconstructBoard(SaveMetadata metadata) {
        if (metadata.getTileCount() == 0) {
            throw new UnsupportedOperationException(
                    "Cannot reconstruct Board: save file has no tile data.");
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
                // Note: if saved == 0, BankStorage.hasResource() bug ('>' instead of '>=') will
                // prevent the full removal. Fix needed in Naufal's module.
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
        }
        for (var loader : PluginLoader.getActiveLoaders()) {
            try {
                Class<?> cls = Class.forName(typeId, true, loader);
                if (ExperimentCard.class.isAssignableFrom(cls)) {
                    return (ExperimentCard) cls.getDeclaredConstructor().newInstance();
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        System.err.println("GameLoader: could not reconstruct card of type: " + typeId);
        return null;
    }

    private void validateRequiredFields(JsonObject root) {
        requireField(root, "version");
        requireField(root, "currentPlayerIndex");
        requireField(root, "gameOver");
        requireField(root, "winnerIndex");
        if (!root.has("players") || !root.get("players").isJsonArray()) {
            throw new IllegalArgumentException("missing required save field: players");
        }
    }

    private void requireField(JsonObject root, String fieldName) {
        if (!root.has(fieldName) || root.get(fieldName).isJsonNull()) {
            throw new IllegalArgumentException("missing required save field: " + fieldName);
        }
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
        private final List<String> pluginPaths;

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
                List<Integer> buildingOwnerIndices,
                List<String> pluginPaths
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
            this.pluginPaths = List.copyOf(pluginPaths);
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
        public List<String> getPluginPaths() { return pluginPaths; }
    }
}
