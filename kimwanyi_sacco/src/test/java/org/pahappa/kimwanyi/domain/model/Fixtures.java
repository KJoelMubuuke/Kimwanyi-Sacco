package org.pahappa.kimwanyi.domain.model;

import java.math.BigDecimal;

final class Fixtures {

    private Fixtures() {
    }

    static User member() {
        return User.member("CM12345678ABCD", "KS-2026-00001", "Sarah Namuli", "Female",
                "+256700123456", "sarah@example.com", "hash");
    }

    static User admin() {
        return User.administrator("admin", "System Administrator", "hash");
    }

    static SavingsAccount savings(String balance) {
        SavingsAccount account = SavingsAccount.openFor(member());
        account.deposit(new BigDecimal(balance), "Opening deposit");
        return account;
    }
}
