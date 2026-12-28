package org.pahappa.kimwanyi.domain.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** One line in the savings ledger. Written once and never changed. */
@Entity
@Table(name = "transactions")
public class Transaction {

    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAWAL = "WITHDRAWAL";

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "savings_account_id", nullable = false)
    private SavingsAccount savingsAccount;

    @Column(name = "type", nullable = false, length = 20)
    private String type;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "description")
    private String description;

    @Column(name = "charge", nullable = false, precision = 19, scale = 2)
    private BigDecimal charge = BigDecimal.ZERO;

    @Column(name = "receipt_no", length = 50)
    private String receiptNo;

    @Column(name = "manager", length = 120)
    private String manager;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Transaction() {
        // required by Hibernate
    }

    private Transaction(SavingsAccount account, String type, BigDecimal amount, String description) {
        this.savingsAccount = account;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = account.getBalance();
        this.description = description;
    }

    static Transaction deposit(SavingsAccount account, BigDecimal amount, String description) {
        return new Transaction(account, DEPOSIT, amount, description);
    }

    static Transaction withdrawal(SavingsAccount account, BigDecimal amount, String description) {
        return new Transaction(account, WITHDRAWAL, amount, description);
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public SavingsAccount getSavingsAccount() { return savingsAccount; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public BigDecimal getCharge() { return charge; }
    public String getReceiptNo() { return receiptNo; }
    public String getManager() { return manager; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public String getCreatedAtDisplay() {
        return createdAt != null ? createdAt.format(DISPLAY_FORMAT) : "";
    }
}
