package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameStorage;
import org.banana_republic.player.Player;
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
        }

        List<ExperimentCard> deckSnapshot = storage.getDeck().snapshot();
        lines.add("deckRemaining=" + deckSnapshot.size());
        for (int i = 0; i < deckSnapshot.size(); i++) {
            lines.add("deck." + i + "=" + deckSnapshot.get(i).getCardTypeId());
        }

        // TODO: save board tile configuration (blocked: Board does not yet expose serializable tile state — Ashkar's module)
        // TODO: save robber/Nimon Ungu position (blocked: Board does not yet expose robber location)
        // TODO: save player building positions on board (blocked: Intersection does not yet expose owner info — Ashkar's module)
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
