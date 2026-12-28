package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.DomainException;

/** One password rule for every page. */
final class PasswordPolicy {

    private PasswordPolicy() {
    }

    static void check(String password) {
        if (password == null || !password.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}")) {
            throw new DomainException("Password must be at least 8 characters and contain both letters and numbers.");
        }
    }
}
