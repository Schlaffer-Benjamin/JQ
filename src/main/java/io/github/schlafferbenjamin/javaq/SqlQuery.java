package io.github.schlafferbenjamin.javaq;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;  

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


    /**
     * Executes the SQL query using the provided connection and returns the number of affected rows.
     * @param connection the database connection to use for executing the query
     * @return the number of rows affected by the SQL query
     * @throws NullPointerException if the provided connection is null
     * @throws RuntimeException if an SQL exception occurs during query execution
     */
    public int execute(Connection connection) {
        Objects.requireNonNull(connection, "Connection cannot be null");
        String compiledSql = toSql();
        List<Object> params = getParameters();

        try (PreparedStatement stmt = connection.prepareStatement(compiledSql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to execute SQL update: " + compiledSql, e);
        }
    }

    /**
     * Executes the SQL query using a new database connection and returns the number of affected rows.
     * @return the number of rows affected by the SQL query
     * @throws RuntimeException if an SQL exception occurs during query execution or if a connection cannot be opened
     */
    public int execute() {
        try (Connection connection = SQL.openConnection()) {
            return execute(connection);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open database connection", e);
        }
    }

    /**
     * Executes the SQL query using a new database connection and applies the specified action to each row of the result set.
     * @param <T> the type of the objects to map the result set to
     * @param type the class of the objects to map the result set to
     * @param action the action to apply to each row of the result set
     */
    public <T> void forEach(Class<T> type, java.util.function.Consumer<T> actiopn) {
        try (Connection connection = SQL.openConnection()) {
            forEach(connection, type, actiopn);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open database connection", e);
        }
    } 


    /**
     * Executes the SQL query using the provided connection and applies the specified action to each row of the result set.
     * @param <T> the type of the objects to map the result set to
     * @param connection the database connection to use for executing the query
     * @param type the class of the objects to map the result set to
     * @param action the action to apply to each row of the result set
     */
    public <T> void forEach(Connection connection, Class<T> type, java.util.function.Consumer<T> action) {
        Objects.requireNonNull(connection, "Connection cannot be null");
        Objects.requireNonNull(type, "Target type cannot be null");
        Objects.requireNonNull(action, "Action cannot be null");

        String compiledSql = toSql();
        List<Object> params = getParameters();
        
        try (PreparedStatement statement = connection.prepareStatement(compiledSql)) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1 , params.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()){
                while (resultSet.next()) {
                    action.accept(mapRow(resultSet, type));
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Failed to execute SQL Querry: " + compiledSql, exception);
        }
    }



    /**
     * Executes the SQL query using the provided connection and maps the result set to a list of objects of the specified type.
     * The target type can be a record or a class with a no-argument constructor and
     * @param <T> the type of the objects to map the result set to
     * @param connection the database connection to use for executing the query
     * @param type the class of the objects to map the result set to
     * @return a list of objects of the specified type mapped from the result set
     * @throws NullPointerException if the provided connection or type is null
     */
    public <T> List<T> toList(Connection connection, Class<T> type) {
        Objects.requireNonNull(connection, "Connection cannot be null");
        Objects.requireNonNull(type, "Target type cannot be null");

        String compiledSql = toSql();
        List<Object> params = getParameters();

        try (PreparedStatement stmt = connection.prepareStatement(compiledSql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                List<T> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs, type));
                }
                return results;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to execute SQL query: " + compiledSql, e);
        }  
    }

    /**
     * Maps a single row of the result set to an object of the specified type.
     * @param <T> the type of the object to map the row to
     * @param type the class of the object to map the row to
     * @return an object of the specified type mapped from the current row of the result set
     * @throws RuntimeException if an error occurs during mapping
     */
    public <T> List<T> toList(Class<T> type) {
        try (Connection connection = SQL.openConnection()) {
            return toList(connection, type);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open database connection", e);
        }
    }

    /**
     * Returns the first row of the result set mapped to an object of the specified type.
     * @param <T> the type of the object to map the row to
     * @param connection the database connection to use for executing the query
     * @param type the class of the object to map the row to
     * @return an Optional containing the first object of the specified type mapped from the result set, or empty if no rows are found
     * @throws NullPointerException if the provided connection or type is null
     */
    public <T> Optional<T> first(Connection connection, Class<T> type) {
        List<T> results = toList(connection, type);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Returns the first row of the result set mapped to an object of the specified type.
     * @param <T> the type of the object to map the row to
     * @param type the class of the object to map the row to
     * @return an Optional containing the first object of the specified type mapped from the result set, or empty if no rows are found
     * @throws NullPointerException if the provided type is null
     */
    public <T> Optional<T> first(Class<T> type) {
        List<T> results = toList(type);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Maps a single row of the result set to an object of the specified type.
     * @param <T> the type of the object to map the row to
     * @param rs the result set containing the row to map
     * @param type the class of the object to map the row to
     * @return an object of the specified type mapped from the current row of the result set
     * @throws SQLException if an error occurs during mapping
     */
    private <T> T mapRow(ResultSet rs, Class<T> type) throws SQLException {
        if (isScalarType(type)) {
            Object value = rs.getObject(1);
            @SuppressWarnings("unchecked")
            T castedValue = (T) convertValue(value, type);
            return castedValue;
        }


        try {
            ResultSetMetaData meta = rs.getMetaData();
            Map<String, Object> row = new HashMap<>();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                String colName = meta.getColumnLabel(i).replace("_", "").toLowerCase();
                row.put(colName, rs.getObject(i));
            }

            if (type.isRecord()) {
                RecordComponent[] components = type.getRecordComponents();
                Class<?>[] paramTypes = new Class<?>[components.length];
                Object[] args = new Object[components.length];

                for (int i = 0; i < components.length; i++) {
                    paramTypes[i] = components[i].getType();
                    String key = components[i].getName().toLowerCase();
                    args[i] = convertValue(row.get(key), paramTypes[i]);
                }
                Constructor<T> ctor = type.getDeclaredConstructor(paramTypes);
                ctor.setAccessible(true);
                return ctor.newInstance(args);
            }

            Constructor<T> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            T instance = ctor.newInstance();
            for (Field field : type.getDeclaredFields()) {
                String key = field.getName().toLowerCase();
                if (row.containsKey(key)) {
                    field.setAccessible(true);
                    field.set(instance, convertValue(row.get(key), field.getType()));
                }
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to map ResultSet row to " + type.getName(), e);
        }
    }

    /**
     * Converts the given value to the specified target type, if possible.
     * @param val the value to convert
     * @param targetType the target type to convert the value to
     * @return the converted value, or the original value if conversion is not possible
     */
    private Object convertValue(Object val, Class<?> targetType) {
        if (val == null) return null;
        if (targetType.isInstance(val)) return val;
        if (val instanceof Number num) {
            if (targetType == int.class || targetType == Integer.class) return num.intValue();
            if (targetType == long.class || targetType == Long.class) return num.longValue();
            if (targetType == double.class || targetType == Double.class) return num.doubleValue();
            if (targetType == float.class || targetType == Float.class) return num.floatValue();
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            if (val instanceof Number num) return num.intValue() != 0;
        }
        return val;
    }


    private boolean isScalarType(Class<?> type) {
    return type == String.class
        || type.isPrimitive()
        || Number.class.isAssignableFrom(type)
        || type == Boolean.class
        || type == Character.class
        || java.time.temporal.Temporal.class.isAssignableFrom(type)
        || java.util.Date.class.isAssignableFrom(type)
        || type == java.util.UUID.class;
}
}
