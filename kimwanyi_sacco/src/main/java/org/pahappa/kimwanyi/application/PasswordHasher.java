package org.pahappa.kimwanyi.application;

public interface PasswordHasher {

    String hash(String password);

    boolean matches(String password, String hash);
}
