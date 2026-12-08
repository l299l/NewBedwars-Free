package com.l299l.newbedwars.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TokensTest {
    @Test
    void replaceKeyHandlesBraces() {
        assertEquals("7 7", Tokens.replaceKey("/players/ {players}", "/players/", "7"));
    }
}
