package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;

public class MonopolyCard implements ExperimentCard {
    @Override
    public String getCardName() {
        return "Monopoly Card";
    };

    @Override
    public String getDescription() {
        return "Mendapatkan sumber daya pilihan dari semua Pemain";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO:
    };     
}
