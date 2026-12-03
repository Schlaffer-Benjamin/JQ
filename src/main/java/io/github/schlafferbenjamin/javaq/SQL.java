package io.github.schlafferbenjamin.javaq;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Arrays;
import java.util.Collections;

/**
 * Main static entry point for configuring database connections and building SQL queries.
 */
public final class SQL {

    /**
     * Functional interface for supplying JDBC database connections.
     */
    @FunctionalInterface
    public interface ConnectionProvider {
        /**
         * Opens and returns a database connection.
         *
         * @return an active JDBC Connection
         * @throws SQLException if a database access error occurs
         */
        Connection get() throws SQLException;
    }

    private static volatile ConnectionProvider connectionProvider;
    private static volatile AutoCloseable closeableSource;

    private SQL() {}

    /**
     * Configures the default database connection using a JDBC URL, username, and password.
     *
     * @param url      the JDBC connection URL
     * @param user     the database username
     * @param password the database password
     */
    public static synchronized void connect(String url, String user, String password) {
        Objects.requireNonNull(url, "Database URL cannot be null");
        disconnect();
        connectionProvider = () -> DriverManager.getConnection(url, user, password);
    }

    /**
     * Configures the default database connection using a JDBC URL.
     *
     * @param url the JDBC connection URL
     */
    public static synchronized void connect(String url) {
        Objects.requireNonNull(url, "Database URL cannot be null");
        disconnect();
        connectionProvider = () -> DriverManager.getConnection(url);
    }

    /**
     * Configures the default database connection using a {@link DataSource}.
     *
     * @param dataSource the DataSource to pull connections from
     */
    public static synchronized void connect(DataSource dataSource) {
        Objects.requireNonNull(dataSource, "DataSource cannot be null");
        disconnect();
        connectionProvider = dataSource::getConnection;
        if (dataSource instanceof AutoCloseable closeable) {
            closeableSource = closeable;
        }
    }

    /**
     * Clears the active connection configuration and closes the underlying DataSource if applicable.
     */
    public static synchronized void disconnect() {
        connectionProvider = null;
        if (closeableSource != null) {
            try {
                closeableSource.close();
            } catch (Exception e) {
                throw new RuntimeException("Failed to close database DataSource", e);
            } finally {
                closeableSource = null;
            }
        }
    }

    /**
     * Checks whether a database connection provider is currently configured.
     *
     * @return true if a connection provider is set, false otherwise
     */
    public static boolean isConnected() {
        return connectionProvider != null;
    }

    static Connection openConnection() throws SQLException {
        ConnectionProvider provider = connectionProvider;
        if (provider == null) {
            throw new IllegalStateException(
                "No database configured. Call SQL.connect(...) first or pass a Connection explicitly."
            );
        }
        return provider.get();
    }

    /**
     * Starts a SELECT query on the given table.
     * Does the same as SQL.select, matching the JQ.from naming convention.
     *
     * @param table the database table
     * @return a new SqlBuilder in SELECT mode
     */
    public static SqlBuilder from(String table) {
        return new SqlBuilder(table);
    }

    /**
     * Starts a SELECT query on the given table.
     * Does the same as SQL.from, with a matching naming convention to its sibling functions (insert, update, delete).
     *
     * @param table the database table
     * @return a new SqlBuilder in SELECT mode
     */
    public static SqlBuilder select(String table) {
        return new SqlBuilder(table);
    }

    /**
     * Starts an INSERT query on the given table.
     *
     * @param table the database table
     * @return a new SqlBuilder in INSERT mode
     */
    public static SqlBuilder insert(String table) {
        return SqlBuilder.insertInto(table);
    }

    /**
     * Starts an UPDATE query on the given table.
     *
     * @param table the database table
     * @return a new SqlBuilder in UPDATE mode
     */
    public static SqlBuilder update(String table) {
        return SqlBuilder.update(table);
    }

    /**
     * Starts a DELETE query on the given table.
     *
     * @param table the database table
     * @return a new SqlBuilder in DELETE mode
     */
    public static SqlBuilder delete(String table) {
        return SqlBuilder.delete(table);
    }

    /**
     * Creates a parameterized query from a raw SQL string and optional placeholder parameters.
     *
     * @param rawQuery the raw SQL string with {@code ?} placeholders
     * @param params   the values to bind to the placeholders in order
     * @return a new SqlQuery ready for execution
     */
    public static SqlQuery raw(String rawQuery, Object... params) {
        if (rawQuery == null || rawQuery.isBlank()) {
            throw new IllegalArgumentException("Raw SQL cannot be null or empty");
        }
        List<Object> paramList = (params == null)
            ? Collections.singletonList(null)
            : Arrays.asList(params);

        return new SqlQuery(rawQuery.trim(), paramList);
    }
}