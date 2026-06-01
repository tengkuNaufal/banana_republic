package org.banana_republic.bots;

import org.banana_republic.core.GameState;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

/**
 * GreedyBot: selalu coba tukar 4:1 ke bank jika punya >= 4 kartu sumber daya sejenis.
 * Jika tidak ada yang bisa ditukar, langsung akhiri giliran (return null).
 */
public class GreedyBot implements PlayerStrategy {

    @Override
    public Action takeTurn(GameState state) {
        Player bot = state.getCurrentPlayer();

        for (ResourceType give : ResourceType.values()) {
            if (bot.getResourceCount(give) >= 4) {
                ResourceType want = findWanted(bot, give);
                if (want != null) {
                    return engine -> {
                        try {
                            engine.maritimeTrade(give, 4, want);
                        } catch (Exception e) {
                            // abaikan jika trade gagal
                        }
                    };
                }
            }
        }

        return null; // tidak ada aksi → GameEngine akan panggil endTurn()
    }

    private ResourceType findWanted(Player bot, ResourceType exclude) {
        for (ResourceType type : ResourceType.values()) {
            if (type != exclude && bot.getResourceCount(type) == 0) {
                return type;
            }
        }
        // Semua resource sudah punya, minta resource pertama yang bukan exclude
        for (ResourceType type : ResourceType.values()) {
            if (type != exclude) {
                return type;
            }
        }
        return null;
    }
}
