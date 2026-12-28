package org.pahappa.kimwanyi.infrastructure.persistence;

import org.hibernate.LockMode;
import org.pahappa.kimwanyi.domain.model.Loan;
import org.pahappa.kimwanyi.domain.model.LoanApplication;
import org.pahappa.kimwanyi.domain.model.LoanRepayment;
import org.pahappa.kimwanyi.domain.port.LoanRepository;

import java.util.List;
import java.util.Optional;

public class HibernateLoanRepository implements LoanRepository {

    private final HibernateUnitOfWork unitOfWork;

    public HibernateLoanRepository(HibernateUnitOfWork unitOfWork) {
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void add(LoanApplication application) {
        unitOfWork.session().persist(application);
    }

    @Override
    public void add(Loan loan) {
        unitOfWork.session().persist(loan);
    }

    @Override
    public void add(LoanRepayment repayment) {
        unitOfWork.session().persist(repayment);
    }

    @Override
    public Optional<LoanApplication> findApplicationForUpdate(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(
                unitOfWork.session().get(LoanApplication.class, id, LockMode.PESSIMISTIC_WRITE));
    }

    @Override
    public Optional<Loan> findActiveLoan(Long userId) {
        return unitOfWork.session()
                .createQuery("FROM Loan l WHERE l.user.id = :userId AND l.status = :status", Loan.class)
                .setParameter("userId", userId)
                .setParameter("status", Loan.Status.ACTIVE)
                .uniqueResultOptional();
    }

    @Override
    public boolean hasPendingApplication(Long userId) {
        return unitOfWork.session()
                .createQuery("SELECT count(a) FROM LoanApplication a WHERE a.user.id = :userId "
                        + "AND a.status = :status", Long.class)
                .setParameter("userId", userId)
                .setParameter("status", LoanApplication.Status.PENDING)
                .uniqueResult() > 0;
    }

    @Override
    public List<LoanApplication> findApplicationsOf(Long userId) {
        return unitOfWork.session()
                .createQuery("FROM LoanApplication a WHERE a.user.id = :userId ORDER BY a.appliedAt DESC",
                        LoanApplication.class)
                .setParameter("userId", userId)
                .list();
    }

    @Override
    public List<LoanApplication> findPendingApplications() {
        return unitOfWork.session()
                .createQuery("FROM LoanApplication a WHERE a.status = :status ORDER BY a.appliedAt ASC",
                        LoanApplication.class)
                .setParameter("status", LoanApplication.Status.PENDING)
                .list();
    }

    @Override
    public List<Loan> findAllLoans() {
        return unitOfWork.session().createQuery("FROM Loan l ORDER BY l.approvedAt DESC", Loan.class).list();
    }
}
