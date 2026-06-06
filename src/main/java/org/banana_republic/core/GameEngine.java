package org.banana_republic.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Stack;

import org.banana_republic.board.Board;
import org.banana_republic.board.Dice;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.KnightCard;
import org.banana_republic.card.MonopolyCard;
import org.banana_republic.card.RoadBuildingCard;
import org.banana_republic.card.VictoryPointCard;
import org.banana_republic.core.action.Action;
import org.banana_republic.core.action.DomesticTradeManager;
import org.banana_republic.core.action.MaritimeTradeManager;
import org.banana_republic.core.resource.ResourceManager;
import org.banana_republic.core.resource.ScoreManager;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.Bank;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceBundle;
import org.banana_republic.resource.ResourceType;
import org.banana_republic.utils.CardDeckEmptyException;

public class GameEngine {
    public static final int ROBBER_ROLL = 7;

    private static final ResourceBundle CARD_COST = new ResourceBundle.Builder()
            .add(ResourceType.IRON, 1)
            .add(ResourceType.BANANA, 1)
            .add(ResourceType.WHEAT, 1)
            .build();

    private final GameStorage state;
    private final TurnManager turnManager;
    private final Dice dice;
    private final ResourceManager resourceManager;
    private final ScoreManager scoreManager;
    private final MaritimeTradeManager maritimeTradeManager;
    private final DomesticTradeManager domesticTradeManager;

    private final Map<Player, PlayerStrategy> botStrategies = new LinkedHashMap<>();

    private int lastRoll;
    private RobberStealEvent lastRobberStealEvent;

    private List<Integer> setupOrder;
    private int setupPointer;
    private int firstPlayerIndex;

    public GameEngine(GameStorage state) {
        this(
                state,
                new TurnManager(state),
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
        this.turnManager.setOnTimeout(this::handleTimeout);
    }

    public synchronized void startGame() {
        if (state.isGameOver()) {
            turnManager.setPhase(TurnPhase.GAME_OVER);
            return;
        }
        turnManager.startTurn();
    }

    public synchronized void beginSetup(int firstPlayerIndex) {
        int playerCount = state.getAllPlayers().size();
        if (firstPlayerIndex < 0 || firstPlayerIndex >= playerCount) {
            throw new IllegalArgumentException("firstPlayerIndex is outside player list");
        }

        this.firstPlayerIndex = firstPlayerIndex;
        this.setupOrder = new ArrayList<>(playerCount * 2);
        for (int i = 0; i < playerCount; i++) {
            setupOrder.add((firstPlayerIndex + i) % playerCount);
        }
        for (int i = 0; i < playerCount; i++) {
            setupOrder.add((firstPlayerIndex + (playerCount - 1 - i)) % playerCount);
        }

        this.setupPointer = 0;
        state.setCurrentPlayerIndex(setupOrder.get(0));
        turnManager.setPhase(TurnPhase.SETUP);
    }

    public synchronized void placeInitialSettlement(Intersection intersection, Path pipe) {
        requirePhase(TurnPhase.SETUP);
        Objects.requireNonNull(intersection, "intersection must not be null");
        Objects.requireNonNull(pipe, "pipe must not be null");

        if (intersection.getBuilding() != null) {
            throw new IllegalArgumentException("intersection already occupied");
        }
        if (violatesDistanceRule(intersection)) {
            throw new IllegalArgumentException("distance rule violated");
        }
        if (!intersection.getAdjPath().contains(pipe)) {
            throw new IllegalArgumentException("pipe must connect to the placed settlement");
        }
        if (pipe.getPipe() != null) {
            throw new IllegalArgumentException("path already has a pipe");
        }

        Player player = state.getCurrentPlayer();
        intersection.setBuilding(new WatchPost(player));
        pipe.setPipe(new TransportPipe(player));
        if (player instanceof PlayerState ps) {
            ps.takeBuilding(BuildingType.WATCHPOST);
            ps.takeBuilding(BuildingType.TRANSPORT_PIPE);
        }

        boolean secondRound = setupPointer >= state.getAllPlayers().size();
        if (secondRound) {
            grantInitialResources(intersection, player);
        }

        setupPointer++;
        if (setupPointer >= setupOrder.size()) {
            state.setCurrentPlayerIndex(firstPlayerIndex);
            turnManager.startTurn();
        } else {
            state.setCurrentPlayerIndex(setupOrder.get(setupPointer));
        }
    }

    public synchronized void placeBotInitialSettlement() {
        requirePhase(TurnPhase.SETUP);
        Board board = state.getBoard();
        for (Intersection intersection : board.getIntersections()) {
            if (intersection.getBuilding() != null || violatesDistanceRule(intersection)) {
                continue;
            }
            for (Path pipe : intersection.getAdjPath()) {
                if (pipe.getPipe() == null) {
                    placeInitialSettlement(intersection, pipe);
                    return;
                }
            }
        }
        throw new IllegalStateException("no valid initial placement available for bot");
    }

    private void grantInitialResources(Intersection intersection, Player player) {
        Bank bank = state.getBank();
        for (Tile tile : intersection.getAdjTiles()) {
            if (tile == null) {
                continue;
            }
            ResourceType resource = tile.getResource();
            if (resource != null && bank.hasResource(resource, 1)) {
                bank.takeResource(resource, 1);
                player.addResource(resource, 1);
            }
        }
    }

    public synchronized int rollDice() {
        requirePhase(TurnPhase.ROLL_DICE);
        return resolveRoll(dice.roll());
    }

    public synchronized int rollDice(int dice1, int dice2) {
        requirePhase(TurnPhase.ROLL_DICE);
        return resolveRoll(dice.setDice(dice1, dice2));
    }

    private int resolveRoll(int roll) {
        this.lastRoll = roll;
        if (roll == ROBBER_ROLL) {
            turnManager.setPhase(TurnPhase.DISCARD);
        } else {
            produceResources(roll);
            enterTradeBuild();
        }
        return roll;
    }

    public synchronized Map<Player, ResourceBundle> produceResources(int roll) {
        return resourceManager.produce(roll, state.getBoard(), bankStorage());
    }

    public synchronized Map<Player, Integer> getDiscardRequirements() {
        Map<Player, Integer> requirements = new LinkedHashMap<>();
        for (Player player : state.getAllPlayers()) {
            int total = totalResources(player);
            if (total > ResourceManager.DISCARD_THRESHOLD) {
                requirements.put(player, total / 2);
            }
        }
        return requirements;
    }

    public synchronized Map<Player, ResourceBundle> applyDiscards(Map<Player, ResourceBundle> chosen) {
        requirePhase(TurnPhase.DISCARD);
        Map<Player, ResourceBundle> discarded =
                resourceManager.discardOnSeven(state.getAllPlayers(), chosen, bankStorage());
        turnManager.setPhase(TurnPhase.ROBBER_MOVE);
        return discarded;
    }

    public synchronized ResourceType moveRobberAndSteal(HexCoordinate targetCoord, Player victim) {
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

        lastRobberStealEvent = new RobberStealEvent(getCurrentPlayer(), targetCoord, victim, stolen);
        enterTradeBuild();
        return stolen;
    }

    public synchronized List<Player> getStealTargets(HexCoordinate robberCoord) {
        Tile tile = state.getBoard().getTile(robberCoord);
        List<Player> targets = new ArrayList<>();
        if (tile == null) {
            return targets;
        }
        Player current = getCurrentPlayer();
        for (Intersection intersection : tile.getAdjIntersections()) {
            if (intersection == null) {
                continue;
            }
            Building building = intersection.getBuilding();
            if (building == null) {
                continue;
            }
            Player owner = building.getOwner();
            if (owner != current && totalResources(owner) > 0 && !targets.contains(owner)) {
                targets.add(owner);
            }
        }
        return targets;
    }

    public synchronized List<Player> getEligibleTradeTargets(Map<ResourceType, Integer> requested) {
        return domesticTradeManager.getEligibleTargets(getCurrentPlayer(), requested, state.getAllPlayers());
    }

    public synchronized void domesticTrade(
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        requirePhase(TurnPhase.TRADE_BUILD);
        if (isBotPlayer(getCurrentPlayer()) && !isBotPlayer(targetPlayer)) {
            throw new BotTradeOfferException(targetPlayer, offeredResources, requestedResources);
        }
        domesticTradeManager.domesticTrade(getCurrentPlayer(), targetPlayer, offeredResources, requestedResources);
    }

    public synchronized void confirmBotDomesticTrade(
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        requirePhase(TurnPhase.TRADE_BUILD);
        if (!isBotPlayer(getCurrentPlayer())) {
            throw new IllegalStateException("current player is not a bot");
        }
        domesticTradeManager.domesticTrade(getCurrentPlayer(), targetPlayer, offeredResources, requestedResources);
    }

    public synchronized void maritimeTrade(
            ResourceType offeredResource,
            int offeredAmount,
            ResourceType requestedResource
    ) {
        requirePhase(TurnPhase.TRADE_BUILD);
        Collection<Harbor> harbors = state.getBoard().getHarbors();
        maritimeTradeManager.maritimeTrade(
                getCurrentPlayer(), offeredResource, offeredAmount, requestedResource, state.getBank(), harbors);
    }

    public synchronized void buildSettlement(Intersection intersection) {
        requirePhase(TurnPhase.TRADE_BUILD);
        GameState.placementManager.buildPost(state, intersection);
    }

    public synchronized void upgradeToLab(Intersection intersection) {
        requirePhase(TurnPhase.TRADE_BUILD);
        GameState.placementManager.buildLab(state, intersection);
    }
    public synchronized void buildPipe(Path path) {
        requirePhase(TurnPhase.TRADE_BUILD);
        GameState.placementManager.buildPipe(state, path);
    }

    public synchronized ExperimentCard drawExperimentCard() throws CardDeckEmptyException {
        requirePhase(TurnPhase.TRADE_BUILD);
        if (state.getDeck().size() <= 0) {
            throw new IllegalStateException("deck is empty");
        }
        resourceManager.payCost(getCurrentPlayer(), CARD_COST, bankStorage());
        ExperimentCard card = state.getDeck().remove();
        if (getCurrentPlayer() instanceof PlayerState ps) {
            ps.addCard(card);
        }
        turnManager.markCardBought(card);
        return card;
    }

    public synchronized void playCard(ExperimentCard card, Player effectTarget) {
        requirePhase(TurnPhase.TRADE_BUILD);
        Objects.requireNonNull(card, "card must not be null");

        Player current = getCurrentPlayer();
        if (!(current instanceof PlayerState ps)) {
            throw new IllegalStateException("current player cannot hold cards");
        }
        if (!ps.getCards().contains(card)) {
            throw new IllegalArgumentException("current player does not own this card");
        }

        if (card instanceof VictoryPointCard) {
            int total = scoreManager.calculateScore(current, state.getBoard());
            if (total < ScoreManager.WINNING_SCORE) {
                throw new IllegalStateException(
                    "Victory Point Card masih rahasia dan hanya boleh diungkap saat mencapai 10 poin");
            }
            state.declareWinner(current);
            turnManager.setPhase(TurnPhase.GAME_OVER);
            turnManager.getTimer().shutdown();
            return;
        }

        if (turnManager.hasCardPlayedThisTurn()) {
            throw new IllegalStateException("only one card may be played per turn");
        }
        if (turnManager.wasBoughtThisTurn(card)) {
            throw new IllegalStateException("a card bought this turn cannot be played");
        }

        card.applyEffect(state, effectTarget);
        ps.removeCard(card);
        turnManager.markCardPlayed();

        if (card instanceof KnightCard) {
            ps.incrementUsedKnights();
            scoreManager.updateLargestArmy(state.getAllPlayers());
        }
    }

    public synchronized void playCard(ExperimentCard card) {
        playCard(card, getCurrentPlayer());
    }

    public synchronized Player endTurn() {
        requirePhase(TurnPhase.TRADE_BUILD, TurnPhase.END_TURN);
        turnManager.endTurn();
        updateStandings();

        Player current = state.getCurrentPlayer();
        if (scoreManager.calculateScore(current, state.getBoard()) >= ScoreManager.WINNING_SCORE) {
            state.declareWinner(current);
            turnManager.setPhase(TurnPhase.GAME_OVER);
            turnManager.getTimer().shutdown();
            return current;
        }

        turnManager.advanceToNextPlayer();
        turnManager.startTurn();
        return null;
    }

    public synchronized void updateStandings() {
        List<Player> players = state.getAllPlayers();
        Board board = state.getBoard();
        scoreManager.updateLongestRoad(players, board);
        scoreManager.updateLargestArmy(players);
    }

    private void handleTimeout() {
        synchronized (this) {
            if (turnManager.getPhase() == TurnPhase.TRADE_BUILD) {
                endTurn();
            }
        }
    }

    public synchronized TurnPhase getPhase() {
        return turnManager.getPhase();
    }

    public synchronized int getLastRoll() {
        return lastRoll;
    }

    public synchronized RobberStealEvent getLastRobberStealEvent() {
        return lastRobberStealEvent;
    }

    public synchronized void restoreLastRoll(int lastRoll) {
        if (lastRoll < 0) {
            throw new IllegalArgumentException("lastRoll must not be negative");
        }
        this.lastRoll = lastRoll;
    }

    public synchronized Player getCurrentPlayer() {
        return state.getCurrentPlayer();
    }

    public synchronized boolean isGameOver() {
        return turnManager.getPhase() == TurnPhase.GAME_OVER || state.isGameOver();
    }

    public synchronized Player getWinner() {
        return state.getWinner();
    }

    public synchronized int getScore(Player player) {
        return scoreManager.calculateScore(player, state.getBoard());
    }

    public synchronized Map<Player, Integer> getScores() {
        Map<Player, Integer> scores = new LinkedHashMap<>();
        for (Player player : state.getAllPlayers()) {
            scores.put(player, getScore(player));
        }
        return scores;
    }

    public void registerBotStrategy(Player player, PlayerStrategy strategy) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(strategy, "strategy must not be null");
        botStrategies.put(player, strategy);
    }

    public boolean isBotPlayer(Player player) {
        return botStrategies.containsKey(player);
    }

    public synchronized String getBotStrategyName(Player player) {
        PlayerStrategy strategy = botStrategies.get(player);
        return strategy == null ? null : strategy.getClass().getSimpleName();
    }

    public synchronized void runBotTurnIfNeeded() {
        if (getPhase() != TurnPhase.ROLL_DICE) {
            return;
        }
        PlayerStrategy strategy = botStrategies.get(getCurrentPlayer());
        if (strategy == null) {
            return;
        }
        executeBotTurn(strategy);
    }

    public synchronized void continueBotTurnIfNeeded() {
        if (getPhase() != TurnPhase.TRADE_BUILD) {
            return;
        }
        PlayerStrategy strategy = botStrategies.get(getCurrentPlayer());
        if (strategy == null) {
            return;
        }
        executeBotActions(strategy);
    }

    private void executeBotTurn(PlayerStrategy strategy) {
        int roll = rollDice();
        if (roll == ROBBER_ROLL) {
            handleBotDiscard();
            handleBotRobberMove();
        }

        if (getPhase() != TurnPhase.TRADE_BUILD) {
            return;
        }

        executeBotActions(strategy);
    }

    private void executeBotActions(PlayerStrategy strategy) {
        int maxActions = 30;
        int failCount = 0;
        for (int i = 0; i < maxActions && getPhase() == TurnPhase.TRADE_BUILD; i++) {
            Action action = strategy.takeTurn(state);
            if (action == null) {
                break;
            }
            try {
                action.execute(this);
                failCount = 0;
            } catch (BotTradeOfferException e) {
                throw e;
            } catch (Exception e) {
                System.err.println("Bot action failed: " + e.getMessage());
                if (++failCount >= 3) {
                    break;
                }
            }
        }

        if (getPhase() == TurnPhase.TRADE_BUILD) {
            endTurn();
        }
    }

    private void handleBotDiscard() {
        if (getPhase() != TurnPhase.DISCARD) {
            return;
        }
        Map<Player, Integer> requirements = getDiscardRequirements();
        Map<Player, ResourceBundle> discards = new LinkedHashMap<>();
        for (Map.Entry<Player, Integer> entry : requirements.entrySet()) {
            discards.put(entry.getKey(), buildAutoDiscard(entry.getKey(), entry.getValue()));
        }
        applyDiscards(discards);
    }

    private ResourceBundle buildAutoDiscard(Player player, int count) {
        ResourceBundle.Builder builder = new ResourceBundle.Builder();
        int remaining = count;
        for (ResourceType type : ResourceType.values()) {
            if (remaining <= 0) {
                break;
            }
            int toDiscard = Math.min(player.getResourceCount(type), remaining);
            if (toDiscard > 0) {
                builder.add(type, toDiscard);
                remaining -= toDiscard;
            }
        }
        return builder.build();
    }

    private void handleBotRobberMove() {
        if (getPhase() != TurnPhase.ROBBER_MOVE) {
            return;
        }
        Board board = state.getBoard();
        HexCoordinate currentRobber = board.getRobberTile().getHexCoordinate();
        Tile bestTile = null;
        Player bestVictim = null;
        int bestVictimResources = -1;

        for (Tile tile : board.getTiles()) {
            if (tile.getHexCoordinate().equals(currentRobber)) {
                continue;
            }
            for (Player target : getStealTargets(tile.getHexCoordinate())) {
                int resources = totalResources(target);
                if (resources > bestVictimResources) {
                    bestTile = tile;
                    bestVictim = target;
                    bestVictimResources = resources;
                }
            }
            if (bestTile == null) {
                bestTile = tile;
            }
        }

        if (bestTile != null) {
            moveRobberAndSteal(bestTile.getHexCoordinate(), bestVictim);
        }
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

    public record RobberStealEvent(Player actor, HexCoordinate targetCoord, Player victim, ResourceType stolenResource) {}

    public MaritimeTradeManager getMaritimeTradeManager() {
        return maritimeTradeManager;
    }

    public DomesticTradeManager getDomesticTradeManager() {
        return domesticTradeManager;
    }

    public Stack<? extends ExperimentCard> getStackCards() {
        Stack<ExperimentCard> cards = new Stack<>();

        for (int i = 0; i < 14; i++) {
            cards.push(new KnightCard());
        }

        for (int i = 0; i < 5; i++) {
            cards.push(new VictoryPointCard());
        }

        for (int i = 0; i < 2; i++) {
            cards.push(new RoadBuildingCard());
        }

        for (int i = 0; i < 2; i++) {
            cards.push(new MonopolyCard());
        }

        return cards;
    }

    private void enterTradeBuild() {
        turnManager.setPhase(TurnPhase.TRADE_BUILD);
        turnManager.startTimer();
    }

    private boolean violatesDistanceRule(Intersection intersection) {
        for (Intersection neighbor : intersection.getAdjIntersection()) {
            if (neighbor != null && neighbor.getBuilding() != null) {
                return true;
            }
        }
        return false;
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

    private int totalResources(Player player) {
        int total = 0;
        for (ResourceType type : ResourceType.values()) {
            total += player.getResourceCount(type);
        }
        return total;
    }

    private BankStorage bankStorage() {
        return (BankStorage) state.getBank();
    }

    private void requirePhase(TurnPhase... allowed) {
        TurnPhase current = turnManager.getPhase();
        for (TurnPhase candidate : allowed) {
            if (current == candidate) {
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
                "action requires phase " + expected + " but current phase is " + current);
    }
}
