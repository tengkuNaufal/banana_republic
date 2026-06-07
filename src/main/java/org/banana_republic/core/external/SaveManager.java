package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.TurnManager;
import org.banana_republic.core.TurnTimer;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.ResourceType;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class SaveManager {
    public static final String SAVE_VERSION = "1";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public void save(GameStorage storage, String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }

        save(storage, Path.of(filePath));
    }

    public void save(GameStorage storage, Path filePath) throws IOException {
        Objects.requireNonNull(storage, "storage must not be null");
        Objects.requireNonNull(filePath, "file path must not be null");
        if (filePath.toString().isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        String json = GSON.toJson(createSaveObject(storage));
        Files.write(filePath, json.getBytes(StandardCharsets.UTF_8));
    }

    public void save(GameEngine engine, String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }

        save(engine, Path.of(filePath));
    }

    public void save(GameEngine engine, Path filePath) throws IOException {
        Objects.requireNonNull(engine, "engine must not be null");
        Objects.requireNonNull(filePath, "file path must not be null");
        if (filePath.toString().isBlank()) {
            throw new IllegalArgumentException("file path must not be blank");
        }

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        engine.updateStandings();
        String json = GSON.toJson(createSaveObject(engine));
        Files.write(filePath, json.getBytes(StandardCharsets.UTF_8));
    }

    private JsonObject createSaveObject(GameStorage storage) {
        JsonObject root = new JsonObject();
        root.addProperty("version", SAVE_VERSION);
        root.addProperty("timestamp", Instant.now().toString());
        root.addProperty("currentPlayerIndex", storage.getCurrentPlayerIndex());
        root.addProperty("gameOver", storage.isGameOver());
        root.addProperty("winnerIndex", getWinnerIndex(storage));

        root.add("bank", buildBankObject(storage));
        root.add("players", buildPlayersArray(storage));
        root.add("deck", buildDeckObject(storage));
        root.add("mapConfig", buildMapConfigObject(storage));
        root.add("robberPosition", buildRobberObject(storage));
        root.add("harbors", buildHarborsArray(storage));
        root.add("buildings", buildBuildingsArray(storage));
        root.add("pipes", buildPipesArray(storage));
        root.add("plugins", buildPluginsArray());

        return root;
    }

    private JsonObject createSaveObject(GameEngine engine) {
        JsonObject root = createSaveObject(engine.getState());
        root.addProperty("lastRoll", engine.getLastRoll());
        root.add("turn", buildTurnObject(engine));
        return root;
    }

    private JsonObject buildTurnObject(GameEngine engine) {
        TurnManager turnManager = engine.getTurnManager();
        TurnTimer timer = turnManager.getTimer();

        JsonObject turn = new JsonObject();
        turn.addProperty("phase", turnManager.getPhase().name());
        turn.addProperty("remainingTimeMillis", timer.getRemainingTimeMillis());
        turn.addProperty("timerRunning", timer.isRunning());
        turn.addProperty("timerPaused", timer.isPaused());
        return turn;
    }

    private JsonObject buildBankObject(GameStorage storage) {
        JsonObject bank = new JsonObject();
        for (ResourceType type : ResourceType.values()) {
            bank.addProperty(type.name(), storage.getBank().getAvailable(type));
        }
        return bank;
    }

    private JsonArray buildPlayersArray(GameStorage storage) {
        JsonArray players = new JsonArray();
        List<Player> playerList = storage.getAllPlayers();
        for (int i = 0; i < playerList.size(); i++) {
            Player player = playerList.get(i);
            JsonObject p = new JsonObject();
            p.addProperty("name", player.getName());

            JsonObject resources = new JsonObject();
            for (ResourceType type : ResourceType.values()) {
                resources.addProperty(type.name(), player.getResourceCount(type));
            }
            p.add("resources", resources);

            if (player instanceof PlayerState ps) {
                JsonArray cards = new JsonArray();
                for (ExperimentCard card : ps.getCards()) {
                    cards.add(card.getCardTypeId());
                }
                p.add("cards", cards);
                p.addProperty("usedKnights", ps.getUsedKnights());
                p.addProperty("longestRoad", ps.getLongestRoad());
            } else {
                p.add("cards", new JsonArray());
                p.addProperty("usedKnights", 0);
                p.addProperty("longestRoad", 0);
            }

            players.add(p);
        }
        return players;
    }

    private JsonObject buildDeckObject(GameStorage storage) {
        JsonObject deck = new JsonObject();
        List<ExperimentCard> snapshot = storage.getDeck().snapshot();
        deck.addProperty("initialSize", storage.getDeck().getInitialSize());

        JsonArray remaining = new JsonArray();
        for (ExperimentCard card : snapshot) {
            remaining.add(card.getCardTypeId());
        }
        deck.add("remaining", remaining);
        return deck;
    }

    private JsonObject buildMapConfigObject(GameStorage storage) {
        JsonObject mapConfig = new JsonObject();
        List<Tile> tiles = storage.getBoard().getTiles();

        JsonArray tilesArray = new JsonArray();
        if (tiles != null) {
            for (Tile tile : tiles) {
                JsonObject t = new JsonObject();
                HexCoordinate coord = tile.getHexCoordinate();
                t.addProperty("x", coord.x);
                t.addProperty("y", coord.y);
                t.addProperty("terrain", tile.getType().name());
                t.addProperty("token", tile.getToken());
                t.addProperty("hasRobber", tile.hasRobber());
                tilesArray.add(t);
            }
        }
        mapConfig.add("tiles", tilesArray);
        return mapConfig;
    }

    private JsonObject buildRobberObject(GameStorage storage) {
        JsonObject robber = new JsonObject();
        Tile robberTile = storage.getBoard().getRobberTile();
        if (robberTile != null && robberTile.getHexCoordinate() != null) {
            robber.addProperty("present", true);
            robber.addProperty("x", robberTile.getHexCoordinate().x);
            robber.addProperty("y", robberTile.getHexCoordinate().y);
        } else {
            robber.addProperty("present", false);
            robber.addProperty("x", -1);
            robber.addProperty("y", -1);
        }
        return robber;
    }

    private JsonArray buildHarborsArray(GameStorage storage) {
        JsonArray harbors = new JsonArray();
        List<Harbor> harborList = storage.getBoard().getHarbors();
        if (harborList == null || harborList.isEmpty()) {
            return harbors;
        }

        for (Harbor harbor : harborList) {
            if (harbor == null) {
                continue;
            }

            JsonObject h = new JsonObject();
            h.addProperty("x", harbor.getCoordinate().x);
            h.addProperty("y", harbor.getCoordinate().y);
            h.addProperty("type", harbor.getType().name());

            addHarborTileAccess(storage, harbor, h);
            harbors.add(h);
        }
        return harbors;
    }

    private void addHarborTileAccess(GameStorage storage, Harbor harbor, JsonObject h) {
        for (Tile tile : storage.getBoard().getTiles()) {
            JsonArray corners = new JsonArray();
            for (Tile.Corner corner : Tile.Corner.values()) {
                Intersection intersection = tile.getIntersection(corner);
                if (intersection != null && harbor.hasAccessPoint(intersection)) {
                    corners.add(corner.name());
                }
            }

            if (corners.size() == harbor.getAccessPoints().size()) {
                HexCoordinate coord = tile.getHexCoordinate();
                h.addProperty("tileX", coord.x);
                h.addProperty("tileY", coord.y);
                h.add("corners", corners);
                return;
            }
        }

        h.addProperty("tileX", -1);
        h.addProperty("tileY", -1);
        h.add("corners", new JsonArray());
    }

    private JsonArray buildBuildingsArray(GameStorage storage) {
        JsonArray buildings = new JsonArray();
        List<Intersection> intersections = storage.getBoard().getIntersections();
        if (intersections == null || intersections.isEmpty()) {
            return buildings;
        }

        List<Player> playerList = storage.getAllPlayers();
        for (int i = 0; i < intersections.size(); i++) {
            Building building = intersections.get(i).getBuilding();
            if (building != null) {
                JsonObject b = new JsonObject();
                b.addProperty("intersectionIndex", i);
                b.addProperty("type", building.getBuildingName());
                b.addProperty("ownerIndex", playerList.indexOf(building.getOwner()));
                buildings.add(b);
            }
        }
        return buildings;
    }

    private JsonArray buildPipesArray(GameStorage storage) {
        JsonArray pipes = new JsonArray();
        Set<org.banana_republic.board.Path> visitedPaths =
                Collections.newSetFromMap(new IdentityHashMap<>());
        List<Player> playerList = storage.getAllPlayers();

        for (Tile tile : storage.getBoard().getTiles()) {
            if (tile == null || tile.getHexCoordinate() == null) {
                continue;
            }

            for (Tile.Side side : Tile.Side.values()) {
                org.banana_republic.board.Path path = tile.getPath(side);
                if (path == null || !visitedPaths.add(path)) {
                    continue;
                }

                TransportPipe pipe = path.getPipe();
                if (pipe == null) {
                    continue;
                }

                int ownerIndex = playerList.indexOf(pipe.getOwner());
                if (ownerIndex < 0) {
                    continue;
                }

                HexCoordinate coord = tile.getHexCoordinate();
                JsonObject p = new JsonObject();
                p.addProperty("tileX", coord.x);
                p.addProperty("tileY", coord.y);
                p.addProperty("side", side.name());
                p.addProperty("ownerIndex", ownerIndex);
                pipes.add(p);
            }
        }

        return pipes;
    }

    private JsonArray buildPluginsArray() {
        JsonArray plugins = new JsonArray();
        for (Path jarPath : PluginLoader.getLoadedJarPaths()) {
            plugins.add(jarPath.toAbsolutePath().toString());
        }
        return plugins;
    }

    private int getWinnerIndex(GameStorage storage) {
        Player winner = storage.getWinner();
        if (winner == null) {
            return -1;
        }
        return storage.getAllPlayers().indexOf(winner);
    }
}
