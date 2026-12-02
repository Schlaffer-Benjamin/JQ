package io.github.schlafferbenjamin.javaq;

import java.util.Collections;
import java.util.List;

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
}
