package org.banana_republic.core;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class TurnTimer {

    public static final long DEFAULT_DURATION_MILLIS = 90_000L;

    private static final long TICK_MILLIS = 100L;

    private final long durationMillis;
    private final ScheduledExecutorService scheduler;

    private ScheduledFuture<?> tickTask;
    private long remainingMillis;
    private long deadlineMillis;
    private boolean running;
    private boolean paused;
    private Runnable onTimeout = () -> { };

    public TurnTimer() {
        this(DEFAULT_DURATION_MILLIS);
    }

    public TurnTimer(long durationMillis) {
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("durationMillis must be positive");
        }
        this.durationMillis = durationMillis;
        this.remainingMillis = durationMillis;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "turn-timer");
            thread.setDaemon(true);
            return thread;
        });
    }

    public synchronized void setOnTimeout(Runnable callback) {
        this.onTimeout = Objects.requireNonNull(callback, "callback must not be null");
    }

    public synchronized void startTimer() {
        remainingMillis = durationMillis;
        running = true;
        paused = false;
        deadlineMillis = System.currentTimeMillis() + remainingMillis;
        scheduleTicking();
    }

    public synchronized void pauseTimer() {
        if (!running || paused) {
            return;
        }
        refreshRemaining();
        paused = true;
        cancelTicking();
    }

    public synchronized void resumeTimer() {
        if (!running || !paused) {
            return;
        }
        paused = false;
        deadlineMillis = System.currentTimeMillis() + remainingMillis;
        scheduleTicking();
    }

    public synchronized void resetTimer() {
        cancelTicking();
        running = false;
        paused = false;
        remainingMillis = durationMillis;
    }

    public synchronized long getRemainingTimeMillis() {
        if (running && !paused) {
            refreshRemaining();
        }
        return Math.max(0L, remainingMillis);
    }

    public synchronized boolean isTimeUp() {
        return getRemainingTimeMillis() <= 0L;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    public synchronized void restoreState(long remainingMillis, boolean running, boolean paused) {
        if (remainingMillis < 0L) {
            throw new IllegalArgumentException("remainingMillis must not be negative");
        }

        cancelTicking();
        this.remainingMillis = Math.min(remainingMillis, durationMillis);
        this.running = running && this.remainingMillis > 0L;
        this.paused = this.running && paused;

        if (this.running && !this.paused) {
            deadlineMillis = System.currentTimeMillis() + this.remainingMillis;
            scheduleTicking();
        }
    }

    public void onTimeout() {
        Runnable callback;
        synchronized (this) {
            callback = onTimeout;
        }
        callback.run();
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    private void scheduleTicking() {
        cancelTicking();
        tickTask = scheduler.scheduleAtFixedRate(
                this::tick, TICK_MILLIS, TICK_MILLIS, TimeUnit.MILLISECONDS);
    }

    private void cancelTicking() {
        if (tickTask != null) {
            tickTask.cancel(false);
            tickTask = null;
        }
    }

    private void refreshRemaining() {
        remainingMillis = deadlineMillis - System.currentTimeMillis();
    }

    private void tick() {
        Runnable callback = null;
        synchronized (this) {
            if (!running || paused) {
                return;
            }
            refreshRemaining();
            if (remainingMillis <= 0L) {
                remainingMillis = 0L;
                running = false;
                cancelTicking();
                callback = onTimeout;
            }
        }
        if (callback != null) {
            try {
                callback.run();
            } catch (RuntimeException ignored) {
            }
        }
    }
}
