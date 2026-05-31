package org.banana_republic.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.banana_republic.board.Board;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.player.Player;
import org.banana_republic.resource.Bank;
import org.banana_republic.resource.BankStorage;

public class GameStorage implements GameState {
    private final List<Player> players;
    private final Board board;
    private final BankStorage bank;
    private final CardDeck<ExperimentCard> deck;
    private int currentPlayerIndex;
    private boolean gameOver;
    private Player winner;

    public GameStorage(List<Player> players, Board board, BankStorage bank, CardDeck<ExperimentCard> deck) {
        this(players, board, bank, deck, 0);
    }

    public GameStorage(
            List<Player> players,
            Board board,
            BankStorage bank,
            CardDeck<ExperimentCard> deck,
            int currentPlayerIndex
    ) {
        validatePlayers(players);
        this.players = new ArrayList<>(players);
        this.board = Objects.requireNonNull(board, "board must not be null");
        this.bank = Objects.requireNonNull(bank, "bank must not be null");
        this.deck = Objects.requireNonNull(deck, "deck must not be null");
        setCurrentPlayerIndex(currentPlayerIndex);
    }

    @Override
    public List<Player> getAllPlayers() {
        return Collections.unmodifiableList(players);
    }

    @Override
    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    @Override
    public Board getBoard() {
        return board;
    }

    @Override
    public Bank getBank() {
        return bank;
    }

    @Override
    public CardDeck<ExperimentCard> getDeck() {
        return deck;
    }

    @Override
    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    @Override
    public boolean isGameOver() {
        return gameOver;
    }

    @Override
    public Player getWinner() {
        return winner;
    }

    public void setCurrentPlayerIndex(int currentPlayerIndex) {
        if (currentPlayerIndex < 0 || currentPlayerIndex >= players.size()) {
            throw new IndexOutOfBoundsException("current player index is outside player list");
        }

        this.currentPlayerIndex = currentPlayerIndex;
    }

    public void nextPlayer() {
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
        assert currentPlayerIndex >= 0 && currentPlayerIndex < players.size();
    }

    public void declareWinner(Player winner) {
        Objects.requireNonNull(winner, "winner must not be null");
        if (!players.contains(winner)) {
            throw new IllegalArgumentException("winner must be one of the players");
        }

        this.winner = winner;
        this.gameOver = true;
    }

    private static void validatePlayers(List<Player> players) {
        Objects.requireNonNull(players, "players must not be null");
        if (players.isEmpty()) {
            throw new IllegalArgumentException("players must not be empty");
        }
        if (players.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("players must not contain null");
        }
    }
}
