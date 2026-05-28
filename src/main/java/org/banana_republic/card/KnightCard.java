package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;

public class KnightCard implements ExperimentCard {
    @Override
    public String getCardName() {
        return "Knight Card";
    };

    @Override
    public String getDescription() {
        return "Memindahkan Nimon Ungu";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO:
    };      
}
