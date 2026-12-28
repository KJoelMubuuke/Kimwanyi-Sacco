package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** An approved loan with flat 10% interest. */
@Entity
@Table(name = "loans")
public class Loan {

    public enum Status { ACTIVE, REPAID }

    private static final BigDecimal INTEREST_RATE = new BigDecimal("0.10");
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "loan_application_id", nullable = false, unique = true)
    private LoanApplication loanApplication;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "principal", nullable = false, precision = 19, scale = 2)
    private BigDecimal principal;

    @Column(name = "interest_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal interestAmount;

    @Column(name = "total_repayable", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalRepayable;

    @Column(name = "remaining_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal remainingBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.ACTIVE;

    @ManyToOne
    @JoinColumn(name = "approved_by_user_id", nullable = false)
    private User approvedBy;

    @Column(name = "approved_at", nullable = false)
    private LocalDateTime approvedAt;

    /** Optimistic lock: two simultaneous repayments cannot overwrite each other. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected Loan() {
        // required by Hibernate
    }

    static Loan from(LoanApplication application, User admin, LocalDateTime now) {
        Loan loan = new Loan();
        loan.loanApplication = application;
        loan.user = application.getUser();
        loan.principal = application.getRequestedAmount();
        loan.interestAmount = Money.round(loan.principal.multiply(INTEREST_RATE));
        loan.totalRepayable = loan.principal.add(loan.interestAmount);
        loan.remainingBalance = loan.totalRepayable;
        loan.approvedBy = admin;
        loan.approvedAt = now;
        return loan;
    }

    public LoanRepayment repay(BigDecimal amount) {
        Money.requirePositive(amount, "Repayment amount");
        if (status != Status.ACTIVE) {
            throw new DomainException("This loan is already repaid");
        }
        if (amount.compareTo(remainingBalance) > 0) {
            throw new DomainException("Repayment is more than the remaining loan balance");
        }
        remainingBalance = remainingBalance.subtract(amount);
        if (remainingBalance.signum() == 0) {
            status = Status.REPAID;
        }
        return new LoanRepayment(this, amount);
    }

    public Long getId() { return id; }
    public LoanApplication getLoanApplication() { return loanApplication; }
    public User getUser() { return user; }
    public BigDecimal getPrincipal() { return principal; }
    public BigDecimal getInterestAmount() { return interestAmount; }
    public BigDecimal getTotalRepayable() { return totalRepayable; }
    public BigDecimal getRemainingBalance() { return remainingBalance; }
    public Status getStatus() { return status; }
    public User getApprovedBy() { return approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }

    public String getApprovedAtDisplay() {
        return approvedAt != null ? approvedAt.format(DISPLAY_FORMAT) : "";
    }
}
