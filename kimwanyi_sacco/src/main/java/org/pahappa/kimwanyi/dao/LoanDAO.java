package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.pahappa.kimwanyi.model.Loan;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

public class LoanDAO {

    public void save(Loan loan) {
        HibernateUtil.executeInTransaction(session -> session.persist(loan));
    }

    public Loan findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Loan.class, id);
        }
    }

    public Loan findActiveLoanByUserId(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Loan l WHERE l.user.id = :userId AND l.status = 'ACTIVE'", Loan.class)
                    .setParameter("userId", userId)
                    .uniqueResult();
        }
    }

    public List<Loan> findByUserId(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Loan l WHERE l.user.id = :userId ORDER BY l.approvedAt DESC", Loan.class)
                    .setParameter("userId", userId)
                    .list();
        }
    }

    public List<Loan> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Loan", Loan.class).list();
        }
    }

    public void update(Loan loan) {
        HibernateUtil.executeInTransaction(session -> session.merge(loan));
    }
}
