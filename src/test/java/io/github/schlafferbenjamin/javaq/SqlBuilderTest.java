package io.github.schlafferbenjamin.javaq;

import io.github.schlafferbenjamin.javaq.exception.SQLDeleteException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqlBuilderTest {

    @Test
    void buildsSelectWithWhereOrderLimitOffset() {
        SqlBuilder query = new SqlBuilder("users")
            .select("id", "first_name")
            .where("active", true)
            .where("age", ">=", 18)
            .orderBy("first_name", false)
            .limit(10)
            .offset(5);

        assertEquals(
            "SELECT id, first_name FROM users WHERE active = ? AND age >= ? ORDER BY first_name DESC LIMIT 10 OFFSET 5",
            query.toSql()
        );
        assertEquals(List.of(true, 18), query.getParameters());
    }

    @Test
    void buildsSelectWithInOperator() {
        SqlBuilder query = new SqlBuilder("users")
            .where("id", "IN", List.of(1, 2, 3));

        assertEquals("SELECT * FROM users WHERE id IN (?, ?, ?)", query.toSql());
        assertEquals(List.of(1, 2, 3), query.getParameters());
    }

    @Test
    void buildsInsertQueryAndParameters() {
        SqlBuilder query = SqlBuilder.insertInto("users")
            .set("first_name", "Alice")
            .set("active", true);

        assertEquals("INSERT INTO users (first_name, active) VALUES (?, ?)", query.toSql());
        assertEquals(List.of("Alice", true), query.getParameters());
    }

    @Test
    void throwsWhenInsertHasNoSetCalls() {
        SqlBuilder query = SqlBuilder.insertInto("users");
        assertThrows(IllegalStateException.class, query::toSql);
    }

    @Test
    void buildsUpdateQueryWithCorrectParameterOrder() {
        // Call where() BEFORE set() to verify writeValues still bind before whereValues
        SqlBuilder query = SqlBuilder.update("users")
            .where("id", 42)
            .set("first_name", "Bob")
            .set("active", false);

        assertEquals("UPDATE users SET first_name = ?, active = ? WHERE id = ?", query.toSql());
        assertEquals(List.of("Bob", false, 42), query.getParameters());
    }

    @Test
    void throwsWhenUpdateHasNoSetCalls() {
        SqlBuilder query = SqlBuilder.update("users").where("id", 1);
        assertThrows(IllegalStateException.class, query::toSql);
    }

    @Test
    void buildsDeleteQueryWithWhere() {
        SqlBuilder query = SqlBuilder.delete("users")
            .where("id", 99)
            .where("active", false);

        assertEquals("DELETE FROM users WHERE id = ? AND active = ?", query.toSql());
        assertEquals(List.of(99, false), query.getParameters());
    }

    @Test
    void throwsSqlDeleteExceptionWhenDeleteHasNoWhere() {
        SqlBuilder query = SqlBuilder.delete("users");
        assertThrows(SQLDeleteException.class, query::toSql);
    }

    @Test
    void throwsWhenSetCalledOnSelectOrDelete() {
        assertThrows(IllegalStateException.class, () -> new SqlBuilder("users").set("name", "Eve"));
        assertThrows(IllegalStateException.class, () -> SqlBuilder.delete("users").set("name", "Eve"));
    }

    @Test
    void rejectsMaliciousIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> new SqlBuilder("users; DROP TABLE users--"));
        assertThrows(IllegalArgumentException.class, () -> new SqlBuilder("users").select("name; --"));
        assertThrows(IllegalArgumentException.class, () -> SqlBuilder.insertInto("users").set("col=1--", "x"));
        assertThrows(IllegalArgumentException.class, () -> new SqlBuilder("users").where("id", "UNION SELECT", 1));
    }
}