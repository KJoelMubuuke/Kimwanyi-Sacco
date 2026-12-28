package org.pahappa.kimwanyi.infrastructure.security;

import org.mindrot.jbcrypt.BCrypt;
import org.pahappa.kimwanyi.application.PasswordHasher;

public class BcryptPasswordHasher implements PasswordHasher {

    @Override
    public String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    @Override
    public boolean matches(String password, String hash) {
        return BCrypt.checkpw(password, hash);
    }
}
