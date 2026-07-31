package org.pahappa.kimwanyi.dao;

import org.hibernate.Session;
import org.pahappa.kimwanyi.model.TransactionType;
import org.pahappa.kimwanyi.util.HibernateUtil;

import java.util.List;

public class TransactionTypeDAO {
    public void save(TransactionType transactionType) {
        HibernateUtil.executeInTransaction(session -> session.save(transactionType));
    }

    public List<TransactionType> findAll() {
        Session session = HibernateUtil.getSessionFactory().openSession();
        try {
            return session.createQuery("FROM TransactionType", TransactionType.class).list();
        } finally {
            session.close();
        }
    }

    public void delete(Long id) {
        HibernateUtil.executeInTransaction(session -> {
            TransactionType type = session.get(TransactionType.class, id);
            if (type != null) {
                session.delete(type);
            }
        });
    }
}
