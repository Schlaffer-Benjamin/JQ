package io.github.schlafferbenjamin.javaq;

public class SQL {
    private SQL() {
        //Private constructor to prevent instantiation
    }

    public static SqlQuery from(String table) {
        return new SqlQuery(table);
    }

    public static SqlQuery raw(String rawQuery, Object... params) {
        return SqlQuery.fromRaw(rawQuery, params);
    }
}
