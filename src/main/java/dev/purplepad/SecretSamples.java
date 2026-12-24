package dev.purplepad;

import java.util.Optional;

/** Per-run lifetime counts received from the server's /secretcount command. */
final class SecretSamples {
    private long start = -1, latest = -1;
    private boolean receivedEnd;
    private long bossDelta = -1;

    void recordBoss(long total) {
        latest = total;
        if (start >= 0 && total >= start) bossDelta = total - start;
    }

    Optional<Long> bossCheckpoint() {
        return bossDelta < 0 ? Optional.empty() : Optional.of(bossDelta);
    }

    void record(long total, int query, boolean end) {
        if (start < 0 && query == 1 && !end) start = total;
        latest = total;
        receivedEnd |= end;
    }

    Optional<Long> delta(boolean finished) {
        if (start < 0 || latest < start || (finished && !receivedEnd)) return Optional.empty();
        return Optional.of(latest - start);
    }
}
