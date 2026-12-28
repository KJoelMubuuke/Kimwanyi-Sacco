package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.DomainException;
import org.pahappa.kimwanyi.domain.model.SavingsAccount;
import org.pahappa.kimwanyi.domain.model.SystemLog;
import org.pahappa.kimwanyi.domain.model.Transaction;
import org.pahappa.kimwanyi.domain.port.AuditTrail;
import org.pahappa.kimwanyi.domain.port.SavingsRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

/** Deposits, withdrawals, interest and statements. */
public class SavingsService {

    private final UnitOfWork unitOfWork;
    private final SavingsRepository savings;
    private final AuditTrail audit;
    private final Clock clock;

    public SavingsService(UnitOfWork unitOfWork, SavingsRepository savings, AuditTrail audit, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.savings = savings;
        this.audit = audit;
        this.clock = clock;
    }

    public Transaction deposit(Long memberId, BigDecimal amount, String description) {
        return change(memberId, "Deposit", account -> account.deposit(amount, description));
    }

    public Transaction withdraw(Long memberId, BigDecimal amount, String description) {
        return change(memberId, "Withdrawal", account -> account.withdraw(amount, description));
    }

    /** Posts interest once per calendar month. */
    public Transaction postMonthlyInterest(Long memberId) {
        return change(memberId, "Interest", account -> {
            YearMonth month = YearMonth.now(clock);
            LocalDateTime from = month.atDay(1).atStartOfDay();
            if (savings.hasEntry(account.getId(), SavingsAccount.INTEREST_DESCRIPTION, from, from.plusMonths(1))) {
                throw new DomainException("Interest already posted for " + month);
            }
            return account.postMonthlyInterest();
        });
    }

    public BigDecimal balanceOf(Long memberId) {
        return unitOfWork.run(() -> load(memberId).getBalance());
    }

    /** Pass a null member for every member, and a blank type for every type. */
    public List<Transaction> transactions(Long memberId, String type, int first, int limit) {
        return unitOfWork.run(() -> savings.findTransactions(memberId, type, first, limit));
    }

    public long countTransactions(Long memberId, String type) {
        return unitOfWork.run(() -> savings.countTransactions(memberId, type));
    }

    private Transaction change(Long memberId, String name, Function<SavingsAccount, Transaction> operation) {
        return unitOfWork.run(() -> {
            SavingsAccount account = load(memberId);
            Transaction entry = operation.apply(account);
            savings.add(entry);
            audit.record(SystemLog.by(account.getUser(), name + ": UGX " + entry.getAmount().toPlainString(),
                    SystemLog.SUCCESSFUL));
            return entry;
        });
    }

    private SavingsAccount load(Long memberId) {
        return savings.findByMember(memberId).orElseThrow(() -> new DomainException("No savings account found"));
    }
}
