package com.resqpaw.operations;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class IncidentReportSchemaMigration implements ApplicationRunner {

    private static final String TABLE_NAME = "incident_reports";
    private static final String REPLACEMENT_TABLE_NAME = "incident_reports_migrating";
    private static final Pattern INCIDENT_TYPE_CHECK =
            Pattern.compile("(?i)(incident_type\\s+in\\s*\\()([^)]*)(\\))");
    private static final Pattern TABLE_DECLARATION =
            Pattern.compile("(?i)CREATE\\s+TABLE\\s+(?:\"|`)?incident_reports(?:\"|`)?(?=\\s*\\()");

    private final DataSource dataSource;

    public IncidentReportSchemaMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            String tableSql = readTableSql(connection);
            Matcher typeCheck = INCIDENT_TYPE_CHECK.matcher(tableSql);
            if (!typeCheck.find() || typeCheck.group(2).contains("'NEGLECTED'")) {
                return;
            }

            String values = typeCheck.group(2);
            String updatedValues = values.matches("(?s).*'OTHER'.*")
                    ? values.replaceFirst("'OTHER'", "'NEGLECTED','OTHER'")
                    : values + ",'NEGLECTED'";
            String updatedSql = typeCheck.replaceFirst(
                    Matcher.quoteReplacement(typeCheck.group(1) + updatedValues + typeCheck.group(3)));
            Matcher tableDeclaration = TABLE_DECLARATION.matcher(updatedSql);
            if (!tableDeclaration.find()) {
                throw new SQLException("Could not identify the incident_reports table declaration for migration.");
            }
            String replacementTableSql = tableDeclaration.replaceFirst(
                    Matcher.quoteReplacement("CREATE TABLE " + REPLACEMENT_TABLE_NAME));

            migrateTable(connection, replacementTableSql, readColumnNames(connection), readIndexesAndTriggers(connection));
        }
    }

    private String readTableSql(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            statement.setString(1, TABLE_NAME);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The incident_reports table does not exist.");
                }
                return result.getString("sql");
            }
        }
    }

    private List<String> readColumnNames(Connection connection) throws SQLException {
        List<String> columns = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA table_info('" + TABLE_NAME + "')")) {
            while (result.next()) {
                columns.add(result.getString("name"));
            }
        }
        if (columns.isEmpty()) {
            throw new SQLException("The incident_reports table has no columns to migrate.");
        }
        return columns;
    }

    private List<String> readIndexesAndTriggers(Connection connection) throws SQLException {
        List<String> definitions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT sql FROM sqlite_master "
                        + "WHERE tbl_name = ? AND type IN ('index', 'trigger') AND sql IS NOT NULL")) {
            statement.setString(1, TABLE_NAME);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    definitions.add(result.getString("sql"));
                }
            }
        }
        return definitions;
    }

    private void migrateTable(
            Connection connection,
            String replacementTableSql,
            List<String> columns,
            List<String> indexesAndTriggers) throws SQLException {
        if (!connection.getAutoCommit()) {
            throw new SQLException("The incident_reports migration requires a connection without an active transaction.");
        }

        String columnList = columns.stream()
                .map(IncidentReportSchemaMigration::quoteIdentifier)
                .reduce((left, right) -> left + ", " + right)
                .orElseThrow();
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = OFF");
            boolean transactionStarted = false;
            try {
                connection.setAutoCommit(false);
                transactionStarted = true;
                statement.execute(replacementTableSql);
                statement.execute("INSERT INTO " + REPLACEMENT_TABLE_NAME + " (" + columnList + ") "
                        + "SELECT " + columnList + " FROM " + TABLE_NAME);
                statement.execute("DROP TABLE " + TABLE_NAME);
                statement.execute("ALTER TABLE " + REPLACEMENT_TABLE_NAME + " RENAME TO " + TABLE_NAME);
                for (String definition : indexesAndTriggers) {
                    statement.execute(definition);
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                if (transactionStarted) {
                    connection.rollback();
                }
                throw exception;
            } finally {
                if (transactionStarted) {
                    connection.setAutoCommit(true);
                }
                statement.execute("PRAGMA foreign_keys = ON");
            }
        }
    }

    private static String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
