package com.l299l.newbedwars.panel.auth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class LoginLimiter {
    private static final long BUSY_MILLIS = 1000;

    private record Entry(int failures, long firstFailure, long lockedUntil, boolean noticed, int inFlight) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final long lockMillis;
    private final LongSupplier clock;

    public LoginLimiter(int maxAttempts, long lockMillis, LongSupplier clock) {
        this.maxAttempts = Math.max(1, maxAttempts);
        this.lockMillis = lockMillis;
        this.clock = clock;
    }

    public long lockedFor(String key) {
        Entry entry = entries.get(key);
        if (entry == null) return 0;
        long left = entry.lockedUntil() - clock.getAsLong();
        return Math.max(0, left);
    }

    public long begin(String key) {
        long now = clock.getAsLong();
        long[] wait = new long[1];
        entries.compute(key, (k, old) -> {
            if (old == null || (old.lockedUntil() <= now && now - old.firstFailure() > lockMillis && old.inFlight() == 0)) {
                old = new Entry(0, now, 0, false, 0);
            }
            if (old.lockedUntil() > now) {
                wait[0] = old.lockedUntil() - now;
                return old;
            }
            if (old.failures() + old.inFlight() >= maxAttempts) {
                wait[0] = BUSY_MILLIS;
                return old;
            }
            return new Entry(old.failures(), old.failures() == 0 && old.inFlight() == 0 ? now : old.firstFailure(),
                    old.lockedUntil(), old.noticed(), old.inFlight() + 1);
        });
        return wait[0];
    }

    public void end(String key) {
        entries.computeIfPresent(key, (k, old) -> {
            int inFlight = Math.max(0, old.inFlight() - 1);
            if (old.failures() == 0 && inFlight == 0 && old.lockedUntil() <= clock.getAsLong()) return null;
            return new Entry(old.failures(), old.firstFailure(), old.lockedUntil(), old.noticed(), inFlight);
        });
    }

    public void failure(String key) {
        long now = clock.getAsLong();
        entries.compute(key, (k, old) -> {
            int inFlight = old == null ? 0 : Math.max(0, old.inFlight() - 1);
            if (old == null || (old.lockedUntil() <= now && now - old.firstFailure() > lockMillis)) {
                old = new Entry(0, now, 0, false, inFlight);
            }
            if (old.lockedUntil() > now) return new Entry(old.failures(), old.firstFailure(), old.lockedUntil(), old.noticed(), inFlight);
            int failures = old.failures() + 1;
            if (failures >= maxAttempts) return new Entry(0, now, now + lockMillis, false, inFlight);
            return new Entry(failures, old.failures() == 0 ? now : old.firstFailure(), 0, false, inFlight);
        });
    }

    public boolean noticeLock(String key) {
        long now = clock.getAsLong();
        boolean[] first = new boolean[1];
        entries.computeIfPresent(key, (k, old) -> {
            if (old.lockedUntil() <= now || old.noticed()) return old;
            first[0] = true;
            return new Entry(old.failures(), old.firstFailure(), old.lockedUntil(), true, old.inFlight());
        });
        return first[0];
    }

    public void success(String key) {
        entries.remove(key);
    }

    public void cleanup() {
        long now = clock.getAsLong();
        entries.values().removeIf(e -> e.inFlight() == 0 && e.lockedUntil() <= now && now - e.firstFailure() > lockMillis);
    }
}
