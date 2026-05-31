package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.resource.ScoreManager;
import org.banana_republic.player.Player;

public class VictoryPointCard implements ExperimentCard{
    @Override
    public String getCardName() {
        return "Victory Point Card";
    };

    @Override
    public String getDescription() {
        return "Menambahkan 1 poin kepada pemain secara Rahasia";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }

        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }

        ScoreManager scoreManager = new ScoreManager();
        int currentScore = scoreManager.calculateScore(player, state.getBoard());

        if (currentScore < ScoreManager.WINNING_SCORE) {
            throw new IllegalStateException("Victory Point Card masih rahasia dan hanya boleh diungkap saat mencapai 10 poin");
        }

        if (state instanceof GameStorage storage) {
            storage.declareWinner(player);
        }
    };
}
