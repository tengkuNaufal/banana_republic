package org.banana_republic.core;

public class TurnTimer {

    /** Memulai timer giliran. */
    public void startTimer() {
        throw new UnsupportedOperationException("TurnTimer.startTimer belum diimplementasi");
    }

    /** Menjeda timer giliran. */
    public void pauseTimer() {
        throw new UnsupportedOperationException("TurnTimer.pauseTimer belum diimplementasi");
    }

    /** Melanjutkan timer giliran yang dijeda. */
    public void resumeTimer() {
        throw new UnsupportedOperationException("TurnTimer.resumeTimer belum diimplementasi");
    }

    /** Mereset timer giliran ke durasi awal. */
    public void resetTimer() {
        throw new UnsupportedOperationException("TurnTimer.resetTimer belum diimplementasi");
    }

    /** @return sisa waktu giliran dalam milidetik. */
    public long getRemainingTimeMillis() {
        throw new UnsupportedOperationException("TurnTimer.getRemainingTimeMillis belum diimplementasi");
    }

    /** @return {@code true} bila waktu giliran sudah habis. */
    public boolean isTimeUp() {
        throw new UnsupportedOperationException("TurnTimer.isTimeUp belum diimplementasi");
    }

    /** Aksi yang dijalankan saat timer giliran habis. */
    public void onTimeout() {
        throw new UnsupportedOperationException("TurnTimer.onTimeout belum diimplementasi");
    }
}
