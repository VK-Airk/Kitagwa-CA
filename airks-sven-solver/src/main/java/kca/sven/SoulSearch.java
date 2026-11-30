package kca.sven;

/** Limits idle world queries. A visible spawn announcement wakes the search immediately. */
final class SoulSearch {
    private int idleAttempts, nextScanTick, burstUntilTick;

    void reset() { idleAttempts = nextScanTick = burstUntilTick = 0; }

    void announced(int tick, String message) {
        if (message.contains("Packmaster Soul spawned")) {
            nextScanTick = tick;
            burstUntilTick = tick + 20;
            idleAttempts = 0;
        }
    }

    boolean due(int tick) {
        if (tick < nextScanTick) return false;
        // Start at normal cadence. Back off after ten unsuccessful acquisition attempts.
        nextScanTick = tick + (tick < burstUntilTick ? 1 : idleAttempts >= 10 ? 12 : 4);
        if (idleAttempts < 10) idleAttempts++;
        return true;
    }
}
