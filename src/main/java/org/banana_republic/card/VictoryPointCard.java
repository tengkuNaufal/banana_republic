package org.banana_republic.card;

import org.banana_republic.core.GameState;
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
        // TODO: Tunggu Score Manager
    };  
}
