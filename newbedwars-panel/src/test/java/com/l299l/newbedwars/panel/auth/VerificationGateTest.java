package com.l299l.newbedwars.panel.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerificationGateTest {
    @Test
    void letsOnlyTheConfiguredNumberInAndNeverBlocks() {
        VerificationGate gate = new VerificationGate(VerificationGate.DEFAULT_PERMITS);
        assertTrue(gate.tryEnter());
        assertTrue(gate.tryEnter());
        assertFalse(gate.tryEnter());
        gate.leave();
        assertTrue(gate.tryEnter());
    }
}
