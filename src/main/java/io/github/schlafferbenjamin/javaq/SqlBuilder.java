package io.github.schlafferbenjamin.javaq;

import io.github.schlafferbenjamin.javaq.exception.SQLDeleteException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class SqlBuilder extends SqlQuery {
    private enum Mode { SELECT, INSERT, UPDATE, DELETE}

    private static final Set<String> ALLOWED_OPERATORS = Set.of(
        "=", "!=", "<", ">", "<=", ">=", "LIKE", "IN", "NOT LIKE"
    );
    
    private final Mode mode;
    private final String table;
    private final List<String> selectColumns  = new ArrayList<>();
    private final List<String> writeColumns   = new ArrayList<>();
    private final List<Object> writeValues    = new ArrayList<>(); 
    private final List<String> whereClauses   = new ArrayList<>();
    private final List<Object> whereValues    = new ArrayList<>();
    private final List<String> orderByClauses = new ArrayList<>();
    private Integer limit;
    private Integer offset;

    SqlBuilder(String table) {
        this(Mode.SELECT, table);
    }

    private SqlBuilder(Mode mode, String table) {
        super(null, new ArrayList<>());
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("Table name cannot be null or empty");
        }
        this.mode = mode;
        this.table = sanitizeIdentifier(table);
    }

    /**
     * Creates a new {@link SqlBuilder} configured for an {@code INSERT} query on the specified table.
     *
     * @param table the target database table name
     * @return a new {@link SqlBuilder} in {@code INSERT} mode
     */
    static SqlBuilder insertInto(String table) {
        return new SqlBuilder(Mode.INSERT, table);
    }

    /**
     * Creates a new {@link SqlBuilder} configured for an {@code UPDATE} query on the specified table.
     *
     * @param table the target database table name
     * @return a new {@link SqlBuilder} in {@code UPDATE} mode
     */
    static SqlBuilder update(String table) {
        return new SqlBuilder(Mode.UPDATE, table);
    }

    /**
     * Creates a new {@link SqlBuilder} configured for an {@code DELETE} query on the specified table.
     *
     * @param table the target database table name
     * @return a new {@link SqlBuilder} in {@code DELETE} mode
     */
    static SqlBuilder delete(String table) {
        return new SqlBuilder(Mode.DELETE ,table);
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

    /**
     * Sets a column/value pair for INSERT or UPDATE queries.
     * @param column - The column name to set.
     * @param value - The value to assign to the column.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder set(String column, Object value) {
        if (mode != Mode.INSERT && mode != Mode.UPDATE) {
            throw new IllegalStateException("set() can only be used with INSERT or UPDATE queries");
        }

        writeColumns.add(sanitizeIdentifier(column));
        writeValues.add(value);
        return this;
    }

    /**
     * Specifies the columns to select in the SQL query.
     * @param columns - The columns to select. If none are provided, throws a IllegalArgumentException.
     * @throws IllegalArgumentException if no columns are provided.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder select(String... columns) {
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
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder where(String column, String operator, Object value) {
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
                whereValues.add(item);
            }

            if (placeholders.isEmpty()) {
                throw new IllegalArgumentException("IN operator collection cannot be empty");
            }
            whereClauses.add(cleanCol + " IN (" + String.join(", ", placeholders) + ")");
        } else {
            whereClauses.add(cleanCol + " " + cleanOperator + " ?");
            whereValues.add(value);
        }
        return this;
    }

    /**
     * Adds a WHERE clause with the default operator "=" to the SQL query.
     * @param column - The column name for the WHERE clause.
     * @param value - The value to compare against in the WHERE clause.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder where(String column, Object value) {
        return where(column, "=", value);
    }

    /**
     * Adds an ORDER BY clause to the SQL query.
     * @param column - The column name to order by.
     * @param ascending - Whether to order in ascending (true) or descending (false) order.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder orderBy(String column, boolean ascending) {
        String cleanCol = sanitizeIdentifier(column);
        orderByClauses.add(cleanCol + (ascending ? " ASC" : " DESC"));
        return this;
    }

    /**
     * Adds an ORDER BY clause to the SQL query with ascending order by default.
     * @param column - The column name to order by.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder orderBy(String column) {
        return orderBy(column, true);
    }

    /**
     * Sets a LIMIT on the number of results returned by the SQL query.
     * @param limit - The maximum number of results to return. Must be non-negative.
     * @throws IllegalArgumentException if the limit is negative.
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder limit(int limit) {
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
     * @return - The current SqlBuilder instance for method chaining.
     */
    public SqlBuilder offset(int offset) {
        if (offset < 0) {
            throw new IllegalArgumentException("Offset cannot be negative");
        }
        this.offset = offset;
        return this;
    }


    @Override 
    public List<Object> getParameters() {
        List<Object> allParams = new ArrayList<>(writeValues);
        allParams.addAll(whereValues);
        return Collections.unmodifiableList(allParams);
    }


    /**
     * Generates the SQL query string based on the specified clauses and parameters.
     * @return - The generated SQL query string.
     */
    @Override
    public String toSql() {
        return switch(mode) {
            case SELECT -> buildSelect();
            case INSERT -> buildInsert();
            case UPDATE -> buildUpdate();
            case DELETE -> buildDelete();
        };
    }

    /**
     * Builds the SELECT SQL querry with sanitized identifiers
     * @return - the compiled SELECT SQL query String
     */
    private String buildSelect() {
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
     * Builds the INSERT SQL querry with sanitized identifiers.
     * @return - the compiled INSERT SQL query String
     * @throws IllegalStateException If the writeColumns is an empty list and there is nothing to modify
     */
    private String buildInsert() {
        if (writeColumns.isEmpty()) {
            throw new IllegalStateException("INSERT querry needs at least one set(column, value) to work");
        }
        String cols = String.join(", ", writeColumns);
        String placeholders = String.join(", ", JQ.from(writeColumns).select(c -> "?"));
        return "INSERT INTO " + table + " (" + cols + ") VALUES (" + placeholders + ")";
    }

    /**
     * Builds the UPDATE SQL querry with sanitized identifiers.
     * @return - the compiled UPDATE SQL query String
     * @throws IllegalStateException If the writeColumns is an empty list and there is nothing to modify
     */
    private String buildUpdate() {
        if (writeColumns.isEmpty()) {
            throw new IllegalStateException("UPDATE query needs at least one set(column, value) to work");
        }

        String setClause = String.join(", ", JQ.from(writeColumns).select(col -> col + " = ?"));
        StringBuilder sql = new StringBuilder("UPDATE ").append(table).append(" SET ").append(setClause);

        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }

        return sql.toString();
    }

    /**
     * Builds the DELETE SQL querry with sanitized identifiers.
     * @return - the compiled DELETE SQL query String
     * @throws SQLDeleteException If the whereClauses is an empty list and there is nothing to modify
     */
    private String buildDelete() {
        if (whereClauses.isEmpty()) throw new SQLDeleteException("Deletion must contain whereClause so it doesn't delete the whole database.");

        return "DELETE FROM " + table + " WHERE " + String.join(" AND ", whereClauses);
    }
}
