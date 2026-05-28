package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import org.banana_republic.core.GameStorage;
import org.banana_republic.player.Player;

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
        // TODO: Expand this save format once board, player resources, bank stock, deck, robber, and timer state are available.
        return List.of(
                "version=" + SAVE_VERSION,
                "currentPlayerIndex=" + storage.getCurrentPlayerIndex(),
                "gameOver=" + storage.isGameOver(),
                "playerCount=" + storage.getAllPlayers().size(),
                "winnerIndex=" + getWinnerIndex(storage)
        );
    }

    private int getWinnerIndex(GameStorage storage) {
        Player winner = storage.getWinner();
        if (winner == null) {
            return -1;
        }

        return storage.getAllPlayers().indexOf(winner);
    }
}
