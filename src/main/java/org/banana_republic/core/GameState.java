package org.banana_republic.core;

import java.util.List;

import org.banana_republic.board.Board;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.action.PlacementManager;
import org.banana_republic.player.Player;
import org.banana_republic.resource.BankStorage;

public interface GameState {
    public static final PlacementManager placementManager = new PlacementManager();
    
    List<Player> getAllPlayers();

    Player getCurrentPlayer();

    Board getBoard();

    BankStorage getBank();

    CardDeck<ExperimentCard> getDeck();

    int getCurrentPlayerIndex();

    boolean isGameOver();

    Player getWinner();
}
