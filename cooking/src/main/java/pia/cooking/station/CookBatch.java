package pia.cooking.station;

import java.util.UUID;

record CookBatch<T, R>(T result, R recipe, int grade, UUID cookerId, long startedAt, int seconds) {
    static <T, R> CookBatch<T, R> start(
            T result, R recipe, int grade, UUID cookerId, long now, int seconds) {
        return new CookBatch<>(result, recipe, grade, cookerId, now, Math.max(0, seconds));
    }

    long readyAt() {
        return startedAt + seconds * 1000L;
    }

    boolean ready(long now) {
        return now >= readyAt();
    }

    long remainingSeconds(long now) {
        return ready(now) ? 0 : Math.ceilDiv(readyAt() - now, 1000L);
    }
}
