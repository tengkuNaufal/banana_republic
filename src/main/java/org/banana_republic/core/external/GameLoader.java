package org.banana_republic.core.external;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.banana_republic.core.GameStorage;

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

        return new SaveMetadata(version, currentPlayerIndex, gameOver, playerCount, winnerIndex);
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
        // TODO: Reconstruct GameStorage after Board, Player, BankStorage, and CardDeck expose complete serializable state.
        return new UnsupportedOperationException(
                "Full GameStorage reconstruction is not implemented yet because board, player, bank, and deck details are still incomplete."
        );
    }

    public static class SaveMetadata {
        private final String version;
        private final int currentPlayerIndex;
        private final boolean gameOver;
        private final int playerCount;
        private final int winnerIndex;

        public SaveMetadata(String version, int currentPlayerIndex, boolean gameOver, int playerCount, int winnerIndex) {
            this.version = Objects.requireNonNull(version, "version must not be null");
            this.currentPlayerIndex = currentPlayerIndex;
            this.gameOver = gameOver;
            this.playerCount = playerCount;
            this.winnerIndex = winnerIndex;
        }

        public String getVersion() {
            return version;
        }

        public int getCurrentPlayerIndex() {
            return currentPlayerIndex;
        }

        public boolean isGameOver() {
            return gameOver;
        }

        public int getPlayerCount() {
            return playerCount;
        }

        public int getWinnerIndex() {
            return winnerIndex;
        }
    }
}
