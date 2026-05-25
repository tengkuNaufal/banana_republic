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
        return "Pilih 1 jenis sumber daya. Semua pemain lain menyerahkan seluruh kartu sumber daya jenis itu kepadamu. Pemain yang tidak punya tidak menyerahkan apa pun.";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO:
    };     
}
