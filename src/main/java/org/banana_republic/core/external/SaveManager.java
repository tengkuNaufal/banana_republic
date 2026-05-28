package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameStorage;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.ResourceType;

public class SaveManager {
    public static final String SAVE_VERSION = "1";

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

        Files.write(filePath, createSaveLines(storage), StandardCharsets.UTF_8);
    }

    private List<String> createSaveLines(GameStorage storage) {
        List<String> lines = new ArrayList<>();
        lines.add("version=" + SAVE_VERSION);
        lines.add("timestamp=" + Instant.now());
        lines.add("currentPlayerIndex=" + storage.getCurrentPlayerIndex());
        lines.add("gameOver=" + storage.isGameOver());
        lines.add("playerCount=" + storage.getAllPlayers().size());
        lines.add("winnerIndex=" + getWinnerIndex(storage));

        for (ResourceType resourceType : ResourceType.values()) {
            lines.add("bank." + resourceType.name() + "=" + storage.getBank().getAvailable(resourceType));
        }

        List<Player> players = storage.getAllPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            lines.add("player." + i + ".name=" + player.getName());
            for (ResourceType resourceType : ResourceType.values()) {
                lines.add("player." + i + ".resource." + resourceType.name() + "=" + player.getResourceCount(resourceType));
            }
            if (player instanceof PlayerState ps) {
                List<ExperimentCard> heldCards = ps.getCards();
                lines.add("player." + i + ".cardCount=" + heldCards.size());
                for (int j = 0; j < heldCards.size(); j++) {
                    lines.add("player." + i + ".card." + j + "=" + heldCards.get(j).getCardTypeId());
                }
                lines.add("player." + i + ".usedKnights=" + ps.getUsedKnights());
                lines.add("player." + i + ".longestRoad=" + ps.getLongestRoad());
            }
        }

        List<ExperimentCard> deckSnapshot = storage.getDeck().snapshot();
        lines.add("deckInitialSize=" + storage.getDeck().getInitialSize());
        lines.add("deckRemaining=" + deckSnapshot.size());
        for (int i = 0; i < deckSnapshot.size(); i++) {
            lines.add("deck." + i + "=" + deckSnapshot.get(i).getCardTypeId());
        }

        List<Tile> tiles = storage.getBoard().getTiles();
        if (tiles != null && !tiles.isEmpty()) {
            lines.add("tileCount=" + tiles.size());
            for (int i = 0; i < tiles.size(); i++) {
                Tile tile = tiles.get(i);
                HexCoordinate coord = tile.getHexCoordinate();
                lines.add("tile." + i + ".x=" + coord.x);
                lines.add("tile." + i + ".y=" + coord.y);
                lines.add("tile." + i + ".terrain=" + tile.getType().name());
                lines.add("tile." + i + ".token=" + tile.getToken());
                lines.add("tile." + i + ".hasRobber=" + tile.hasRobber());
            }
        } else {
            lines.add("tileCount=0");
        }

        Tile robberTile = storage.getBoard().getRobberTile();
        if (robberTile != null && robberTile.getHexCoordinate() != null) {
            lines.add("robber.x=" + robberTile.getHexCoordinate().x);
            lines.add("robber.y=" + robberTile.getHexCoordinate().y);
        } else {
            lines.add("robber.x=-1");
            lines.add("robber.y=-1");
        }

        List<Intersection> intersections = storage.getBoard().getIntersections();
        if (intersections != null && !intersections.isEmpty()) {
            List<Player> playerList = storage.getAllPlayers();
            int buildingCount = 0;
            List<String> buildingLines = new ArrayList<>();
            for (int i = 0; i < intersections.size(); i++) {
                Building building = intersections.get(i).getBuilding();
                if (building != null) {
                    buildingLines.add("building." + buildingCount + ".intersectionIndex=" + i);
                    buildingLines.add("building." + buildingCount + ".type=" + building.getBuildingName());
                    buildingLines.add("building." + buildingCount + ".ownerIndex=" + playerList.indexOf(building.getOwner()));
                    buildingCount++;
                }
            }
            lines.add("buildingCount=" + buildingCount);
            lines.addAll(buildingLines);
        } else {
            lines.add("buildingCount=0");
            // TODO: save building positions — blocked until Board.generateIntersections() is implemented (Ashkar's module)
        }

        // TODO: save timer state (blocked: timer is not yet part of GameStorage)

        return lines;
    }

    private int getWinnerIndex(GameStorage storage) {
        Player winner = storage.getWinner();
        if (winner == null) {
            return -1;
        }

        return storage.getAllPlayers().indexOf(winner);
    }
}
