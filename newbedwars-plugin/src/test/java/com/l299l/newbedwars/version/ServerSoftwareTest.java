package com.l299l.newbedwars.version;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerSoftwareTest {

    @Test
    void paperIsDetectedInTheTestEnvironment() {
        assertTrue(ServerSoftware.isPaper(getClass().getClassLoader()));
    }

    @Test
    void checkRejectsSpigotBeforeLookingAtTheVersion() {
        assertEquals(ServerSoftware.Check.NOT_PAPER, ServerSoftware.check(false, "1.21.4-R0.1-SNAPSHOT"));
        assertEquals(ServerSoftware.Check.NOT_PAPER, ServerSoftware.check(false, "1.17.1-R0.1-SNAPSHOT"));
    }

    @Test
    void checkRejectsOldPaper() {
        assertEquals(ServerSoftware.Check.TOO_OLD, ServerSoftware.check(true, "1.21.3-R0.1-SNAPSHOT"));
        assertEquals(ServerSoftware.Check.TOO_OLD, ServerSoftware.check(true, "1.17.1-R0.1-SNAPSHOT"));
    }

    @Test
    void checkAcceptsSupportedPaper() {
        assertEquals(ServerSoftware.Check.OK, ServerSoftware.check(true, "1.21.4-R0.1-SNAPSHOT"));
        assertEquals(ServerSoftware.Check.OK, ServerSoftware.check(true, "26.3.build.237-stable"));
    }
}
