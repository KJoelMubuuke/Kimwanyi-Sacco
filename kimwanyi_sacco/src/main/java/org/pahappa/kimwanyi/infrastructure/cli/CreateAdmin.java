package org.pahappa.kimwanyi.infrastructure.cli;

import org.pahappa.kimwanyi.domain.model.DomainException;
import org.pahappa.kimwanyi.infrastructure.Application;
import org.pahappa.kimwanyi.infrastructure.Environment;

/**
 * Creates the first administrator from ADMIN_USERNAME and ADMIN_PASSWORD, so no
 * default password ever has to be published. See the README.
 */
public final class CreateAdmin {

    private CreateAdmin() {
    }

    public static void main(String[] args) {
        String username = Environment.require("ADMIN_USERNAME");
        String password = Environment.require("ADMIN_PASSWORD");
        try {
            Application.get().accounts().createAdministrator(username, password);
            System.out.println("Administrator '" + username + "' created.");
        } catch (DomainException e) {
            System.err.println(e.getMessage());
        } finally {
            Application.shutdown();
        }
    }
}
