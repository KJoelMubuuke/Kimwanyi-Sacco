package org.pahappa.kimwanyi.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

    private static volatile SessionFactory sessionFactory;
    private static volatile Throwable initializationError;

    private HibernateUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            synchronized (HibernateUtil.class) {
                if (sessionFactory == null) {
                    sessionFactory = buildSessionFactory();
                }
            }
        }
        return sessionFactory;
    }

    public static Throwable getInitializationError() {
        return initializationError;
    }

    private static SessionFactory buildSessionFactory() {
        try {
            initializationError = null;
            Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
            
            // Override password from Environment Variable
            String dbPassword = System.getenv("DB_PASSWORD");
            if (dbPassword != null && !dbPassword.isBlank()) {
                configuration.setProperty("hibernate.connection.password", dbPassword);
            } else {
                // Fallback for development only
                configuration.setProperty("hibernate.connection.password", "light");
            }

            return configuration.buildSessionFactory();
        } catch (Throwable ex) {
            initializationError = ex;
            throw new IllegalStateException("SessionFactory creation failed", ex);
        }
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }

    /**
     * Executes a callback within a Hibernate transaction, handling commit and rollback automatically.
     */
    public static void executeInTransaction(java.util.function.Consumer<org.hibernate.Session> action) {
        org.hibernate.Transaction tx = null;
        try (org.hibernate.Session session = getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            action.accept(session);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }
}
