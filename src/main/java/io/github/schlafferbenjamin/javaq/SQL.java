package io.github.schlafferbenjamin.javaq;

import java.util.List;

public class SQL {
    private SQL() {
        //Private constructor to prevent instantiation
    }

    public static SqlBuilder from(String table) {
        return new SqlBuilder(table);
    }

    public static SqlQuery raw(String rawQuery, Object... params) {
        if (rawQuery == null || rawQuery.isBlank()) {
            throw new IllegalArgumentException("Raw SQL cannot be null or empty");
        }

        return new SqlQuery(rawQuery.trim(), List.of(params));
    }
}
