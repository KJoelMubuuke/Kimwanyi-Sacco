package org.pahappa.kimwanyi.domain.port;

import org.pahappa.kimwanyi.domain.model.Loan;
import org.pahappa.kimwanyi.domain.model.LoanApplication;
import org.pahappa.kimwanyi.domain.model.LoanRepayment;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {

    void add(LoanApplication application);

    void add(Loan loan);

    void add(LoanRepayment repayment);

    /** Loads an application and locks it until the transaction ends. */
    Optional<LoanApplication> findApplicationForUpdate(Long id);

    Optional<Loan> findActiveLoan(Long userId);

    boolean hasPendingApplication(Long userId);

    List<LoanApplication> findApplicationsOf(Long userId);

    List<LoanApplication> findPendingApplications();

    List<Loan> findAllLoans();
}
