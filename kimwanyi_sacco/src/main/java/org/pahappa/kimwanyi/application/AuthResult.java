package org.pahappa.kimwanyi.application;

import java.io.Serializable;

/** Who is signed in. Kept in the web session instead of the full user record. */
public class AuthResult implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Role { MEMBER, ADMIN }

    private final Role role;
    private final Long userId;
    private final String displayName;

    public AuthResult(Role role, Long userId, String displayName) {
        this.role = role;
        this.userId = userId;
        this.displayName = displayName;
    }

    public Role getRole() { return role; }
    public Long getUserId() { return userId; }
    public String getDisplayName() { return displayName; }
}
