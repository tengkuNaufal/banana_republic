package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;

public class RoadBuildingCard implements ExperimentCard {
    @Override
    public String getCardName() {
        return "Road Building Card";
    };

    @Override
    public String getDescription() {
        return "Pemain boleh langsung menempatkan 2 Pipa Transportasi baru secara gratis";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO:
    };  
}
