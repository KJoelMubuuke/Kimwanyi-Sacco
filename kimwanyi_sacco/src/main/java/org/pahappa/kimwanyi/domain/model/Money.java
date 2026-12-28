package org.pahappa.kimwanyi.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Shared rules for amounts of money. */
final class Money {

    private Money() {
    }

    static BigDecimal requirePositive(BigDecimal amount, String name) {
        if (amount == null || amount.signum() <= 0) {
            throw new DomainException(name + " must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new DomainException(name + " can have at most two decimal places");
        }
        return amount;
    }

    static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
