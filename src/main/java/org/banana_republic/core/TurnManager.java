package org.banana_republic.core;

import org.banana_republic.player.Player;

public class TurnManager {
    /** Memulai giliran pemain aktif (set fase awal & mulai timer). */
    public void startTurn() {
        throw new UnsupportedOperationException("TurnManager.startTurn belum diimplementasi");
    }

    /** Mengakhiri giliran pemain aktif. */
    public void endTurn() {
        throw new UnsupportedOperationException("TurnManager.endTurn belum diimplementasi");
    }

    /** Memajukan giliran ke pemain berikutnya (searah jarum jam). */
    public void advanceToNextPlayer() {
        throw new UnsupportedOperationException("TurnManager.advanceToNextPlayer belum diimplementasi");
    }

    /** @return pemain yang sedang mendapat giliran. */
    public Player getCurrentPlayer() {
        throw new UnsupportedOperationException("TurnManager.getCurrentPlayer belum diimplementasi");
    }

    /** @return fase aktif di dalam giliran sekarang. */
    public TurnPhase getPhase() {
        throw new UnsupportedOperationException("TurnManager.getPhase belum diimplementasi");
    }

    /** Mengubah fase giliran aktif. */
    public void setPhase(TurnPhase phase) {
        throw new UnsupportedOperationException("TurnManager.setPhase belum diimplementasi");
    }

    /** Mereset state per-giliran (kartu dimainkan, kartu dibeli, dsb.). */
    public void resetTurnState() {
        throw new UnsupportedOperationException("TurnManager.resetTurnState belum diimplementasi");
    }
}
