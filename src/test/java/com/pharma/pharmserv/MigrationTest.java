package com.pharma.pharmserv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.MySQLContainer;

@SuppressWarnings("null")
class MigrationTest {

    private static final MySQLContainer<?> MYSQL = IntegrationTestBase.MYSQL;

    private DriverManagerDataSource dataSource;
    private JdbcTemplate jdbc;

    @BeforeEach
    void createOldDatabase() {
        JdbcTemplate server = new JdbcTemplate(connectTo(MYSQL.getDatabaseName()));
        server.execute("DROP DATABASE IF EXISTS old_pharmserv");
        server.execute("CREATE DATABASE old_pharmserv");

        dataSource = connectTo("old_pharmserv");
        jdbc = new JdbcTemplate(dataSource);

        Flyway.configure().dataSource(dataSource).target("1").load().migrate();
        jdbc.execute("DROP TABLE flyway_schema_history");
        addUser(1, "alice", "alice@example.com");
    }

    @Test
    void upgradeKeepsExistingPrices() {
        jdbc.update("INSERT INTO pharma (medicine_name, purchase_rate, user_id) VALUES ('Paracetamol', 35, 1)");

        upgrade();

        assertThat(jdbc.queryForObject("SELECT purchase_rate FROM pharma", BigDecimal.class))
                .isEqualTo(new BigDecimal("35.00"));
    }

    @Test
    void upgradedDatabaseRejectsDuplicateUsers() {
        upgrade();

        assertThatThrownBy(() -> addUser(2, "alice", "other@example.com"))
                .isInstanceOf(DuplicateKeyException.class);
        assertThatThrownBy(() -> addUser(2, "other", "alice@example.com"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private void upgrade() {
        Flyway.configure()
                .dataSource(dataSource)
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();
    }

    private void addUser(int id, String userId, String email) {
        jdbc.update("INSERT INTO user (id, user_id, user_email, role) VALUES (?, ?, ?, 'USER')",
                id, userId, email);
    }

    private static DriverManagerDataSource connectTo(String database) {
        String url = MYSQL.getJdbcUrl().replace("/" + MYSQL.getDatabaseName(), "/" + database);
        return new DriverManagerDataSource(url, "root", MYSQL.getPassword());
    }
}