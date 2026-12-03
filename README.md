# JavaQ

JavaQ (`JQ` + `SQL`) is a lightweight, fluent LINQ-style query library for Java.

It combines lazy queries over Java `Iterable` values with a small, parameterized JDBC query builder.

## Features

- **Lazy LINQ-style collections (`JQ`)**: Chain `where`, `select`, `selectMany`, `orderBy`, `thenBy`, `distinct`, `take`, `skip`, `first`, `single`, and more over any `Iterable`.
- **Fluent JDBC queries (`SQL`)**: Build parameterized `select`, `insert`, `update`, and `delete` queries with identifier sanitization and row mapping.
- **Zero runtime dependencies**: Uses only the Java standard library and `java.sql`.

## Requirements

- Java 17 or newer
- A JDBC driver for your database

## Quickstart

### In-memory LINQ queries

```java
List<String> activeAdultNames = JQ.from(users)
    .where(user -> user.active() && user.age() >= 18)
    .orderBy(User::name)
    .select(User::name)
    .toList();
```

### SQL queries

Configure the database connection once:

```java
SQL.connect(
    "jdbc:postgresql://localhost:5432/mydb",
    "user",
    "password"
);
```

Build and execute a `SELECT` query:

```java
List<User> users = SQL.select("users")
    .select("id", "first_name", "active")
    .where("active", true)
    .where("age", ">=", 18)
    .orderBy("first_name")
    .limit(10)
    .toList(User.class);

SQL.select("users")
    .where("active", true)
    .forEach(User.class, user ->
        System.out.println(user.firstName())
    );
```

Insert, update, and delete rows:

```java
SQL.insert("users")
    .set("first_name", "Alice")
    .set("active", true)
    .execute();

SQL.update("users")
    .set("active", false)
    .where("id", 1)
    .execute();

SQL.delete("users")
    .where("id", 1)
    .execute();
```

Execute a parameterized raw query:

```java
Optional<User> user = SQL.raw(
    "SELECT * FROM users WHERE email = ?",
    "alice@example.com"
).first(User.class);
```

## Safety

SQL values are parameterized rather than interpolated into query text. Use `where` clauses with updates and deletes, as JavaQ rejects delete statements without a filter.

## License

JavaQ is licensed under the
[GNU Affero General Public License, Version 3](https://www.gnu.org/licenses/agpl-3.0.html)
(AGPL-3.0).
