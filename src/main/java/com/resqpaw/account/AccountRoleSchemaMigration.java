package com.resqpaw.account;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccountRoleSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public AccountRoleSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute((Connection connection) -> {
            String schema = readAccountSchema(connection);
            if (schema == null || supportsAllRoles(schema)) {
                return null;
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = OFF");
                connection.setAutoCommit(false);
                statement.execute("CREATE TABLE accounts_role_migration ("
                        + "id integer primary key, "
                        + "created_at timestamp not null, "
                        + "email varchar(254) not null unique, "
                        + "name varchar(80) not null, "
                        + "password_hash varchar(60) not null, "
                        + "role varchar(20) not null default 'USER')");
                statement.execute("INSERT INTO accounts_role_migration "
                        + "(id, created_at, email, name, password_hash, role) "
                        + "SELECT id, created_at, email, name, password_hash, role FROM accounts");
                statement.execute("DROP TABLE accounts");
                statement.execute("ALTER TABLE accounts_role_migration RENAME TO accounts");
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("PRAGMA foreign_keys = ON");
                }
            }
            return null;
        });
    }

    private String readAccountSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             var resultSet = statement.executeQuery(
                     "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'accounts'")) {
            return resultSet.next() ? resultSet.getString(1) : null;
        }
    }

    private boolean supportsAllRoles(String schema) {
        String normalizedSchema = schema.toLowerCase(Locale.ROOT);
        if (!normalizedSchema.contains("check") || !normalizedSchema.contains("role in")) {
            return true;
        }
        for (AccountRole role : AccountRole.values()) {
            if (!normalizedSchema.contains("'" + role.name().toLowerCase(Locale.ROOT) + "'")) {
                return false;
            }
        }
        return true;
    }
}
