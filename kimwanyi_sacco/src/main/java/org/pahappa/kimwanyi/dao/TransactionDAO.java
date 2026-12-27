package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.pahappa.kimwanyi.model.Transaction;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

public class TransactionDAO {

    public void save(Transaction transaction) {
        HibernateUtil.executeInTransaction(session -> session.persist(transaction));
    }

    public List<Transaction> findByAccountId(Long accountId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Transaction t WHERE t.savingsAccount.id = :accountId ORDER BY t.createdAt DESC", Transaction.class)
                    .setParameter("accountId", accountId)
                    .list();
        }
    }

    public List<Transaction> findByUserId(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Transaction t WHERE t.savingsAccount.user.id = :userId ORDER BY t.createdAt DESC", Transaction.class)
                    .setParameter("userId", userId)
                    .list();
        }
    }

    public List<Transaction> findAllPaginated(int first, int pageSize) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Transaction t ORDER BY t.createdAt DESC", Transaction.class)
                    .setFirstResult(first)
                    .setMaxResults(pageSize)
                    .list();
        }
    }

    public long countAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("SELECT count(t) FROM Transaction t", Long.class)
                    .uniqueResult();
        }
    }

    /**
     * Returns a page of transactions filtered by type (e.g. "DEPOSIT", "WITHDRAWAL").
     * Pass null or empty string for typeFilter to return all types.
     */
    public List<Transaction> findFiltered(String typeFilter, int first, int pageSize) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            boolean filtered = typeFilter != null && !typeFilter.isBlank();
            String hql = filtered
                    ? "FROM Transaction t WHERE t.type = :type ORDER BY t.createdAt DESC"
                    : "FROM Transaction t ORDER BY t.createdAt DESC";
            var q = session.createQuery(hql, Transaction.class);
            if (filtered) q.setParameter("type", typeFilter);
            return q.setFirstResult(first).setMaxResults(pageSize).list();
        }
    }

    /** Count matching the optional type filter — admin (all members). */
    public long countFiltered(String typeFilter) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            boolean filtered = typeFilter != null && !typeFilter.isBlank();
            String hql = filtered
                    ? "SELECT count(t) FROM Transaction t WHERE t.type = :type"
                    : "SELECT count(t) FROM Transaction t";
            var q = session.createQuery(hql, Long.class);
            if (filtered) q.setParameter("type", typeFilter);
            return q.uniqueResult();
        }
    }

    /**
     * Member-scoped: page of transactions for a single user, filtered by type.
     * Pass null/blank typeFilter to return all types.
     */
    public List<Transaction> findFiltered(String typeFilter, int first, int pageSize, Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            boolean filtered = typeFilter != null && !typeFilter.isBlank();
            String hql = "FROM Transaction t WHERE t.savingsAccount.user.id = :uid"
                    + (filtered ? " AND t.type = :type" : "")
                    + " ORDER BY t.createdAt DESC";
            var q = session.createQuery(hql, Transaction.class)
                    .setParameter("uid", userId);
            if (filtered) q.setParameter("type", typeFilter);
            return q.setFirstResult(first).setMaxResults(pageSize).list();
        }
    }

    /** Member-scoped count matching optional type filter. */
    public long countFiltered(String typeFilter, Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            boolean filtered = typeFilter != null && !typeFilter.isBlank();
            String hql = "SELECT count(t) FROM Transaction t WHERE t.savingsAccount.user.id = :uid"
                    + (filtered ? " AND t.type = :type" : "");
            var q = session.createQuery(hql, Long.class)
                    .setParameter("uid", userId);
            if (filtered) q.setParameter("type", typeFilter);
            return q.uniqueResult();
        }
    }
}