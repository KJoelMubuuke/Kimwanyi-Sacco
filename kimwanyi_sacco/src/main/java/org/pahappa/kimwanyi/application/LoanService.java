package org.pahappa.kimwanyi.application;

import org.pahappa.kimwanyi.domain.model.*;
import org.pahappa.kimwanyi.domain.port.AuditTrail;
import org.pahappa.kimwanyi.domain.port.LoanRepository;
import org.pahappa.kimwanyi.domain.port.SavingsRepository;
import org.pahappa.kimwanyi.domain.port.UserRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Applying for, reviewing and repaying loans. */
public class LoanService {

    private final UnitOfWork unitOfWork;
    private final LoanRepository loans;
    private final SavingsRepository savings;
    private final UserRepository users;
    private final AuditTrail audit;
    private final Mailer mailer;
    private final Clock clock;

    public LoanService(UnitOfWork unitOfWork, LoanRepository loans, SavingsRepository savings,
                       UserRepository users, AuditTrail audit, Mailer mailer, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.loans = loans;
        this.savings = savings;
        this.users = users;
        this.audit = audit;
        this.mailer = mailer;
        this.clock = clock;
    }

    public LoanApplication apply(Long memberId, BigDecimal amount, String reason) {
        return unitOfWork.run(() -> {
            if (loans.hasPendingApplication(memberId) || loans.findActiveLoan(memberId).isPresent()) {
                throw new DomainException("You already have a pending application or an active loan");
            }
            LoanApplication application = LoanApplication.submit(savingsOf(memberId), amount, reason);
            loans.add(application);
            audit.record(SystemLog.by(application.getUser(),
                    "Loan Application: UGX " + amount.toPlainString(), SystemLog.SUCCESSFUL));
            return application;
        });
    }

    public Loan approve(Long applicationId, Long adminId) {
        Loan loan = unitOfWork.run(() -> {
            User admin = load(adminId);
            Loan approved = application(applicationId).approve(admin, LocalDateTime.now(clock));
            loans.add(approved);
            audit.record(SystemLog.by(admin, "Loan Approved: Application #" + applicationId
                    + " | UGX " + approved.getPrincipal().toPlainString(), SystemLog.SUCCESSFUL));
            return approved;
        });
        notifyMember(loan.getUser(), "Loan Approved",
                "Your loan of UGX " + loan.getPrincipal().toPlainString() + " has been approved.");
        return loan;
    }

    public LoanApplication reject(Long applicationId, Long adminId, String reason) {
        LoanApplication rejected = unitOfWork.run(() -> {
            User admin = load(adminId);
            LoanApplication application = application(applicationId);
            application.reject(admin, reason, LocalDateTime.now(clock));
            audit.record(SystemLog.by(admin, "Loan Rejected: Application #" + applicationId, SystemLog.INFO));
            return application;
        });
        notifyMember(rejected.getUser(), "Loan Rejected",
                "Your loan application was rejected. Reason: " + Html.escape(reason));
        return rejected;
    }

    /** Pays from the member's savings. Savings, ledger and loan change together or not at all. */
    public LoanRepayment repay(Long memberId, BigDecimal amount) {
        return unitOfWork.run(() -> {
            Loan loan = loans.findActiveLoan(memberId)
                    .orElseThrow(() -> new DomainException("You have no active loan to repay"));
            LoanRepayment repayment = loan.repay(amount);
            savings.add(savingsOf(memberId).withdraw(amount, "Loan Repayment for Loan #" + loan.getId()));
            loans.add(repayment);
            audit.record(SystemLog.by(loan.getUser(), "Loan Repayment: UGX " + amount.toPlainString()
                    + " for Loan #" + loan.getId(), SystemLog.SUCCESSFUL));
            return repayment;
        });
    }

    public Loan activeLoanOf(Long memberId) {
        return unitOfWork.run(() -> loans.findActiveLoan(memberId).orElse(null));
    }

    public List<LoanApplication> applicationsOf(Long memberId) {
        return unitOfWork.run(() -> loans.findApplicationsOf(memberId));
    }

    public List<LoanApplication> pendingApplications() {
        return unitOfWork.run(loans::findPendingApplications);
    }

    public List<Loan> allLoans() {
        return unitOfWork.run(loans::findAllLoans);
    }

    private void notifyMember(User member, String subject, String message) {
        if (member.getEmail() != null && !member.getEmail().isBlank()) {
            mailer.send(member.getEmail(), subject, message);
        }
    }

    private LoanApplication application(Long id) {
        return loans.findApplicationForUpdate(id)
                .orElseThrow(() -> new DomainException("Loan application not found"));
    }

    private SavingsAccount savingsOf(Long memberId) {
        return savings.findByMember(memberId).orElseThrow(() -> new DomainException("No savings account found"));
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> new DomainException("Account not found"));
    }
}
