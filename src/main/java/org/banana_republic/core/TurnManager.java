package org.banana_republic.core;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.banana_republic.card.ExperimentCard;
import org.banana_republic.player.Player;

public class TurnManager {

    private final GameStorage state;
    private final TurnTimer timer;

    private TurnPhase phase = TurnPhase.SETUP;
    private boolean cardPlayedThisTurn;
    private final Set<ExperimentCard> cardsBoughtThisTurn = new HashSet<>();

    public TurnManager(GameStorage state) {
        this(state, new TurnTimer());
    }

    public TurnManager(GameStorage state, TurnTimer timer) {
        this.state = Objects.requireNonNull(state, "state must not be null");
        this.timer = Objects.requireNonNull(timer, "timer must not be null");
    }

    public void startTurn() {
        phase = TurnPhase.ROLL_DICE;
        resetTurnState();
    }

    public void endTurn() {
        phase = TurnPhase.END_TURN;
        timer.resetTimer();
    }

    public void advanceToNextPlayer() {
        state.nextPlayer();
    }

    public Player getCurrentPlayer() {
        return state.getCurrentPlayer();
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = Objects.requireNonNull(phase, "phase must not be null");
    }

    public void resetTurnState() {
        cardPlayedThisTurn = false;
        cardsBoughtThisTurn.clear();
    }

    public boolean hasCardPlayedThisTurn() {
        return cardPlayedThisTurn;
    }

    public void markCardPlayed() {
        cardPlayedThisTurn = true;
    }

    public void markCardBought(ExperimentCard card) {
        cardsBoughtThisTurn.add(Objects.requireNonNull(card, "card must not be null"));
    }

    public boolean wasBoughtThisTurn(ExperimentCard card) {
        return cardsBoughtThisTurn.contains(card);
    }
    
    public TurnTimer getTimer() {
        return timer;
    }

    public void setOnTimeout(Runnable callback) {
        timer.setOnTimeout(callback);
    }

    public void startTimer() {
        timer.startTimer();
    }

    public void pauseTimer() {
        timer.pauseTimer();
    }

    public void resumeTimer() {
        timer.resumeTimer();
    }

    public void resetTimer() {
        timer.resetTimer();
    }

    public void restoreTimer(long remainingMillis, boolean running, boolean paused) {
        timer.restoreState(remainingMillis, running, paused);
    }

    public long getRemainingTimeMillis() {
        return timer.getRemainingTimeMillis();
    }

    public boolean isTimeUp() {
        return timer.isTimeUp();
    }
}
