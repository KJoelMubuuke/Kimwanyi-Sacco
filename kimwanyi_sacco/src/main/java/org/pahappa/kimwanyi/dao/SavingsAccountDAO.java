package org.pahappa.kimwanyi.dao;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.pahappa.kimwanyi.model.SavingsAccount;
import org.pahappa.kimwanyi.util.HibernateUtil;
import java.util.List;
public class SavingsAccountDAO {
    public void save(SavingsAccount account) {
        HibernateUtil.executeInTransaction(session -> session.persist(account));
    }
    public SavingsAccount findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(SavingsAccount.class, id);
        }
    }
    public SavingsAccount findByUserId(Long userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM SavingsAccount s WHERE s.user.id = :userId", SavingsAccount.class)
                    .setParameter("userId", userId)
                    .uniqueResult();
        }
    }
    public List<SavingsAccount> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM SavingsAccount", SavingsAccount.class).list();
        }
    }
    public void update(SavingsAccount account) {
        HibernateUtil.executeInTransaction(session -> session.merge(account));
    }
}