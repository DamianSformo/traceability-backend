package com.tatu.traceability.integration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
class BatchAllocationMigrationTest {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Test
    void backfillsDirectAndAmbiguousItemsButNotIdentifiedOutputs() throws Exception {
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword())
                .target(MigrationVersion.fromVersion("1")).load().migrate();
        try (var connection = DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
             var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO product (id, name, base_unit) VALUES (1, 'Product', 'KG')");
            statement.executeUpdate("INSERT INTO batch (id, product_id, intake_date, original_quantity) VALUES (1, 1, '2026-01-01', 10)");
            statement.executeUpdate("INSERT INTO item (id, name, product_id, batch_id, initial_quantity, current_quantity, active, created_date) VALUES "
                    + "(1, 'Direct', 1, 1, 7, 7, 0, '2026-01-01 10:00:00'), "
                    + "(2, 'Output', 1, 1, 4, 4, 1, '2026-01-01 10:00:00'), "
                    + "(3, 'Unknown', 1, 1, 1, 1, 1, '2026-01-01 10:00:00')");
            statement.executeUpdate("INSERT INTO event (id, role, event_date) VALUES "
                    + "(1, 'CREACION', '2026-01-01 10:00:00'), (2, 'CREACION_ITEM', '2026-01-01 10:00:00')");
            statement.executeUpdate("INSERT INTO event_item (event_id, item_id, name, quantity, quantity_before, quantity_after) VALUES "
                    + "(1, 1, 'Direct', 7, 0, 7), (2, 2, 'Output', 4, 0, 4)");
        }
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword()).load().migrate();
        try (var connection = DriverManager.getConnection(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT batch_allocation_quantity FROM item ORDER BY id")) {
            for (var expected : new String[] { "7", "0", "1" }) {
                result.next();
                assertEquals(0, new BigDecimal(expected).compareTo(result.getBigDecimal(1)));
            }
        }
    }
}
