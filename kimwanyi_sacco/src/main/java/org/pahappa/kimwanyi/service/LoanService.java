package org.pahappa.kimwanyi.service;

import org.hibernate.Session;
import org.pahappa.kimwanyi.dao.UserDAO;
import org.pahappa.kimwanyi.dao.LoanApplicationDAO;
import org.pahappa.kimwanyi.dao.LoanRepaymentDAO;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.model.Loan;
import org.pahappa.kimwanyi.model.LoanApplication;
import org.pahappa.kimwanyi.model.LoanRepayment;
import org.pahappa.kimwanyi.service.AuditLogService;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LoanService {

    private static final BigDecimal INTEREST_RATE = new BigDecimal("0.10"); // flat 10%
    private static final BigDecimal MAX_LOAN_MULTIPLIER = new BigDecimal("3");

    private final LoanApplicationDAO loanApplicationDAO = new LoanApplicationDAO();
    private final LoanRepaymentDAO loanRepaymentDAO = new LoanRepaymentDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AccountService accountService = new AccountService();

    public LoanApplication applyForLoan(Long userId, BigDecimal requestedAmount, String reason) {
        if (requestedAmount == null || requestedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Requested amount must be greater than zero");
        }

        if (loanApplicationDAO.hasPendingOrActive(userId)) {
            throw new IllegalStateException(
                    "Member already has a pending application or an active loan - must be resolved first");
        }

        BigDecimal savingsBalance = accountService.getBalance(userId);
        BigDecimal maxAllowed = savingsBalance.multiply(MAX_LOAN_MULTIPLIER);
        if (requestedAmount.compareTo(maxAllowed) > 0) {
            throw new IllegalArgumentException(
                    "Requested amount exceeds the maximum allowed (3x savings balance = " + maxAllowed + ")");
        }

        LoanApplication application = new LoanApplication();
        User userRef = new User();
        userRef.setId(userId);
        application.setUser(userRef);
        application.setRequestedAmount(requestedAmount);
        application.setReason(reason);
        application.setStatus("PENDING");

        loanApplicationDAO.save(application);
        return application;
    }

    public Loan approveLoan(Long applicationId, Long adminUserId) {
        org.hibernate.Transaction tx = null;
        User admin = null;
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            tx = session.beginTransaction();

            LoanApplication application = session.get(LoanApplication.class, applicationId);
            if (application == null) {
                throw new IllegalStateException("Loan application not found: " + applicationId);
            }
            if (!"PENDING".equals(application.getStatus())) {
                throw new IllegalStateException("Only PENDING applications can be approved");
            }

            admin = session.get(User.class, adminUserId);
            if (admin == null || !"ROLE_ADMIN".equals(admin.getRole())) {
                throw new IllegalStateException("Admin not found: " + adminUserId);
            }

            LocalDateTime now = LocalDateTime.now();
            application.setStatus("APPROVED");
            application.setReviewedAt(now);
            application.setReviewedBy(admin);
            session.merge(application);

            BigDecimal principal = application.getRequestedAmount();
            BigDecimal interestAmount = principal.multiply(INTEREST_RATE);
            BigDecimal totalRepayable = principal.add(interestAmount);

            Loan loan = new Loan();
            loan.setLoanApplication(application);
            loan.setUser(application.getUser());
            loan.setPrincipal(principal);
            loan.setInterestAmount(interestAmount);
            loan.setTotalRepayable(totalRepayable);
            loan.setRemainingBalance(totalRepayable);
            loan.setStatus("ACTIVE");
            loan.setApprovedBy(admin);
            loan.setApprovedAt(now);
            session.persist(loan);

            tx.commit();
            AuditLogService.log("Loan Approved",
                    "Application #" + applicationId + " | Amount: UGX " + principal,
                    admin.getFullName(), "A", "SUCCESSFUL");
            
            // Send email notification to user
            if (application.getUser() != null && application.getUser().getEmail() != null) {
                 EmailService.sendEmail(application.getUser().getEmail(), "Loan Approved", "Your loan of UGX " + principal + " has been approved.");
            }
                    
            return loan;

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            AuditLogService.log("Loan Approval FAILED", "Application #" + applicationId,
                    admin != null ? admin.getFullName() : "Admin", "A", "FAILED");
            throw e;
        } finally {
            session.close();
        }
    }

    public LoanApplication rejectLoan(Long applicationId, Long adminUserId, String rejectionReason) {
        LoanApplication application = loanApplicationDAO.findById(applicationId);
        if (application == null) {
            throw new IllegalStateException("Loan application not found: " + applicationId);
        }
        if (!"PENDING".equals(application.getStatus())) {
            throw new IllegalStateException("Only PENDING applications can be rejected");
        }

        User admin = userDAO.findById(adminUserId);
        if (admin == null || !"ROLE_ADMIN".equals(admin.getRole())) {
            throw new IllegalStateException("Admin not found: " + adminUserId);
        }

        application.setStatus("REJECTED");
        application.setReviewedAt(LocalDateTime.now());
        application.setReviewedBy(admin);
        application.setRejectionReason(rejectionReason);

        loanApplicationDAO.update(application);
        AuditLogService.log("Loan Rejected",
                "Application #" + applicationId + " | Reason: " + rejectionReason,
                admin.getFullName(), "A", "INFO");
                
        // Send email notification to user
        if (application.getUser() != null && application.getUser().getEmail() != null) {
             EmailService.sendEmail(application.getUser().getEmail(), "Loan Rejected", "Your loan application was rejected. Reason: " + rejectionReason);
        }
                
        return application;
    }

    public LoanRepayment repay(Long loanId, BigDecimal amount) {
        if (loanId == null) {
            throw new IllegalArgumentException("loanId is required");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Repayment amount must be greater than zero");
        }

        org.hibernate.Transaction tx = null;
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            tx = session.beginTransaction();

            // 1. Get Loan
            Loan loan = session.get(Loan.class, loanId);
            if (loan == null) {
                throw new IllegalArgumentException("Loan not found for id " + loanId);
            }
            if (!"ACTIVE".equals(loan.getStatus())) {
                throw new IllegalStateException("Only active loans can receive repayments");
            }
            if (amount.compareTo(loan.getRemainingBalance()) > 0) {
                throw new IllegalArgumentException("Repayment amount cannot exceed the remaining loan balance");
            }

            // 2. Withdraw from Savings Account directly (atomic)
            org.pahappa.kimwanyi.model.SavingsAccount account = session.createQuery(
                            "FROM SavingsAccount s WHERE s.user.id = :userId", org.pahappa.kimwanyi.model.SavingsAccount.class)
                    .setParameter("userId", loan.getUser().getId())
                    .uniqueResult();
            if (account == null) {
                throw new IllegalStateException("No savings account found for member " + loan.getUser().getId());
            }
            BigDecimal newBalance = account.getBalance().subtract(amount);
            if (newBalance.compareTo(new BigDecimal("20000.00")) < 0) {
                throw new IllegalArgumentException(
                        "Loan repayment would take savings balance below the required minimum of 20000.00");
            }
            account.setBalance(newBalance);
            session.merge(account);

            // 3. Record Transaction
            org.pahappa.kimwanyi.model.Transaction transaction = new org.pahappa.kimwanyi.model.Transaction();
            transaction.setSavingsAccount(account);
            transaction.setType("WITHDRAWAL");
            transaction.setAmount(amount);
            transaction.setBalanceAfter(newBalance);
            transaction.setDescription("Loan Repayment for Loan #" + loanId);
            session.persist(transaction);

            // 4. Update Loan Balance
            BigDecimal remainingBalance = loan.getRemainingBalance().subtract(amount);
            loan.setRemainingBalance(remainingBalance);
            if (remainingBalance.compareTo(BigDecimal.ZERO) == 0) {
                loan.setStatus("REPAID");
            }
            session.merge(loan);

            // 5. Record Repayment
            LoanRepayment repayment = new LoanRepayment();
            repayment.setLoan(loan);
            repayment.setAmount(amount);
            session.persist(repayment);

            tx.commit();
            return repayment;
        } catch (javax.persistence.OptimisticLockException e) {
            if (tx != null) tx.rollback();
            throw new IllegalStateException("Another transaction updated this account or loan at the exact same time. Please refresh and try again.");
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }
}