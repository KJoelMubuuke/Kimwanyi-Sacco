package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** A member's request for a loan, reviewed once by an administrator. */
@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    public enum Status { PENDING, APPROVED, REJECTED }

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private LocalDateTime appliedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @ManyToOne
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @OneToOne(mappedBy = "loanApplication", fetch = FetchType.LAZY)
    private Loan loan;

    protected LoanApplication() {
        // required by Hibernate
    }

    /** A member may borrow up to three times their savings. */
    public static LoanApplication submit(SavingsAccount savings, BigDecimal amount, String reason) {
        Money.requirePositive(amount, "Requested amount");
        if (amount.compareTo(savings.maximumLoan()) > 0) {
            throw new DomainException("Requested amount is more than 3 times your savings (maximum UGX "
                    + savings.maximumLoan().toPlainString() + ")");
        }
        LoanApplication application = new LoanApplication();
        application.user = savings.getUser();
        application.requestedAmount = amount;
        application.reason = reason;
        return application;
    }

    public Loan approve(User admin, LocalDateTime now) {
        review(admin, now);
        status = Status.APPROVED;
        return Loan.from(this, admin, now);
    }

    public void reject(User admin, String why, LocalDateTime now) {
        review(admin, now);
        status = Status.REJECTED;
        rejectionReason = why;
    }

    private void review(User admin, LocalDateTime now) {
        if (admin == null || !admin.isAdministrator()) {
            throw new DomainException("Only administrators can review loan applications");
        }
        if (status != Status.PENDING) {
            throw new DomainException("This application has already been reviewed");
        }
        reviewedBy = admin;
        reviewedAt = now;
    }

    @PrePersist
    void onCreate() {
        appliedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public String getReason() { return reason; }
    public Status getStatus() { return status; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public User getReviewedBy() { return reviewedBy; }
    public String getRejectionReason() { return rejectionReason; }

    public String getAppliedAtDisplay() {
        return appliedAt != null ? appliedAt.format(DISPLAY_FORMAT) : "";
    }

    public String getReviewedAtDisplay() {
        return reviewedAt != null ? reviewedAt.format(DISPLAY_FORMAT) : "";
    }
}
