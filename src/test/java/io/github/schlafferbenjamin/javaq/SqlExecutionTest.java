package io.github.schlafferbenjamin.javaq;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SqlExecutionTest {

    public record User(int id, String firstName, boolean active) {}

    private Connection connection;

    @BeforeEach
    void setUp() throws Exception {
        // Swap to "jdbc:sqlite::memory:" if your test dependency is sqlite-jdbc instead of H2
        connection = DriverManager.getConnection("jdbc:h2:mem:javaq_test;DB_CLOSE_DELAY=-1");
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE users (
                    id INT PRIMARY KEY,
                    first_name VARCHAR(100),
                    active BOOLEAN
                )
            """);
        }
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DROP TABLE users");
        }
        connection.close();
    }

    @Test
    void fullCrudAndForEachLifecycle() {
        // 1. INSERT
        int inserted1 = SqlBuilder.insertInto("users")
            .set("id", 1)
            .set("first_name", "Alice")
            .set("active", true)
            .execute(connection);

        int inserted2 = SqlBuilder.insertInto("users")
            .set("id", 2)
            .set("first_name", "Bob")
            .set("active", false)
            .execute(connection);

        assertEquals(1, inserted1);
        assertEquals(1, inserted2);

        // 2. SELECT + Record mapping
        List<User> allUsers = new SqlBuilder("users")
            .orderBy("id")
            .toList(connection, User.class);

        assertEquals(2, allUsers.size());
        assertEquals(new User(1, "Alice", true), allUsers.get(0));

        // 3. forEach streaming
        List<String> streamedNames = new ArrayList<>();
        new SqlBuilder("users")
            .orderBy("id")
            .forEach(connection, User.class, u -> streamedNames.add(u.firstName()));

        assertEquals(List.of("Alice", "Bob"), streamedNames);

        // 4. Scalar type mapping
        List<String> scalarNames = new SqlBuilder("users")
            .select("first_name")
            .where("active", true)
            .toList(connection, String.class);

        assertEquals(List.of("Alice"), scalarNames);

        // 5. UPDATE
        int updated = SqlBuilder.update("users")
            .set("active", true)
            .where("id", 2)
            .execute(connection);

        assertEquals(1, updated);
        Optional<User> updatedBob = new SqlBuilder("users").where("id", 2).first(connection, User.class);
        assertTrue(updatedBob.isPresent());
        assertTrue(updatedBob.get().active());

        // 6. DELETE
        int deleted = SqlBuilder.delete("users")
            .where("id", 1)
            .execute(connection);

        assertEquals(1, deleted);
        assertEquals(1, new SqlBuilder("users").toList(connection, User.class).size());
    }
}