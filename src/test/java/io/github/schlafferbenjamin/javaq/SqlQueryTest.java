package io.github.schlafferbenjamin.javaq;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SqlQueryTest {

    @Test
    void buildsBasicSelectQuery() {
        SqlQuery query = SQL.from("users")
                .select("id", "username", "email")
                .where("age", ">=", 18)
                .where("active", true)
                .orderBy("username", true)
                .limit(10)
                .offset(20);

        assertEquals(
                "SELECT id, username, email FROM users WHERE age >= ? AND active = ? ORDER BY username ASC LIMIT 10 OFFSET 20",
                query.toSql()
        );
        assertEquals(List.of(18, true), query.getParameters());
    }

    @Test
    void expandsInOperatorPlaceholders() {
        SqlQuery query = SQL.from("users")
                .where("id", "IN", List.of(10, 20, 30));

        assertEquals("SELECT * FROM users WHERE id IN (?, ?, ?)", query.toSql());
        assertEquals(List.of(10, 20, 30), query.getParameters());
    }

    @Test
    void supportsRawSqlWithAndWithoutParams() {
        SqlQuery simple = SQL.raw("SELECT * FROM users WHERE id = 5");
        assertEquals("SELECT * FROM users WHERE id = 5", simple.toSql());
        assertTrue(simple.getParameters().isEmpty());

        SqlQuery parameterized = SQL.raw("SELECT * FROM users WHERE email LIKE ? AND age > ?", "%@gmail.com", 21);
        assertEquals("SELECT * FROM users WHERE email LIKE ? AND age > ?", parameterized.toSql());
        assertEquals(List.of("%@gmail.com", 21), parameterized.getParameters());
    }

    @Test
    void blocksSqlInjectionInIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> SQL.from("users; DROP TABLE users--"));
        assertThrows(IllegalArgumentException.class, () -> SQL.from("users").where("age = 1 OR 1=1 --", 5));
        assertThrows(IllegalArgumentException.class, () -> SQL.from("users").where("age", "DROP", 5));
    }
}