package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * A member's savings. The balance changes only through the methods here, and
 * each one returns the ledger entry that explains the change.
 */
@Entity
@Table(name = "savings_accounts")
public class SavingsAccount {

    public static final BigDecimal MINIMUM_BALANCE = new BigDecimal("20000.00");
    public static final String INTEREST_DESCRIPTION = "Monthly savings interest";

    private static final BigDecimal ANNUAL_INTEREST_RATE = new BigDecimal("0.05");
    private static final BigDecimal MAX_LOAN_MULTIPLIER = new BigDecimal("3");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    /** Optimistic lock: two simultaneous updates cannot overwrite each other. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected SavingsAccount() {
        // required by Hibernate
    }

    public static SavingsAccount openFor(User member) {
        SavingsAccount account = new SavingsAccount();
        account.user = member;
        return account;
    }

    public Transaction deposit(BigDecimal amount, String description) {
        Money.requirePositive(amount, "Deposit amount");
        balance = balance.add(amount);
        return Transaction.deposit(this, amount, description);
    }

    public Transaction withdraw(BigDecimal amount, String description) {
        Money.requirePositive(amount, "Withdrawal amount");
        BigDecimal remaining = balance.subtract(amount);
        if (remaining.compareTo(MINIMUM_BALANCE) < 0) {
            throw new DomainException("This would take the balance below the required minimum of UGX 20,000");
        }
        balance = remaining;
        return Transaction.withdrawal(this, amount, description);
    }

    /** One month of interest at 5% a year. */
    public Transaction postMonthlyInterest() {
        BigDecimal monthlyRate = ANNUAL_INTEREST_RATE.divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP);
        BigDecimal interest = Money.round(balance.multiply(monthlyRate));
        if (interest.signum() == 0) {
            throw new DomainException("The balance is too low to earn interest");
        }
        return deposit(interest, INTEREST_DESCRIPTION);
    }

    public BigDecimal maximumLoan() {
        return balance.multiply(MAX_LOAN_MULTIPLIER);
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public BigDecimal getBalance() { return balance; }
}
