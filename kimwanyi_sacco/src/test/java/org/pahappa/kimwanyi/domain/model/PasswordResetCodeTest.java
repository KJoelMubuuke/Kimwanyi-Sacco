package org.pahappa.kimwanyi.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PasswordResetCodeTest {

    private static final Instant NOW = Instant.parse("2026-01-15T09:00:00Z");

    private final PasswordResetCode code = PasswordResetCode.issue(1L, NOW);
    private final String wrong = code.value().equals("000000") ? "111111" : "000000";

    @Test
    @DisplayName("the right code works once")
    void singleUse() {
        assertTrue(code.redeem(code.value(), NOW));
        assertFalse(code.redeem(code.value(), NOW));
    }

    @Test
    @DisplayName("the code expires after ten minutes")
    void expiry() {
        assertFalse(code.redeem(code.value(), NOW.plus(PasswordResetCode.LIFETIME)));
    }

    @Test
    @DisplayName("five wrong answers block the code, so it cannot be guessed")
    void attemptLimit() {
        for (int i = 0; i < PasswordResetCode.MAX_ATTEMPTS; i++) {
            assertFalse(code.redeem(wrong, NOW));
        }
        assertFalse(code.redeem(code.value(), NOW));
    }
}
