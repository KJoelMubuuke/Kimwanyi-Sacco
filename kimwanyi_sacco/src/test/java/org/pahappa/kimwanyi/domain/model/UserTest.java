package org.pahappa.kimwanyi.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    @DisplayName("a new member is active and is not an administrator")
    void newMember() {
        User member = Fixtures.member();

        assertTrue(member.isActive());
        assertTrue(member.isMember());
        assertFalse(member.isAdministrator());
    }

    @Test
    @DisplayName("a national ID has exactly 14 letters and digits")
    void nationalId() {
        assertThrows(DomainException.class, () -> User.member("CM123", "KS-1", "Sarah Namuli",
                "Female", null, "sarah@example.com", "hash"));
    }

    @Test
    @DisplayName("names may contain accents, hyphens and apostrophes")
    void names() {
        User member = Fixtures.member();

        member.updateDetails("Aisha N'Diaye-Émilie", "Female", null, "aisha@example.com");

        assertEquals("Aisha N'Diaye-Émilie", member.getFullName());
    }

    @Test
    @DisplayName("invalid contact details are refused")
    void contactDetails() {
        User member = Fixtures.member();

        assertThrows(DomainException.class,
                () -> member.updateDetails("Sarah Namuli", "Female", "12345", "sarah@example.com"));
        assertThrows(DomainException.class,
                () -> member.updateDetails("Sarah Namuli", "Female", null, "not-an-email"));
    }
}
