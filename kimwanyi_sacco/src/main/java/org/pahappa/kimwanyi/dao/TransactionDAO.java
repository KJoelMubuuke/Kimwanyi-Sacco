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

    public List<Transaction> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Transaction t ORDER BY t.createdAt DESC", Transaction.class)
                    .list();
        }
    }
}