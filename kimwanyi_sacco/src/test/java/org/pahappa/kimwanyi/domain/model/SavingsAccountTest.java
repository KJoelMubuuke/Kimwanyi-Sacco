package org.pahappa.kimwanyi.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SavingsAccountTest {

    @Test
    @DisplayName("a deposit raises the balance and records it in the ledger")
    void deposit() {
        SavingsAccount account = Fixtures.savings("50000");

        Transaction entry = account.deposit(new BigDecimal("10000"), "Market day");

        assertEquals(new BigDecimal("60000"), account.getBalance());
        assertEquals(Transaction.DEPOSIT, entry.getType());
        assertEquals(new BigDecimal("60000"), entry.getBalanceAfter());
    }

    @Test
    @DisplayName("a member can withdraw down to exactly the minimum balance")
    void withdrawToMinimum() {
        SavingsAccount account = Fixtures.savings("50000");

        account.withdraw(new BigDecimal("30000"), "School fees");

        assertEquals(0, account.getBalance().compareTo(SavingsAccount.MINIMUM_BALANCE));
    }

    @Test
    @DisplayName("a withdrawal below the minimum is refused and changes nothing")
    void withdrawBelowMinimum() {
        SavingsAccount account = Fixtures.savings("50000");

        assertThrows(DomainException.class, () -> account.withdraw(new BigDecimal("30001"), null));

        assertEquals(new BigDecimal("50000"), account.getBalance());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "10.005"})
    @DisplayName("amounts must be positive and have at most two decimals")
    void invalidAmounts(String amount) {
        SavingsAccount account = Fixtures.savings("50000");

        assertThrows(DomainException.class, () -> account.deposit(new BigDecimal(amount), null));
        assertThrows(DomainException.class, () -> account.withdraw(new BigDecimal(amount), null));
    }

    @Test
    @DisplayName("monthly interest is one twelfth of 5% a year")
    void monthlyInterest() {
        SavingsAccount account = Fixtures.savings("1200000");

        assertEquals(new BigDecimal("5000.00"), account.postMonthlyInterest().getAmount());
    }

    @Test
    @DisplayName("an empty account earns no interest")
    void noInterestOnEmptyAccount() {
        assertThrows(DomainException.class, SavingsAccount.openFor(Fixtures.member())::postMonthlyInterest);
    }
}
