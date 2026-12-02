package io.github.schlafferbenjamin.javaq;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SqlExecutionTest {

    record User(int id, String firstName, boolean active) {}

    @BeforeEach
    void setUp() {
        // DB_CLOSE_DELAY=-1 keeps the in-memory DB alive across multiple open/close connections
        SQL.connect("jdbc:h2:mem:javaq_test;DB_CLOSE_DELAY=-1");

        SQL.raw("DROP TABLE IF EXISTS users").execute();
        SQL.raw("""
            CREATE TABLE users (
                id INT PRIMARY KEY,
                first_name VARCHAR(100),
                active BOOLEAN
            )
            """).execute();

        SQL.raw("INSERT INTO users (id, first_name, active) VALUES (?, ?, ?)", 1, "Alice", true).execute();
        SQL.raw("INSERT INTO users (id, first_name, active) VALUES (?, ?, ?)", 2, "Bob", false).execute();
        SQL.raw("INSERT INTO users (id, first_name, active) VALUES (?, ?, ?)", 3, "Charlie", true).execute();
    }

    @AfterEach
    void tearDown() {
        SQL.disconnect();
    }

    @Test
    void queriesBuilderAgainstLiveDatabase() {
        List<User> activeUsers = SQL.from("users")
                .where("active", true)
                .orderBy("id", false)
                .toList(User.class);

        assertEquals(2, activeUsers.size());
        assertEquals(new User(3, "Charlie", true), activeUsers.get(0));
        assertEquals(new User(1, "Alice", true), activeUsers.get(1));
    }

    @Test
    void queriesRawSqlAgainstLiveDatabase() {
        Optional<User> bob = SQL.raw("SELECT * FROM users WHERE first_name = ?", "Bob")
                .first(User.class);

        assertTrue(bob.isPresent());
        assertEquals(2, bob.get().id());
        assertFalse(bob.get().active());
    }

    @Test
    void updatesAndDeletesAgainstLiveDatabase() {
        int updated = SQL.raw("UPDATE users SET active = ? WHERE id = ?", false, 1).execute();
        assertEquals(1, updated);

        Optional<User> alice = SQL.from("users").where("id", 1).first(User.class);
        assertTrue(alice.isPresent());
        assertFalse(alice.get().active());
    }
}