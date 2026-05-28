package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;

public interface ExperimentCard {
    public String getCardName();
    public String getDescription();
    public void applyEffect(GameState state, Player player);

    public default String getCardTypeId() {
        return getClass().getName();
    }
}
