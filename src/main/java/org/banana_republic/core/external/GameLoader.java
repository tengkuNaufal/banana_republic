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
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.Laboratorium;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.board.harbor.HarborConfig;
import org.banana_republic.board.harbor.HarborType;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.TurnPhase;
import org.banana_republic.core.TurnTimer;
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
        boolean robberPositionPresent = false;
        if (root.has("robberPosition")) {
            JsonObject robber = root.getAsJsonObject("robberPosition");
            robberPositionPresent = !robber.has("present") || robber.get("present").getAsBoolean();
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

        List<Integer> pipeTileX = new ArrayList<>();
        List<Integer> pipeTileY = new ArrayList<>();
        List<String> pipeSides = new ArrayList<>();
        List<Integer> pipeOwnerIndices = new ArrayList<>();
        if (root.has("pipes")) {
            for (JsonElement el : root.getAsJsonArray("pipes")) {
                JsonObject p = el.getAsJsonObject();
                pipeTileX.add(p.has("tileX") ? p.get("tileX").getAsInt() : -1);
                pipeTileY.add(p.has("tileY") ? p.get("tileY").getAsInt() : -1);
                pipeSides.add(p.has("side") ? p.get("side").getAsString() : "");
                pipeOwnerIndices.add(p.has("ownerIndex") ? p.get("ownerIndex").getAsInt() : -1);
            }
        }

        List<String> pluginPaths = new ArrayList<>();
        if (root.has("plugins")) {
            for (JsonElement el : root.getAsJsonArray("plugins")) {
                pluginPaths.add(el.getAsString());
            }
        }

        int lastRoll = root.has("lastRoll") ? root.get("lastRoll").getAsInt() : 0;
        if (lastRoll < 0) {
            throw new IllegalArgumentException("lastRoll must not be negative");
        }

        String turnPhase = TurnPhase.SETUP.name();
        long turnRemainingTimeMillis = TurnTimer.DEFAULT_DURATION_MILLIS;
        boolean turnTimerRunning = false;
        boolean turnTimerPaused = false;
        if (root.has("turn")) {
            JsonObject turn = root.getAsJsonObject("turn");
            turnPhase = turn.has("phase") ? turn.get("phase").getAsString() : turnPhase;
            turnRemainingTimeMillis = turn.has("remainingTimeMillis")
                    ? turn.get("remainingTimeMillis").getAsLong()
                    : turnRemainingTimeMillis;
            turnTimerRunning = turn.has("timerRunning") && turn.get("timerRunning").getAsBoolean();
            turnTimerPaused = turn.has("timerPaused") && turn.get("timerPaused").getAsBoolean();
            TurnPhase.valueOf(turnPhase);
            if (turnRemainingTimeMillis < 0L) {
                throw new IllegalArgumentException("turn remaining time must not be negative");
            }
        }

        return new SaveMetadata(
                version, currentPlayerIndex, gameOver, playerCount, winnerIndex,
                bankStock,
                playerNames, playerResources, playerCardTypeIds, playerUsedKnights, playerLongestRoads,
                deckInitialSize, deckCardTypeIds,
                tileCount, tileX, tileY, tileTerrain, tileTokens, tileHasRobber,
                robberX, robberY, robberPositionPresent,
                harborX, harborY, harborTypes, harborTileX, harborTileY, harborCorners,
                buildingIntersectionIndices, buildingTypes, buildingOwnerIndices,
                pipeTileX, pipeTileY, pipeSides, pipeOwnerIndices,
                pluginPaths,
                lastRoll,
                turnPhase, turnRemainingTimeMillis, turnTimerRunning, turnTimerPaused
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
        return reconstructStorage(metadata);
    }

    public GameEngine loadEngine(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }
        return loadEngine(Path.of(filePath));
    }

    public GameEngine loadEngine(Path filePath) throws IOException {
        SaveMetadata metadata = loadMetadata(filePath);
        GameStorage storage = reconstructStorage(metadata);
        GameEngine engine = new GameEngine(storage);
        engine.restoreLastRoll(metadata.getLastRoll());
        engine.getTurnManager().setPhase(TurnPhase.valueOf(metadata.getTurnPhase()));
        engine.getTurnManager().restoreTimer(
                metadata.getTurnRemainingTimeMillis(),
                metadata.isTurnTimerRunning(),
                metadata.isTurnTimerPaused()
        );
        return engine;
    }

    private GameStorage reconstructStorage(SaveMetadata metadata) throws IOException {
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
                player.addCard(requireCardByTypeId(cardTypeId));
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
        restorePipes(board, players, metadata);
        restoreRobber(board, metadata);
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

    private void restorePipes(Board board, List<Player> players, SaveMetadata metadata) {
        for (int i = 0; i < metadata.getPipeSides().size(); i++) {
            int ownerIndex = metadata.getPipeOwnerIndices().get(i);
            if (ownerIndex < 0 || ownerIndex >= players.size()) {
                continue;
            }

            HexCoordinate coord = new HexCoordinate(metadata.getPipeTileX().get(i), metadata.getPipeTileY().get(i));
            Tile tile = board.getTile(coord);
            if (tile == null) {
                continue;
            }

            Tile.Side side = Tile.Side.valueOf(metadata.getPipeSides().get(i));
            org.banana_republic.board.Path path = tile.getPath(side);
            if (path == null) {
                continue;
            }

            Player owner = players.get(ownerIndex);
            path.setPipe(new TransportPipe(owner));
            if (owner instanceof PlayerState ps) {
                ps.takeBuilding(BuildingType.TRANSPORT_PIPE);
            }
        }
    }

    private void restoreRobber(Board board, SaveMetadata metadata) {
        if (!metadata.hasRobberPosition()) {
            return;
        }

        HexCoordinate coord = new HexCoordinate(metadata.getRobberX(), metadata.getRobberY());
        Tile target = board.getTile(coord);
        if (target == null) {
            throw new IllegalArgumentException("saved robber position is not present on board");
        }
        if (board.getRobberTile() == target) {
            return;
        }

        board.moveRobber(coord);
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
            stack.push(requireCardByTypeId(typeId));
        }
        return new CardDeck<>(stack, metadata.getDeckInitialSize());
    }

    private ExperimentCard requireCardByTypeId(String typeId) {
        ExperimentCard card = loadCardByTypeId(typeId);
        if (card == null) {
            throw new IllegalArgumentException("could not reconstruct card of type: " + typeId);
        }
        return card;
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
        private final boolean robberPositionPresent;
        private final List<Integer> harborX;
        private final List<Integer> harborY;
        private final List<String> harborTypes;
        private final List<Integer> harborTileX;
        private final List<Integer> harborTileY;
        private final List<List<String>> harborCorners;
        private final List<Integer> buildingIntersectionIndices;
        private final List<String> buildingTypes;
        private final List<Integer> buildingOwnerIndices;
        private final List<Integer> pipeTileX;
        private final List<Integer> pipeTileY;
        private final List<String> pipeSides;
        private final List<Integer> pipeOwnerIndices;
        private final List<String> pluginPaths;
        private final int lastRoll;
        private final String turnPhase;
        private final long turnRemainingTimeMillis;
        private final boolean turnTimerRunning;
        private final boolean turnTimerPaused;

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
                boolean robberPositionPresent,
                List<Integer> harborX,
                List<Integer> harborY,
                List<String> harborTypes,
                List<Integer> harborTileX,
                List<Integer> harborTileY,
                List<List<String>> harborCorners,
                List<Integer> buildingIntersectionIndices,
                List<String> buildingTypes,
                List<Integer> buildingOwnerIndices,
                List<Integer> pipeTileX,
                List<Integer> pipeTileY,
                List<String> pipeSides,
                List<Integer> pipeOwnerIndices,
                List<String> pluginPaths,
                int lastRoll,
                String turnPhase,
                long turnRemainingTimeMillis,
                boolean turnTimerRunning,
                boolean turnTimerPaused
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
            this.robberPositionPresent = robberPositionPresent;
            this.harborX = List.copyOf(harborX);
            this.harborY = List.copyOf(harborY);
            this.harborTypes = List.copyOf(harborTypes);
            this.harborTileX = List.copyOf(harborTileX);
            this.harborTileY = List.copyOf(harborTileY);
            this.harborCorners = List.copyOf(harborCorners);
            this.buildingIntersectionIndices = List.copyOf(buildingIntersectionIndices);
            this.buildingTypes = List.copyOf(buildingTypes);
            this.buildingOwnerIndices = List.copyOf(buildingOwnerIndices);
            this.pipeTileX = List.copyOf(pipeTileX);
            this.pipeTileY = List.copyOf(pipeTileY);
            this.pipeSides = List.copyOf(pipeSides);
            this.pipeOwnerIndices = List.copyOf(pipeOwnerIndices);
            this.pluginPaths = List.copyOf(pluginPaths);
            this.lastRoll = lastRoll;
            this.turnPhase = Objects.requireNonNull(turnPhase, "turnPhase must not be null");
            this.turnRemainingTimeMillis = turnRemainingTimeMillis;
            this.turnTimerRunning = turnTimerRunning;
            this.turnTimerPaused = turnTimerPaused;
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
        public boolean hasRobberPosition() { return robberPositionPresent; }
        public List<Integer> getHarborX() { return harborX; }
        public List<Integer> getHarborY() { return harborY; }
        public List<String> getHarborTypes() { return harborTypes; }
        public List<Integer> getHarborTileX() { return harborTileX; }
        public List<Integer> getHarborTileY() { return harborTileY; }
        public List<List<String>> getHarborCorners() { return harborCorners; }
        public List<Integer> getBuildingIntersectionIndices() { return buildingIntersectionIndices; }
        public List<String> getBuildingTypes() { return buildingTypes; }
        public List<Integer> getBuildingOwnerIndices() { return buildingOwnerIndices; }
        public List<Integer> getPipeTileX() { return pipeTileX; }
        public List<Integer> getPipeTileY() { return pipeTileY; }
        public List<String> getPipeSides() { return pipeSides; }
        public List<Integer> getPipeOwnerIndices() { return pipeOwnerIndices; }
        public List<String> getPluginPaths() { return pluginPaths; }
        public int getLastRoll() { return lastRoll; }
        public String getTurnPhase() { return turnPhase; }
        public long getTurnRemainingTimeMillis() { return turnRemainingTimeMillis; }
        public boolean isTurnTimerRunning() { return turnTimerRunning; }
        public boolean isTurnTimerPaused() { return turnTimerPaused; }
    }
}
