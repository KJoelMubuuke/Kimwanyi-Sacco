package org.pahappa.kimwanyi.infrastructure.persistence;

import org.pahappa.kimwanyi.application.DashboardQueries;
import org.pahappa.kimwanyi.application.DashboardSummary;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class HibernateDashboardQueries implements DashboardQueries {

    private static final String MEMBERS = "SELECT count(u) FROM User u WHERE u.role = 'ROLE_MEMBER'";

    private final HibernateUnitOfWork unitOfWork;

    public HibernateDashboardQueries(HibernateUnitOfWork unitOfWork) {
        this.unitOfWork = unitOfWork;
    }

    @Override
    public DashboardSummary summary(LocalDateTime startOfToday) {
        long today = unitOfWork.session()
                .createQuery("SELECT count(t) FROM Transaction t WHERE t.createdAt >= :start", Long.class)
                .setParameter("start", startOfToday)
                .uniqueResult();
        return new DashboardSummary(
                count(MEMBERS + " AND u.status = 'ACTIVE'"),
                sum("SELECT sum(a.balance) FROM SavingsAccount a"),
                count("SELECT count(l) FROM Loan l WHERE l.status = 'ACTIVE'"),
                sum("SELECT sum(l.remainingBalance) FROM Loan l WHERE l.status = 'ACTIVE'"),
                count("SELECT count(a) FROM LoanApplication a WHERE a.status = 'PENDING'"),
                today,
                count(MEMBERS),
                count(MEMBERS + " AND u.gender = 'Male'"),
                count(MEMBERS + " AND u.gender = 'Female'"));
    }

    private long count(String hql) {
        return unitOfWork.session().createQuery(hql, Long.class).uniqueResult();
    }

    private BigDecimal sum(String hql) {
        BigDecimal total = unitOfWork.session().createQuery(hql, BigDecimal.class).uniqueResult();
        return total == null ? BigDecimal.ZERO : total;
    }
}
