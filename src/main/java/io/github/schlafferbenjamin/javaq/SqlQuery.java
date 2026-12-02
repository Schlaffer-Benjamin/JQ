package io.github.schlafferbenjamin.javaq;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class SqlQuery {
    private static final Set<String> ALLOWED_OPERATORS = Set.of(
        "=", "!=", "<", ">", "<=", ">=", "LIKE", "IN", "NOT LIKE"
    );


    private final String table;
    private final String rawSql;
    private final List<String> selectColumns = new ArrayList<>();
    private final List<String> whereClauses = new ArrayList<>();
    private final List<Object> parameters = new ArrayList<>();
    private final List<String> orderByClauses = new ArrayList<>();
    private Integer limit;
    private Integer offset;


    SqlQuery(String table) {
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("Table name cannot be n  ull or empty");
        };

        this.table = sanitizeIdentifier(table);
        this.rawSql = null;
    }

    static SqlQuery fromRaw(String rawSql, Object... params) {
        if (rawSql == null || rawSql.isBlank()) {
            throw new IllegalArgumentException("Raw SQL cannot be null or empty");
        }
        
        return new SqlQuery(rawSql.trim(), params);
    }

    private SqlQuery(String rawSql, Object... params) {
        this.table = null;
        this.rawSql = rawSql;

        if (params != null) {
            Collections.addAll(this.parameters, params);
        }
    }

    /**
     * Sanitizes an SQL identifier to prevent SQL injection.
     * Only allows alphanumeric characters, underscores, dots, and asterisks.
     * @param identifier - The identifier to sanitize.
     * @return - The sanitized identifier.
     */
    private String sanitizeIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Identifier cannot be null or empty");
        }


        String trimmed = identifier.trim();
        if (!trimmed.matches("^[a-zA-Z0-9_.*]+$")) {
            throw new IllegalArgumentException("Invalid identifier: " + identifier);
        }
        return trimmed;
    }

    // *  =================== SQL Query Building Methods ===================

    /**
     * Specifies the columns to select in the SQL query.
     * @param columns - The columns to select. If none are provided, throws a IllegalArgumentException.
     * @throws IllegalArgumentException if no columns are provided.
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery select(String... columns) {
        if (columns == null || columns.length == 0) {
            throw new IllegalArgumentException("At least one columns should be provided");
        }

        for (String column : columns) {
            selectColumns.add(sanitizeIdentifier(column));    
        }
        return this;
    }


    /**
     * Adds a WHERE clause to the SQL query.
     * @param column - The column name for the WHERE clause.
     * @param operator - The SQL operator for the WHERE clause
     * @param value - The value to compare against in the WHERE clause.
     * @throws IllegalArgumentException if the operator is not supported or if the value is invalid
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery where(String column, String operator, Object value) {
        String cleanCol = sanitizeIdentifier(column);

        if (operator == null || operator.isBlank()) {
            throw new IllegalArgumentException("Operator cannot be null or empty");
        }

        String cleanOperator = operator.trim().toUpperCase();
        if (!ALLOWED_OPERATORS.contains(cleanOperator)) {
            throw new IllegalArgumentException("Unsupported SQL operator: " + operator);
        }

        if (cleanOperator.equals("IN")) {
            if (!(value instanceof Iterable<?> items)) {
                throw new IllegalArgumentException("IN operator requires an Iterable value");
            }

            List<String> placeholders = new ArrayList<>();
            for (Object item : items) {
                placeholders.add("?");
                parameters.add(item);
            }

            if (placeholders.isEmpty()) {
                throw new IllegalArgumentException("IN operator collection cannot be empty");
            }
            whereClauses.add(cleanCol + " IN (" + String.join(", ", placeholders) + ")");
        } else { 
            whereClauses.add(cleanCol + " " + cleanOperator + " ?");
            parameters.add(value);
        }
        return this;
    }

    /**
     * Adds a WHERE clause with the default operator "=" to the SQL query.
     * @param column - The column name for the WHERE clause.
     * @param value - The value to compare against in the WHERE clause.
     * @return - The current SqlQuery instance for method chaining. 
     */
    public SqlQuery where(String column, Object value) {
        return where(column, "=", value);
    }


    /**
     * Adds an ORDER BY clause to the SQL query.
     * @param column - The column name to order by.
     * @param ascending - Whether to order in ascending (true) or descending (false) order.
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery orderBy(String column, boolean ascending) {
        String cleanCol = sanitizeIdentifier(column);
        orderByClauses.add(cleanCol + (ascending ? " ASC" : " DESC"));
        return this;
    }

    /**
     * Adds an ORDER BY clause to the SQL query with ascending order by default.
     * @param column - The column name to order by.
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery orderBy(String column) {
        return orderBy(column, true);
    }

    /**
     * Sets a LIMIT on the number of results returned by the SQL query.
     * @param limit - The maximum number of results to return. Must be non-negative.
     * @throws IllegalArgumentException if the limit is negative.
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery limit(int limit) {
        if (limit < 0) { 
            throw new IllegalArgumentException("Limit cannot be negative");
        }
        this.limit = limit;
        return this;
    }

    /**
     * Sets an offset for the SQL query results.
     * @param offset - The number of results to skip. Must be non-negative.
     * @throws IllegalArgumentException if the offset is negative.
     * @return - The current SqlQuery instance for method chaining.
     */
    public SqlQuery offset(int offset) {
        if (offset < 0) {
            throw new IllegalArgumentException("Offset cannot be negative");
        }
        this.offset = offset;
        return this;
    }

    /**
     * Generates the SQL query string based on the specified clauses and parameters.
     * @return - The generated SQL query string.
     */
    public String toSql() {
        if (rawSql != null) {
            return rawSql;
        }

        StringBuilder sql = new StringBuilder("SELECT ");
        sql.append(selectColumns.isEmpty() ? "*" : String.join(", ", selectColumns));
        sql.append(" FROM ").append(table);

        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }
        if (!orderByClauses.isEmpty()) {
            sql.append(" ORDER BY ").append(String.join(", ", orderByClauses));
        }
        if (limit != null) {
            sql.append(" LIMIT ").append(limit);
        }
        if (offset != null) {
            sql.append(" OFFSET ").append(offset);
        }

        return sql.toString();
    }

    /**
     * Returns an unmodifiable list of parameters to be used in the SQL query.
     * @return - An unmodifiable list of parameters for the SQL query.
     */
    public List<Object> getParameters() {
        return Collections.unmodifiableList(parameters);
    }

    private void ensureNotRaw() {
        if (rawSql != null) {
            throw new IllegalStateException("Cannot modify a raw SQL query");
        }
    }
}
