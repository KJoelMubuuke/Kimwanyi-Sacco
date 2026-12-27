package org.pahappa.kimwanyi.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.pahappa.kimwanyi.model.SavingsAccount;
import org.pahappa.kimwanyi.model.User;
import org.pahappa.kimwanyi.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class AccountServiceTest {

    private AccountService accountService;
    private Session session;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        accountService = new AccountService();
        session = mock(Session.class);
        transaction = mock(Transaction.class);
    }

    @Test
    void withdraw_ThrowsException_IfAmountIsZeroOrNegative() {
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(1L, BigDecimal.ZERO, "desc"));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(1L, new BigDecimal("-10"), "desc"));
    }

    @Test
    void withdraw_ThrowsException_IfBalanceFallsBelowMinimum() {
        try (MockedStatic<HibernateUtil> mockedHibernate = mockStatic(HibernateUtil.class)) {
            org.hibernate.SessionFactory sessionFactory = mock(org.hibernate.SessionFactory.class);
            mockedHibernate.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);

            SavingsAccount account = new SavingsAccount();
            account.setBalance(new BigDecimal("30000.00")); // Minimum is 20000

            Query query = mock(Query.class);
            when(session.createQuery(anyString(), eq(SavingsAccount.class))).thenReturn(query);
            when(query.setParameter(anyString(), any())).thenReturn(query);
            when(query.uniqueResult()).thenReturn(account);

            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> accountService.withdraw(1L, new BigDecimal("15000.00"), "desc"));
            
            assertTrue(exception.getMessage().contains("below the required minimum"));
            verify(transaction).rollback();
        }
    }

    @Test
    void withdraw_Success_WhenBalanceIsSufficient() {
        try (MockedStatic<HibernateUtil> mockedHibernate = mockStatic(HibernateUtil.class)) {
            org.hibernate.SessionFactory sessionFactory = mock(org.hibernate.SessionFactory.class);
            mockedHibernate.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(transaction);
            
            try (MockedStatic<AuditLogService> mockedAudit = mockStatic(AuditLogService.class)) {

                SavingsAccount account = new SavingsAccount();
                account.setBalance(new BigDecimal("50000.00"));
                User user = new User();
                user.setFullName("Test User");
                account.setUser(user);

                Query query = mock(Query.class);
                when(session.createQuery(anyString(), eq(SavingsAccount.class))).thenReturn(query);
                when(query.setParameter(anyString(), any())).thenReturn(query);
                when(query.uniqueResult()).thenReturn(account);

                org.pahappa.kimwanyi.model.Transaction tx = accountService.withdraw(1L, new BigDecimal("20000.00"), "desc");

                assertEquals(new BigDecimal("30000.00"), account.getBalance());
                assertNotNull(tx);
                assertEquals(new BigDecimal("20000.00"), tx.getAmount());
                assertEquals("WITHDRAWAL", tx.getType());
                verify(session).merge(account);
                verify(session).persist(any(org.pahappa.kimwanyi.model.Transaction.class));
                verify(transaction).commit();
            }
        }
    }
}
