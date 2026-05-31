package org.banana_republic.core.external;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Stack;

import org.banana_republic.board.Board;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Tile;
import org.banana_republic.board.TerrainType;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.Laboratorium;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.board.harbor.HarborConfig;
import org.banana_republic.board.harbor.HarborType;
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
            root = parseRootObject(reader);
        }

        validateRequiredFields(root);

        String version = root.get("version").getAsString();
        validateVersion(version);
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
        validateBankStock(bankStock);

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
        validatePlayerData(playerCount, playerNames, playerResources, playerCardTypeIds,
                playerUsedKnights, playerLongestRoads);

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
        validateDeckData(deckInitialSize, deckCardTypeIds);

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
        validateTileData(tileCount, tileX, tileY, tileTerrain, tileTokens, tileHasRobber);

        int robberX = -1;
        int robberY = -1;
        if (root.has("robberPosition")) {
            JsonObject robber = root.getAsJsonObject("robberPosition");
            robberX = robber.has("x") ? robber.get("x").getAsInt() : -1;
            robberY = robber.has("y") ? robber.get("y").getAsInt() : -1;
        }

        List<Integer> harborX = new ArrayList<>();
        List<Integer> harborY = new ArrayList<>();
        List<String> harborTypes = new ArrayList<>();
        List<Integer> harborTileX = new ArrayList<>();
        List<Integer> harborTileY = new ArrayList<>();
        List<List<String>> harborCorners = new ArrayList<>();
        if (root.has("harbors")) {
            for (JsonElement el : root.getAsJsonArray("harbors")) {
                JsonObject h = el.getAsJsonObject();
                harborX.add(h.has("x") ? h.get("x").getAsInt() : -1);
                harborY.add(h.has("y") ? h.get("y").getAsInt() : -1);
                harborTypes.add(h.has("type") ? h.get("type").getAsString() : HarborType.GENERIC_3_1.name());
                harborTileX.add(h.has("tileX") ? h.get("tileX").getAsInt() : -1);
                harborTileY.add(h.has("tileY") ? h.get("tileY").getAsInt() : -1);

                List<String> corners = new ArrayList<>();
                if (h.has("corners")) {
                    for (JsonElement cornerEl : h.getAsJsonArray("corners")) {
                        corners.add(cornerEl.getAsString());
                    }
                }
                harborCorners.add(corners);
            }
        }
        validateHarborData(harborX, harborY, harborTypes, harborTileX, harborTileY, harborCorners);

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
        validateBuildingData(playerCount, buildingIntersectionIndices, buildingTypes, buildingOwnerIndices);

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
                harborX, harborY, harborTypes, harborTileX, harborTileY, harborCorners,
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
        Board board = reconstructBoard(metadata, players);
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

    private Board reconstructBoard(SaveMetadata metadata, List<Player> players) {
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
        Board board = new Board(tiles, reconstructHarborConfigs(metadata));
        restoreBuildings(board, players, metadata);
        return board;
    }

    private List<HarborConfig> reconstructHarborConfigs(SaveMetadata metadata) {
        List<HarborConfig> harbors = new ArrayList<>();
        for (int i = 0; i < metadata.getHarborTypes().size(); i++) {
            if (metadata.getHarborX().get(i) < 0 || metadata.getHarborY().get(i) < 0
                    || metadata.getHarborTileX().get(i) < 0 || metadata.getHarborTileY().get(i) < 0
                    || metadata.getHarborCorners().get(i).isEmpty()) {
                continue;
            }

            HexCoordinate coordinate = new HexCoordinate(metadata.getHarborX().get(i), metadata.getHarborY().get(i));
            HexCoordinate tileCoordinate = new HexCoordinate(metadata.getHarborTileX().get(i), metadata.getHarborTileY().get(i));
            HarborType type = HarborType.valueOf(metadata.getHarborTypes().get(i));
            List<Tile.Corner> corners = new ArrayList<>();
            for (String corner : metadata.getHarborCorners().get(i)) {
                corners.add(Tile.Corner.valueOf(corner));
            }

            harbors.add(new HarborConfig(coordinate, type, tileCoordinate, corners));
        }
        return harbors;
    }

    private void restoreBuildings(Board board, List<Player> players, SaveMetadata metadata) {
        List<org.banana_republic.board.Intersection> intersections = board.getIntersections();
        if (intersections == null || intersections.isEmpty()) {
            return;
        }

        for (int i = 0; i < metadata.getBuildingTypes().size(); i++) {
            int intersectionIndex = metadata.getBuildingIntersectionIndices().get(i);
            int ownerIndex = metadata.getBuildingOwnerIndices().get(i);
            if (intersectionIndex < 0 || intersectionIndex >= intersections.size()
                    || ownerIndex < 0 || ownerIndex >= players.size()) {
                continue;
            }

            String buildingName = metadata.getBuildingTypes().get(i);
            Player owner = players.get(ownerIndex);
            Building building = createBuilding(buildingName, owner);
            if (building != null) {
                intersections.get(intersectionIndex).setBuilding(building);
                if (owner instanceof PlayerState ps) {
                    BuildingType type = buildingTypeFor(buildingName);
                    if (type != null) {
                        ps.takeBuilding(type);
                    }
                }
            }
        }
    }

    private Building createBuilding(String buildingName, Player owner) {
        return switch (buildingName) {
            case "Watch Post" -> new WatchPost(owner);
            case "Laboratorium" -> new Laboratorium(owner);
            case "Transport Pipe" -> new TransportPipe(owner);
            default -> null;
        };
    }

    private BuildingType buildingTypeFor(String buildingName) {
        return switch (buildingName) {
            case "Watch Post" -> BuildingType.WATCHPOST;
            case "Laboratorium" -> BuildingType.LABORATORY;
            case "Transport Pipe" -> BuildingType.TRANSPORT_PIPE;
            default -> null;
        };
    }

    private BankStorage reconstructBank(SaveMetadata metadata) {
        BankStorage bank = new BankStorage();
        for (ResourceType type : ResourceType.values()) {
            int saved = metadata.getBankStock().getOrDefault(type, BankStorage.INITIAL_PER_TYPE);
            int toRemove = BankStorage.INITIAL_PER_TYPE - saved;
            if (toRemove > 0) {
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

    private JsonObject parseRootObject(Reader reader) {
        JsonElement root = JsonParser.parseReader(reader);
        if (root == null || !root.isJsonObject()) {
            throw new IllegalArgumentException("save file root must be a JSON object");
        }
        return root.getAsJsonObject();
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

    private void validateVersion(String version) {
        if (!SaveManager.SAVE_VERSION.equals(version)) {
            throw new IllegalArgumentException("unsupported save version: " + version);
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

    private void validateBankStock(Map<ResourceType, Integer> bankStock) {
        for (ResourceType type : ResourceType.values()) {
            int amount = bankStock.getOrDefault(type, BankStorage.INITIAL_PER_TYPE);
            if (amount < 0 || amount > BankStorage.INITIAL_PER_TYPE) {
                throw new IllegalArgumentException("invalid bank stock for " + type + ": " + amount);
            }
        }
    }

    private void validatePlayerData(
            int playerCount,
            List<String> playerNames,
            List<Map<ResourceType, Integer>> playerResources,
            List<List<String>> playerCardTypeIds,
            List<Integer> playerUsedKnights,
            List<Integer> playerLongestRoads
    ) {
        requireSize(playerNames, playerCount, "player names");
        requireSize(playerResources, playerCount, "player resources");
        requireSize(playerCardTypeIds, playerCount, "player card lists");
        requireSize(playerUsedKnights, playerCount, "player used knights");
        requireSize(playerLongestRoads, playerCount, "player longest roads");

        for (int i = 0; i < playerCount; i++) {
            if (playerNames.get(i) == null || playerNames.get(i).isBlank()) {
                throw new IllegalArgumentException("player name must not be blank at index " + i);
            }
            for (ResourceType type : ResourceType.values()) {
                int amount = playerResources.get(i).getOrDefault(type, 0);
                if (amount < 0) {
                    throw new IllegalArgumentException("negative player resource at index " + i + ": " + type);
                }
            }
            if (playerUsedKnights.get(i) < 0) {
                throw new IllegalArgumentException("usedKnights must not be negative at player index " + i);
            }
            if (playerLongestRoads.get(i) < 0) {
                throw new IllegalArgumentException("longestRoad must not be negative at player index " + i);
            }
        }
    }

    private void validateDeckData(int deckInitialSize, List<String> deckCardTypeIds) {
        if (deckInitialSize < 0) {
            throw new IllegalArgumentException("deck initialSize must not be negative");
        }
        if (deckCardTypeIds.size() > deckInitialSize) {
            throw new IllegalArgumentException("deck remaining cards exceed initialSize");
        }
        if (deckCardTypeIds.stream().anyMatch(typeId -> typeId == null || typeId.isBlank())) {
            throw new IllegalArgumentException("deck card type id must not be blank");
        }
    }

    private void validateTileData(
            int tileCount,
            List<Integer> tileX,
            List<Integer> tileY,
            List<String> tileTerrain,
            List<Integer> tileTokens,
            List<Boolean> tileHasRobber
    ) {
        requireSize(tileX, tileCount, "tile x coordinates");
        requireSize(tileY, tileCount, "tile y coordinates");
        requireSize(tileTerrain, tileCount, "tile terrain values");
        requireSize(tileTokens, tileCount, "tile tokens");
        requireSize(tileHasRobber, tileCount, "tile robber flags");

        Set<String> coordinates = new HashSet<>();
        int robberCount = 0;
        for (int i = 0; i < tileCount; i++) {
            String coordinateKey = tileX.get(i) + "," + tileY.get(i);
            if (!coordinates.add(coordinateKey)) {
                throw new IllegalArgumentException("duplicate tile coordinate in save: " + coordinateKey);
            }
            validateEnumValue(TerrainType.class, tileTerrain.get(i), "tile terrain at index " + i);
            if (tileTokens.get(i) < 0) {
                throw new IllegalArgumentException("tile token must not be negative at index " + i);
            }
            if (tileHasRobber.get(i)) {
                robberCount++;
            }
        }
        if (robberCount > 1) {
            throw new IllegalArgumentException("save file must not contain more than one robber tile");
        }
    }

    private void validateHarborData(
            List<Integer> harborX,
            List<Integer> harborY,
            List<String> harborTypes,
            List<Integer> harborTileX,
            List<Integer> harborTileY,
            List<List<String>> harborCorners
    ) {
        int harborCount = harborTypes.size();
        requireSize(harborX, harborCount, "harbor x coordinates");
        requireSize(harborY, harborCount, "harbor y coordinates");
        requireSize(harborTileX, harborCount, "harbor tile x coordinates");
        requireSize(harborTileY, harborCount, "harbor tile y coordinates");
        requireSize(harborCorners, harborCount, "harbor corners");

        for (int i = 0; i < harborCount; i++) {
            validateEnumValue(HarborType.class, harborTypes.get(i), "harbor type at index " + i);
            for (String corner : harborCorners.get(i)) {
                validateEnumValue(Tile.Corner.class, corner, "harbor corner at index " + i);
            }
        }
    }

    private void validateBuildingData(
            int playerCount,
            List<Integer> buildingIntersectionIndices,
            List<String> buildingTypes,
            List<Integer> buildingOwnerIndices
    ) {
        int buildingCount = buildingTypes.size();
        requireSize(buildingIntersectionIndices, buildingCount, "building intersection indices");
        requireSize(buildingOwnerIndices, buildingCount, "building owner indices");

        for (int i = 0; i < buildingCount; i++) {
            if (buildingIntersectionIndices.get(i) < 0) {
                throw new IllegalArgumentException("building intersectionIndex must not be negative at index " + i);
            }
            int ownerIndex = buildingOwnerIndices.get(i);
            if (ownerIndex < 0 || ownerIndex >= playerCount) {
                throw new IllegalArgumentException("building ownerIndex is outside player count at index " + i);
            }
            if (!isKnownBuildingName(buildingTypes.get(i))) {
                throw new IllegalArgumentException("unknown building type at index " + i + ": " + buildingTypes.get(i));
            }
        }
    }

    private boolean isKnownBuildingName(String buildingName) {
        return "Watch Post".equals(buildingName)
                || "Laboratorium".equals(buildingName)
                || "Transport Pipe".equals(buildingName);
    }

    private <T> void requireSize(List<T> values, int expectedSize, String name) {
        if (values.size() != expectedSize) {
            throw new IllegalArgumentException(name + " size does not match expected size " + expectedSize);
        }
    }

    private <E extends Enum<E>> void validateEnumValue(Class<E> enumType, String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        try {
            Enum.valueOf(enumType, value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("invalid " + label + ": " + value, e);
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
        private final List<Integer> harborX;
        private final List<Integer> harborY;
        private final List<String> harborTypes;
        private final List<Integer> harborTileX;
        private final List<Integer> harborTileY;
        private final List<List<String>> harborCorners;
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
                List<Integer> harborX,
                List<Integer> harborY,
                List<String> harborTypes,
                List<Integer> harborTileX,
                List<Integer> harborTileY,
                List<List<String>> harborCorners,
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
            this.harborX = List.copyOf(harborX);
            this.harborY = List.copyOf(harborY);
            this.harborTypes = List.copyOf(harborTypes);
            this.harborTileX = List.copyOf(harborTileX);
            this.harborTileY = List.copyOf(harborTileY);
            this.harborCorners = List.copyOf(harborCorners);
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
        public List<Integer> getHarborX() { return harborX; }
        public List<Integer> getHarborY() { return harborY; }
        public List<String> getHarborTypes() { return harborTypes; }
        public List<Integer> getHarborTileX() { return harborTileX; }
        public List<Integer> getHarborTileY() { return harborTileY; }
        public List<List<String>> getHarborCorners() { return harborCorners; }
        public List<Integer> getBuildingIntersectionIndices() { return buildingIntersectionIndices; }
        public List<String> getBuildingTypes() { return buildingTypes; }
        public List<Integer> getBuildingOwnerIndices() { return buildingOwnerIndices; }
        public List<String> getPluginPaths() { return pluginPaths; }
    }
}
