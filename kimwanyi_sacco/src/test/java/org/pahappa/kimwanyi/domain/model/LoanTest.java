package org.pahappa.kimwanyi.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class LoanTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 15, 9, 0);

    private static LoanApplication applicationFor(String amount) {
        return LoanApplication.submit(Fixtures.savings("100000"), new BigDecimal(amount), "Stock");
    }

    @Test
    @DisplayName("a member can borrow up to three times their savings")
    void loanLimit() {
        assertEquals(LoanApplication.Status.PENDING, applicationFor("300000").getStatus());
        assertThrows(DomainException.class, () -> applicationFor("300001"));
    }

    @Test
    @DisplayName("an approved loan costs a flat 10%")
    void approval() {
        Loan loan = applicationFor("200000").approve(Fixtures.admin(), NOW);

        assertEquals(new BigDecimal("20000.00"), loan.getInterestAmount());
        assertEquals(new BigDecimal("220000.00"), loan.getRemainingBalance());
        assertEquals(Loan.Status.ACTIVE, loan.getStatus());
    }

    @Test
    @DisplayName("only an administrator can review an application")
    void membersCannotReview() {
        LoanApplication application = applicationFor("200000");

        assertThrows(DomainException.class, () -> application.approve(Fixtures.member(), NOW));
        assertEquals(LoanApplication.Status.PENDING, application.getStatus());
    }

    @Test
    @DisplayName("an application is reviewed only once")
    void reviewedOnce() {
        LoanApplication application = applicationFor("200000");
        application.reject(Fixtures.admin(), "Savings too new", NOW);

        assertThrows(DomainException.class, () -> application.approve(Fixtures.admin(), NOW));
        assertEquals("Savings too new", application.getRejectionReason());
    }

    @Test
    @DisplayName("a loan closes when it is fully repaid")
    void repayment() {
        Loan loan = applicationFor("100000").approve(Fixtures.admin(), NOW);

        loan.repay(new BigDecimal("60000"));
        assertEquals(Loan.Status.ACTIVE, loan.getStatus());

        loan.repay(new BigDecimal("50000"));
        assertEquals(Loan.Status.REPAID, loan.getStatus());
        assertThrows(DomainException.class, () -> loan.repay(BigDecimal.ONE));
    }

    @Test
    @DisplayName("a member cannot repay more than they owe")
    void overpayment() {
        Loan loan = applicationFor("100000").approve(Fixtures.admin(), NOW);

        assertThrows(DomainException.class, () -> loan.repay(new BigDecimal("110001")));
    }
}
