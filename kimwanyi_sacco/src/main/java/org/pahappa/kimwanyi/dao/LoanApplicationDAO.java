package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.pahappa.kimwanyi.model.LoanApplication;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

public class LoanApplicationDAO {

    public void save(LoanApplication application) {
        HibernateUtil.executeInTransaction(session -> session.persist(application));
    }

    public LoanApplication findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(LoanApplication.class, id);
        }
    }

    public List<LoanApplication> findByUserId(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM LoanApplication l WHERE l.user.id = :userId ORDER BY l.appliedAt DESC", LoanApplication.class)
                    .setParameter("userId", userId)
                    .list();
        }
    }

    public List<LoanApplication> findPending() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM LoanApplication l WHERE l.status = 'PENDING' ORDER BY l.appliedAt ASC", LoanApplication.class)
                    .list();
        }
    }

    public boolean hasPendingOrActive(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery("""
                            SELECT COUNT(la)
                            FROM LoanApplication la
                            LEFT JOIN la.loan loan
                            WHERE la.user.id = :userId
                              AND (la.status = 'PENDING' OR loan.status = 'ACTIVE')
                            """, Long.class)
                    .setParameter("userId", userId)
                    .uniqueResult();
            return count > 0;
        }
    }

    public void update(LoanApplication application) {
        HibernateUtil.executeInTransaction(session -> session.merge(application));
    }
}
