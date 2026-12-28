package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One repayment. Created only by {@link Loan#repay}. */
@Entity
@Table(name = "loan_repayments")
public class LoanRepayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_at", nullable = false, updatable = false)
    private LocalDateTime paidAt;

    protected LoanRepayment() {
        // required by Hibernate
    }

    LoanRepayment(Loan loan, BigDecimal amount) {
        this.loan = loan;
        this.amount = amount;
    }

    @PrePersist
    void onCreate() {
        paidAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Loan getLoan() { return loan; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getPaidAt() { return paidAt; }
}
