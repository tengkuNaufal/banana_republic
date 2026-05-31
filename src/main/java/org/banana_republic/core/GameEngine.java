package org.banana_republic.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.banana_republic.board.Board;
import org.banana_republic.board.Dice;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.KnightCard;
import org.banana_republic.core.action.DomesticTradeManager;
import org.banana_republic.core.action.MaritimeTradeManager;
import org.banana_republic.core.resource.ResourceManager;
import org.banana_republic.core.resource.ScoreManager;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceBundle;
import org.banana_republic.resource.ResourceType;
import org.banana_republic.utils.CardDeckEmptyException;

public class GameEngine {
    public static final int ROBBER_ROLL = 7;

    private final GameStorage state;
    private final TurnManager turnManager;
    private final Dice dice;
    private final ResourceManager resourceManager;
    private final ScoreManager scoreManager;
    private final MaritimeTradeManager maritimeTradeManager;
    private final DomesticTradeManager domesticTradeManager;

    private TurnPhase phase = TurnPhase.SETUP;
    private int lastRoll;

    public GameEngine(GameStorage state) {
        this(
                state,
                new TurnManager(),
                new Dice(),
                new ResourceManager(),
                new ScoreManager(),
                new MaritimeTradeManager(),
                new DomesticTradeManager()
        );
    }

    public GameEngine(
            GameStorage state,
            TurnManager turnManager,
            Dice dice,
            ResourceManager resourceManager,
            ScoreManager scoreManager,
            MaritimeTradeManager maritimeTradeManager,
            DomesticTradeManager domesticTradeManager
    ) {
        this.state = Objects.requireNonNull(state, "state must not be null");
        this.turnManager = Objects.requireNonNull(turnManager, "turnManager must not be null");
        this.dice = Objects.requireNonNull(dice, "dice must not be null");
        this.resourceManager = Objects.requireNonNull(resourceManager, "resourceManager must not be null");
        this.scoreManager = Objects.requireNonNull(scoreManager, "scoreManager must not be null");
        this.maritimeTradeManager = Objects.requireNonNull(maritimeTradeManager, "maritimeTradeManager must not be null");
        this.domesticTradeManager = Objects.requireNonNull(domesticTradeManager, "domesticTradeManager must not be null");
    }

    public void startGame() {
        if (state.isGameOver()) {
            phase = TurnPhase.GAME_OVER;
            return;
        }
        phase = TurnPhase.ROLL_DICE;
    }

    public int rollDice() {
        requirePhase(TurnPhase.ROLL_DICE);
        return resolveRoll(dice.roll());
    }

    public int rollDice(int dice1, int dice2) {
        requirePhase(TurnPhase.ROLL_DICE);
        return resolveRoll(dice.setDice(dice1, dice2));
    }

    private int resolveRoll(int roll) {
        this.lastRoll = roll;
        if (roll == ROBBER_ROLL) {
            // Pemain dengan kartu berlebih harus membuang; lalu robber dipindah.
            phase = TurnPhase.DISCARD;
        } else {
            produceResources(roll);
            phase = TurnPhase.TRADE_BUILD;
        }
        return roll;
    }

    public Map<Player, ResourceBundle> produceResources(int roll) {
        return resourceManager.produce(roll, state.getBoard(), bankStorage());
    }

    public Map<Player, ResourceBundle> applyDiscards(Map<Player, ResourceBundle> chosen) {
        requirePhase(TurnPhase.DISCARD);
        Map<Player, ResourceBundle> discarded =
                resourceManager.discardOnSeven(state.getAllPlayers(), chosen, bankStorage());
        phase = TurnPhase.ROBBER_MOVE;
        return discarded;
    }

    public ResourceType moveRobberAndSteal(HexCoordinate targetCoord, Player victim) {
        requirePhase(TurnPhase.ROBBER_MOVE);
        Objects.requireNonNull(targetCoord, "targetCoord must not be null");

        Board board = state.getBoard();
        Tile targetTile = board.getTile(targetCoord);
        if (targetTile == null) {
            throw new IllegalArgumentException("targetCoord is not part of the board");
        }
        board.moveRobber(targetCoord);

        ResourceType stolen = null;
        if (victim != null) {
            if (victim == getCurrentPlayer()) {
                throw new IllegalArgumentException("current player cannot steal from themselves");
            }
            if (!hasBuildingAdjacentTo(targetTile, victim)) {
                throw new IllegalArgumentException("victim has no building adjacent to the robber tile");
            }
            stolen = resourceManager.steal(victim, getCurrentPlayer());
        }

        phase = TurnPhase.TRADE_BUILD;
        return stolen;
    }

    private boolean hasBuildingAdjacentTo(Tile tile, Player player) {
        for (Intersection intersection : tile.getAdjIntersections()) {
            if (intersection == null) {
                continue;
            }
            Building building = intersection.getBuilding();
            if (building != null && building.getOwner() == player) {
                return true;
            }
        }
        return false;
    }

    public void domesticTrade(
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        requirePhase(TurnPhase.TRADE_BUILD);
        domesticTradeManager.domesticTrade(getCurrentPlayer(), targetPlayer, offeredResources, requestedResources);
    }

    public void maritimeTrade(
            ResourceType offeredResource,
            int offeredAmount,
            ResourceType requestedResource
    ) {
        requirePhase(TurnPhase.TRADE_BUILD);
        Collection<Harbor> harbors = state.getBoard().getHarbors();
        maritimeTradeManager.maritimeTrade(
                getCurrentPlayer(), offeredResource, offeredAmount, requestedResource, state.getBank(), harbors);
    }

    public ExperimentCard drawExperimentCard() throws CardDeckEmptyException {
        requirePhase(TurnPhase.TRADE_BUILD);
        ExperimentCard card = state.getDeck().remove();
        if (getCurrentPlayer() instanceof PlayerState ps) {
            ps.addCard(card);
        }
        return card;
    }

    public void playCard(ExperimentCard card) {
        requirePhase(TurnPhase.TRADE_BUILD);
        Objects.requireNonNull(card, "card must not be null");

        Player current = getCurrentPlayer();
        if (!(current instanceof PlayerState ps)) {
            throw new IllegalStateException("current player cannot hold cards");
        }
        if (!ps.getCards().contains(card)) {
            throw new IllegalArgumentException("current player does not own this card");
        }

        card.applyEffect(state, current);
        ps.removeCard(card);

        if (card instanceof KnightCard) {
            ps.incrementUsedKnights();
            scoreManager.updateLargestArmy(state.getAllPlayers());
        }
    }

    public Player endTurn() {
        requirePhase(TurnPhase.TRADE_BUILD, TurnPhase.END_TURN);
        phase = TurnPhase.END_TURN;

        updateStandings();

        Player winner = scoreManager.findWinner(state.getAllPlayers(), state.getBoard());
        if (winner != null) {
            state.declareWinner(winner);
            phase = TurnPhase.GAME_OVER;
            return winner;
        }

        state.nextPlayer();
        phase = TurnPhase.ROLL_DICE;
        return null;
    }

    public void updateStandings() {
        List<Player> players = state.getAllPlayers();
        Board board = state.getBoard();
        scoreManager.updateLongestRoad(players, board);
        scoreManager.updateLargestArmy(players);
    }

    public int getScore(Player player) {
        return scoreManager.calculateScore(player, state.getBoard());
    }

    public Map<Player, Integer> getScores() {
        Map<Player, Integer> scores = new LinkedHashMap<>();
        for (Player player : state.getAllPlayers()) {
            scores.put(player, getScore(player));
        }
        return scores;
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public int getLastRoll() {
        return lastRoll;
    }

    public Player getCurrentPlayer() {
        return state.getCurrentPlayer();
    }

    public boolean isGameOver() {
        return phase == TurnPhase.GAME_OVER || state.isGameOver();
    }

    public Player getWinner() {
        return state.getWinner();
    }

    public GameStorage getState() {
        return state;
    }

    public TurnManager getTurnManager() {
        return turnManager;
    }

    public Dice getDice() {
        return dice;
    }

    public ResourceManager getResourceManager() {
        return resourceManager;
    }

    public ScoreManager getScoreManager() {
        return scoreManager;
    }

    public MaritimeTradeManager getMaritimeTradeManager() {
        return maritimeTradeManager;
    }

    public DomesticTradeManager getDomesticTradeManager() {
        return domesticTradeManager;
    }

    private BankStorage bankStorage() {
        return (BankStorage) state.getBank();
    }

    private void requirePhase(TurnPhase... allowed) {
        for (TurnPhase candidate : allowed) {
            if (phase == candidate) {
                return;
            }
        }
        StringBuilder expected = new StringBuilder();
        for (int i = 0; i < allowed.length; i++) {
            if (i > 0) {
                expected.append(" or ");
            }
            expected.append(allowed[i]);
        }
        throw new IllegalStateException(
                "action requires phase " + expected + " but current phase is " + phase);
    }
}
