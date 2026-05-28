package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
        // TODO: Expand this save format once map, player details, deck order, robber, and timer state are available.
        List<String> lines = new ArrayList<>();
        lines.add("version=" + SAVE_VERSION);
        lines.add("timestamp=" + Instant.now());
        lines.add("currentPlayerIndex=" + storage.getCurrentPlayerIndex());
        lines.add("gameOver=" + storage.isGameOver());
        lines.add("playerCount=" + storage.getAllPlayers().size());
        lines.add("deckRemaining=" + storage.getDeck().size());
        for (ResourceType resourceType : ResourceType.values()) {
            lines.add("bank." + resourceType.name() + "=" + storage.getBank().getAvailable(resourceType));
        }
        lines.add("winnerIndex=" + getWinnerIndex(storage));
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
