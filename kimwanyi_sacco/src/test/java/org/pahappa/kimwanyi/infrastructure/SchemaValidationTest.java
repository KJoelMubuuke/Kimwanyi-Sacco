package org.pahappa.kimwanyi.infrastructure;

import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** CI creates a real MySQL database from schema.sql and sets these variables. */
@EnabledIfEnvironmentVariable(named = "SCHEMA_TEST_URL", matches = ".+")
class SchemaValidationTest {

    @Test
    @DisplayName("schema.sql matches the entities")
    void schemaMatchesEntities() {
        new Configuration().configure("hibernate.cfg.xml")
                .setProperty("hibernate.connection.url", System.getenv("SCHEMA_TEST_URL"))
                .setProperty("hibernate.connection.username", System.getenv("SCHEMA_TEST_USER"))
                .setProperty("hibernate.connection.password", System.getenv("SCHEMA_TEST_PASSWORD"))
                .setProperty("hibernate.hbm2ddl.auto", "validate")
                .buildSessionFactory()
                .close();
    }
}
