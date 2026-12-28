package org.pahappa.kimwanyi.infrastructure;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.pahappa.kimwanyi.application.*;
import org.pahappa.kimwanyi.infrastructure.mail.SmtpMailer;
import org.pahappa.kimwanyi.infrastructure.persistence.*;
import org.pahappa.kimwanyi.infrastructure.security.BcryptPasswordHasher;

import java.time.Clock;

/**
 * Composition root: the one place where services are connected to their
 * database, email and password implementations.
 */
public final class Application implements AutoCloseable {

    private static volatile Application instance;

    private final SessionFactory sessionFactory;
    private final Mailer mailer;
    private final AccountService accounts;
    private final SavingsService savings;
    private final LoanService loans;
    private final PasswordResetService passwordResets;
    private final ReportingService reports;

    public Application(SessionFactory sessionFactory, Mailer mailer, Clock clock) {
        this.sessionFactory = sessionFactory;
        this.mailer = mailer;
        var unitOfWork = new HibernateUnitOfWork(sessionFactory);
        var users = new HibernateUserRepository(unitOfWork);
        var accountsRepository = new HibernateSavingsRepository(unitOfWork);
        var audit = new HibernateAuditTrail(unitOfWork);
        var hasher = new BcryptPasswordHasher();

        this.accounts = new AccountService(unitOfWork, users, accountsRepository, audit, hasher);
        this.savings = new SavingsService(unitOfWork, accountsRepository, audit, clock);
        this.loans = new LoanService(unitOfWork, new HibernateLoanRepository(unitOfWork),
                accountsRepository, users, audit, mailer, clock);
        this.passwordResets = new PasswordResetService(unitOfWork, users, audit, hasher, mailer, clock);
        this.reports = new ReportingService(unitOfWork, new HibernateDashboardQueries(unitOfWork), audit, clock);
    }

    /** Created on first use, so the site can start before the database does. */
    public static Application get() {
        if (instance == null) {
            synchronized (Application.class) {
                if (instance == null) {
                    instance = new Application(connect(), new SmtpMailer(), Clock.systemDefaultZone());
                }
            }
        }
        return instance;
    }

    public static synchronized void shutdown() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    private static SessionFactory connect() {
        Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
        override(configuration, "hibernate.connection.url", "DB_URL");
        override(configuration, "hibernate.connection.username", "DB_USER");
        override(configuration, "hibernate.connection.password", "DB_PASSWORD");
        return configuration.buildSessionFactory();
    }

    private static void override(Configuration configuration, String property, String variable) {
        String value = Environment.get(variable, null);
        if (value != null) {
            configuration.setProperty(property, value);
        }
    }

    public AccountService accounts() { return accounts; }
    public SavingsService savings() { return savings; }
    public LoanService loans() { return loans; }
    public PasswordResetService passwordResets() { return passwordResets; }
    public ReportingService reports() { return reports; }

    @Override
    public void close() {
        if (mailer instanceof SmtpMailer) {
            ((SmtpMailer) mailer).close();
        }
        sessionFactory.close();
    }
}
