package com.l299l.newbedwars.panel.auth;

import java.util.concurrent.Semaphore;

public final class VerificationGate {
    public static final int DEFAULT_PERMITS = 2;

    private final Semaphore permits;

    public VerificationGate(int permits) {
        this.permits = new Semaphore(permits);
    }

    public boolean tryEnter() {
        return permits.tryAcquire();
    }

    public void leave() {
        permits.release();
    }
}
