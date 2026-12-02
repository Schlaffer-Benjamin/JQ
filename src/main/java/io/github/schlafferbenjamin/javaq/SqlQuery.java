package io.github.schlafferbenjamin.javaq;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SqlQuery {
    protected final String sql;
    protected final List<Object> parameters;

    SqlQuery(String sql, List<Object> parameters) {
        this.sql = sql;
        this.parameters = parameters;
    }

    /**
     * Returns the SQL query string.
     * @return the SQL query string.
     */
    public String toSql() {
        return sql;
    }

    /**
     * Returns an unmodifiable list of parameters to be used in the SQL query.
     * @return an unmodifiable list of parameters for the SQL query.
     */
    public List<Object> getParameters() {
        return Collections.unmodifiableList(parameters);
    }


    /**
     * Executes the SQL query using the provided connection and returns the number of affected rows.
     * @param connection the database connection to use for executing the query
     * @return the number of rows affected by the SQL query
     * @throws NullPointerException if the provided connection is null
     * @throws RuntimeException if an SQL exception occurs during query execution
     */
    public int execute(Connection connection) {
        Objects.requireNonNull(connection, "Connection cannot be null");
        String compiledSql = toSql();
        List<Object> params = getParameters();

        try (PreparedStatement stmt = connection.prepareStatement(compiledSql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to execute SQL update: " + compiledSql, e);
        }
    }

    /**
     * Executes the SQL query using a new database connection and returns the number of affected rows.
     * @return the number of rows affected by the SQL query
     * @throws RuntimeException if an SQL exception occurs during query execution or if a connection cannot be opened
     */
    public int execute() {
        try (Connection connection = SQL.openConnection()) {
            return execute(connection);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open database connection", e);
        }
    }
}
