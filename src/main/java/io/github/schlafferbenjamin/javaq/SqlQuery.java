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
    private final List<String> selectColumns = new ArrayList<>();
    private final List<String> whereClauses = new ArrayList<>();
    private final List<Object> parameters = new ArrayList<>();
    private final List<String> orderByClauses = new ArrayList<>();
    private Integer limit;
    private Integer offset;


    SqlQuery(String table) {
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("Table name cannot be null or empty");
        };

        this.table = sanitizeIdentifier(table);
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
}
