package org.pahappa.kimwanyi.infrastructure.persistence;

import org.hibernate.query.Query;
import org.pahappa.kimwanyi.domain.model.SavingsAccount;
import org.pahappa.kimwanyi.domain.model.Transaction;
import org.pahappa.kimwanyi.domain.port.SavingsRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class HibernateSavingsRepository implements SavingsRepository {

    private final HibernateUnitOfWork unitOfWork;

    public HibernateSavingsRepository(HibernateUnitOfWork unitOfWork) {
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void add(SavingsAccount account) {
        unitOfWork.session().persist(account);
    }

    @Override
    public void add(Transaction transaction) {
        unitOfWork.session().persist(transaction);
    }

    @Override
    public Optional<SavingsAccount> findByMember(Long userId) {
        return unitOfWork.session()
                .createQuery("FROM SavingsAccount s WHERE s.user.id = :userId", SavingsAccount.class)
                .setParameter("userId", userId)
                .uniqueResultOptional();
    }

    @Override
    public boolean hasEntry(Long accountId, String description, LocalDateTime from, LocalDateTime until) {
        return unitOfWork.session()
                .createQuery("SELECT count(t) FROM Transaction t WHERE t.savingsAccount.id = :accountId "
                        + "AND t.description = :description AND t.createdAt >= :start AND t.createdAt < :end", Long.class)
                .setParameter("accountId", accountId)
                .setParameter("description", description)
                .setParameter("start", from)
                .setParameter("end", until)
                .uniqueResult() > 0;
    }

    @Override
    public List<Transaction> findTransactions(Long userId, String type, int first, int limit) {
        String hql = "FROM Transaction t" + where(userId, type) + " ORDER BY t.createdAt DESC, t.id DESC";
        return bind(unitOfWork.session().createQuery(hql, Transaction.class), userId, type)
                .setFirstResult(first)
                .setMaxResults(limit)
                .list();
    }

    @Override
    public long countTransactions(Long userId, String type) {
        String hql = "SELECT count(t) FROM Transaction t" + where(userId, type);
        return bind(unitOfWork.session().createQuery(hql, Long.class), userId, type).uniqueResult();
    }

    private static String where(Long userId, String type) {
        return " WHERE 1 = 1"
                + (userId == null ? "" : " AND t.savingsAccount.user.id = :userId")
                + (isBlank(type) ? "" : " AND t.type = :type");
    }

    private static <T> Query<T> bind(Query<T> query, Long userId, String type) {
        if (userId != null) {
            query.setParameter("userId", userId);
        }
        if (!isBlank(type)) {
            query.setParameter("type", type);
        }
        return query;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
