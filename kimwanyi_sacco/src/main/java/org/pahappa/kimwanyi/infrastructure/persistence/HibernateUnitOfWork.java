package org.pahappa.kimwanyi.infrastructure.persistence;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.pahappa.kimwanyi.application.UnitOfWork;
import org.pahappa.kimwanyi.domain.model.DomainException;

import javax.persistence.OptimisticLockException;
import java.util.function.Supplier;

/** Opens one session per use case and shares it with the repositories. */
public class HibernateUnitOfWork implements UnitOfWork {

    private final SessionFactory sessionFactory;
    private final ThreadLocal<Session> current = new ThreadLocal<>();

    public HibernateUnitOfWork(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public <T> T run(Supplier<T> work) {
        if (current.get() != null) {
            return work.get(); // already inside a unit of work: join it
        }
        try (Session session = sessionFactory.openSession()) {
            current.set(session);
            Transaction transaction = session.beginTransaction();
            try {
                T result = work.get();
                transaction.commit();
                return result;
            } catch (RuntimeException e) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                if (e instanceof OptimisticLockException) {
                    throw new DomainException("Someone else changed this record at the same time. Please try again.");
                }
                throw e;
            }
        } finally {
            current.remove();
        }
    }

    Session session() {
        Session session = current.get();
        if (session == null) {
            throw new IllegalStateException("Repositories must be used inside a unit of work");
        }
        return session;
    }
}
