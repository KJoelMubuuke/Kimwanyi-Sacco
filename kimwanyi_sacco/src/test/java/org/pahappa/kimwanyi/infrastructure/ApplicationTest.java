package org.pahappa.kimwanyi.infrastructure;

import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.pahappa.kimwanyi.application.AuthResult;
import org.pahappa.kimwanyi.domain.model.DomainException;
import org.pahappa.kimwanyi.domain.model.LoanApplication;
import org.pahappa.kimwanyi.domain.model.PasswordResetCode;
import org.pahappa.kimwanyi.domain.model.User;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the real use cases against an in-memory database. */
class ApplicationTest {

    private static final String PASSWORD = "secret123";

    private final List<String> emails = new ArrayList<>();
    private Application app;
    private Long memberId;
    private Long adminId;

    @BeforeEach
    void startApplication() {
        Configuration configuration = new Configuration().configure("hibernate.cfg.xml")
                .setProperty("hibernate.connection.driver_class", "org.h2.Driver")
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        app = new Application(configuration.buildSessionFactory(),
                (to, subject, html) -> emails.add(to + "|" + subject + "|" + html), Clock.systemDefaultZone());
        memberId = register("CM12345678ABCD", "sarah@example.com").getId();
        adminId = app.accounts().createAdministrator("admin", "a-long-password").getId();
    }

    @AfterEach
    void stopApplication() {
        app.close();
    }

    private User register(String nationalId, String email) {
        return app.accounts().registerMember(nationalId, "Sarah Namuli", "Female", "0700123456", email, PASSWORD);
    }

    private static BigDecimal ugx(String amount) {
        return new BigDecimal(amount);
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, ugx(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    @DisplayName("members and administrators sign in with their own identifiers")
    void signIn() {
        assertEquals(AuthResult.Role.MEMBER, app.accounts().signIn("SARAH@example.com", PASSWORD, null).getRole());
        assertEquals(AuthResult.Role.ADMIN, app.accounts().signIn("admin", "a-long-password", null).getRole());
    }

    @Test
    @DisplayName("a wrong password and an unknown account give the same message, and both are logged")
    void failedSignIn() {
        String wrongPassword = assertThrows(DomainException.class,
                () -> app.accounts().signIn("admin", "wrong", "10.0.0.1")).getMessage();
        String unknown = assertThrows(DomainException.class,
                () -> app.accounts().signIn("nobody", "wrong", "10.0.0.1")).getMessage();

        assertEquals(wrongPassword, unknown);
        assertEquals(2, app.reports().countLogs("FAILED", "ALL", "10.0.0.1"));
    }

    @Test
    @DisplayName("a deactivated member cannot sign in")
    void deactivatedMember() {
        app.accounts().deactivateMember(adminId, memberId);

        assertThrows(DomainException.class, () -> app.accounts().signIn("sarah@example.com", PASSWORD, null));
    }

    @Test
    @DisplayName("national ID and email must be unique")
    void uniqueMembers() {
        assertThrows(DomainException.class, () -> register("CM12345678ABCD", "other@example.com"));
        assertThrows(DomainException.class, () -> register("CF87654321WXYZ", "Sarah@Example.com"));
    }

    @Test
    @DisplayName("a member cannot manage other accounts")
    void memberCannotManageAccounts() {
        assertThrows(DomainException.class, () -> app.accounts().deactivateMember(memberId, memberId));
    }

    @Test
    @DisplayName("weak passwords are refused everywhere")
    void passwordPolicy() {
        assertThrows(DomainException.class,
                () -> app.accounts().changeOwnPassword(memberId, PASSWORD, "onlyletters"));
        assertThrows(DomainException.class, () -> app.accounts().setMemberPassword(adminId, memberId, "short1"));
    }

    @Test
    @DisplayName("statements list the newest entry first, by page and type")
    void statements() {
        app.savings().deposit(memberId, ugx("100000"), "First");
        app.savings().withdraw(memberId, ugx("30000"), "Second");

        assertAmount("70000", app.savings().balanceOf(memberId));
        assertEquals("Second", app.savings().transactions(memberId, "", 0, 1).get(0).getDescription());
        assertEquals(1, app.savings().countTransactions(memberId, "DEPOSIT"));
        assertEquals(2, app.savings().countTransactions(null, ""));
    }

    @Test
    @DisplayName("interest is posted only once a month")
    void interestOnce() {
        app.savings().deposit(memberId, ugx("1200000"), null);
        app.savings().postMonthlyInterest(memberId);

        assertThrows(DomainException.class, () -> app.savings().postMonthlyInterest(memberId));
        assertAmount("1205000", app.savings().balanceOf(memberId));
    }

    @Test
    @DisplayName("simultaneous withdrawals never take the balance below the minimum")
    void concurrentWithdrawals() throws Exception {
        app.savings().deposit(memberId, ugx("50000"), null);
        ExecutorService threads = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            results.add(threads.submit(() -> {
                start.await();
                try {
                    app.savings().withdraw(memberId, ugx("30000"), null);
                    return true;
                } catch (DomainException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Boolean> result : results) {
            succeeded += result.get() ? 1 : 0;
        }
        threads.shutdown();

        assertEquals(1, succeeded);
        assertAmount("20000", app.savings().balanceOf(memberId));
        assertEquals(1, app.savings().countTransactions(memberId, "WITHDRAWAL"));
    }

    @Test
    @DisplayName("a loan goes from application to full repayment")
    void loanLifecycle() {
        app.savings().deposit(memberId, ugx("200000"), null);
        LoanApplication application = app.loans().apply(memberId, ugx("100000"), "Stock");
        assertThrows(DomainException.class, () -> app.loans().apply(memberId, ugx("1000"), "Second"));

        app.loans().approve(application.getId(), adminId);
        assertThrows(DomainException.class, () -> app.loans().approve(application.getId(), adminId));
        assertThrows(DomainException.class, () -> app.loans().apply(memberId, ugx("1000"), "Second"));

        app.loans().repay(memberId, ugx("110000"));
        assertNull(app.loans().activeLoanOf(memberId));
        assertAmount("90000", app.savings().balanceOf(memberId));
        assertTrue(emails.get(0).startsWith("sarah@example.com|Loan Approved"));
    }

    @Test
    @DisplayName("a repayment the savings cannot cover changes neither the loan nor the savings")
    void repaymentIsAllOrNothing() {
        app.savings().deposit(memberId, ugx("50000"), null);
        app.loans().approve(app.loans().apply(memberId, ugx("100000"), null).getId(), adminId);

        assertThrows(DomainException.class, () -> app.loans().repay(memberId, ugx("40000")));

        assertAmount("110000", app.loans().activeLoanOf(memberId).getRemainingBalance());
        assertAmount("50000", app.savings().balanceOf(memberId));
    }

    @Test
    @DisplayName("a member cannot approve a loan")
    void memberCannotApprove() {
        app.savings().deposit(memberId, ugx("50000"), null);
        Long applicationId = app.loans().apply(memberId, ugx("100000"), null).getId();

        assertThrows(DomainException.class, () -> app.loans().approve(applicationId, memberId));
        assertEquals(1, app.loans().pendingApplications().size());
    }

    @Test
    @DisplayName("text typed by users is escaped in emails")
    void emailsAreEscaped() {
        app.savings().deposit(memberId, ugx("50000"), null);
        app.loans().reject(app.loans().apply(memberId, ugx("1000"), null).getId(), adminId, "<b>No</b>");

        assertTrue(emails.get(0).contains("&lt;b&gt;No&lt;/b&gt;"));
    }

    @Test
    @DisplayName("a reset code lets the member choose a new password")
    void passwordReset() {
        PasswordResetCode code = app.passwordResets().request("CM12345678ABCD").orElseThrow();
        assertTrue(emails.get(0).contains(code.value()));

        app.passwordResets().confirm(code, code.value(), "newsecret456");

        assertNotNull(app.accounts().signIn("CM12345678ABCD", "newsecret456", null));
        assertThrows(DomainException.class,
                () -> app.passwordResets().confirm(code, code.value(), "another789"));
    }

    @Test
    @DisplayName("no code is issued for unknown accounts or administrators")
    void passwordResetForOthers() {
        assertTrue(app.passwordResets().request("nobody@example.com").isEmpty());
        assertTrue(app.passwordResets().request("admin").isEmpty());
        assertTrue(emails.isEmpty());
    }

    @Test
    @DisplayName("the dashboard adds up the whole SACCO")
    void dashboard() {
        app.savings().deposit(memberId, ugx("50000"), null);

        var summary = app.reports().dashboard();

        assertEquals(1, summary.getTotalActiveMembers());
        assertAmount("50000", summary.getTotalSavingsHeld());
    }
}
