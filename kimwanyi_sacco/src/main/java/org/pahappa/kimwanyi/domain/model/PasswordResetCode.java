package org.pahappa.kimwanyi.domain.model;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/**
 * A single-use, six-digit password reset code. Six digits are only safe if they
 * are unpredictable, short-lived and cannot be guessed repeatedly, so this
 * class enforces all three.
 */
public final class PasswordResetCode implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final Duration LIFETIME = Duration.ofMinutes(10);
    public static final int MAX_ATTEMPTS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final Long userId;
    private final String value;
    private final Instant expiresAt;
    private int failedAttempts;
    private boolean used;

    private PasswordResetCode(Long userId, String value, Instant expiresAt) {
        this.userId = userId;
        this.value = value;
        this.expiresAt = expiresAt;
    }

    public static PasswordResetCode issue(Long userId, Instant now) {
        return new PasswordResetCode(userId, String.format("%06d", RANDOM.nextInt(1_000_000)), now.plus(LIFETIME));
    }

    /** Uses up the code if the answer is right. A wrong answer counts towards the limit. */
    public synchronized boolean redeem(String candidate, Instant now) {
        if (used || failedAttempts >= MAX_ATTEMPTS || !now.isBefore(expiresAt)) {
            return false;
        }
        used = candidate != null && MessageDigest.isEqual(
                value.getBytes(StandardCharsets.UTF_8), candidate.trim().getBytes(StandardCharsets.UTF_8));
        if (!used) {
            failedAttempts++;
        }
        return used;
    }

    public Long userId() { return userId; }

    /** The code to send to the member. Never log this value. */
    public String value() { return value; }
}
