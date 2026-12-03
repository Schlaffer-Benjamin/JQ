# javaq (`JQ` + `SQL`)


A lightweight, fluent LINQ and SQL query library for Java—built by a developer who loved C# LINQ and wanted that same clean, zero-boilerplate experience in Java.


## Features


    **Lazy LINQ-style Collections (`JQ`):** Chain `where`, `select`, `selectMany`, `orderBy`, `thenBy`, `distinct`, `take`, `skip`, `first`, `single`, and more on any `Iterable`.
    **Fluent JDBC Query Builder (`SQL`):** Build parameterized `select`, `insert`, `update`, and `delete` queries with automatic identifier sanitization and record/class row mapping.
    **Zero External Dependencies:** Pure Java (`java.sql`, `java.util`).


---


## Quickstart


### 1. In-Memory LINQ Queries (`JQ`)


```java

List<String> activeAdultNames = JQ.from(users)

.where(u -> u.active() && u.age() >= 18)

.orderBy(User::name)

.select(User::name)

.toList();


```


### 2. SQL handling (`SQL`)


```java

SQL.connect("jdbc:postgresql://localhost:5432/mydb", "user", "password");



List<User> users = SQL.select("users") // or SQL.from("users")

.select("id", "first_name", "active")

.where("active", true)

.where("age", ">=", 18)

.orderBy("first_name")

.limit(10)

.toList(User.class);



SQL.select("users")

.where("active", true)

.forEach(User.class, user -> System.out.println(user.firstName()));



// INSERT

SQL.insert("users")

.set("first_name", "Alice")

.set("active", true)

.execute();


// UPDATE

SQL.update("users")

.set("active", false)

.where("id", 1)

.execute();


// DELETE (requires a WHERE clause to prevent accidental full-table wipes)

SQL.delete("users")

.where("id", 1)

.execute();

Optional<User> user = SQL.raw("SELECT * FROM users WHERE email = ?", "alice@example.com")

.first(User.class);


```



---


## License & Commercial Use


This project is licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)** for open-source, educational, and non-commercial use.


**Commercial Use:** Companies and commercial entities may **not** incorporate, redistribute, or sell this software (or proprietary/closed-source products built with it) without obtaining explicit written permission from the author (**Benjamin Schlaffer**).


As long as your product is not built around harming others, written permission for commercial use will be granted freely with no fees upon request.


To request commercial permission, contact: **schlaffer.karoly.benjamin@gmail.com**