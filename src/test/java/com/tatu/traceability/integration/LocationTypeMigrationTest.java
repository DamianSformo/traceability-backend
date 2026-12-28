package com.tatu.traceability.integration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
class LocationTypeMigrationTest {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Test
    void normalizesExistingLocationTypes() throws Exception {
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
                .target(MigrationVersion.fromVersion("1")).load().migrate();
        try (var connection = DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
             var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO location (id, name, type) VALUES "
                    + "(1, 'Room', 'AMBIENT'), "
                    + "(2, 'Cool room', 'COOL'), "
                    + "(3, 'Fridge', 'FRIDGE'), "
                    + "(4, 'Freezer', 'FREEZER'), "
                    + "(5, 'Frozen storage', 'FROZEN'), "
                    + "(6, 'Other', 'OTHER'), "
                    + "(7, 'Shelf', 'SHELF'), "
                    + "(8, 'Warehouse', 'WAREHOUSE')");
        }
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword()).load().migrate();
        try (var connection = DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT type FROM location ORDER BY id")) {
            for (var expected : new String[] {
                    "AMBIENT", "AMBIENT", "REFRIGERATED", "REFRIGERATED",
                    "REFRIGERATED", "AMBIENT", "AMBIENT", "AMBIENT"
            }) {
                result.next();
                assertEquals(expected, result.getString(1));
            }
        }
    }
}
