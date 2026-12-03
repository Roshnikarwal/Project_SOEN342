package data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Mapper base class. An Identity Map keeps one object in memory
 * for each database row, so the same row is never loaded twice.
 */
public abstract class AbstractMapper<T> {

    @FunctionalInterface
    protected interface RowMapper<R> {
        R map(ResultSet resultSet) throws SQLException;
    }

    // ISO-8601 text keeps fractions of a second, and still sorts correctly
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    protected final Map<Long, T> identityMap = new HashMap<>();

    // ---- operations of the mapper ----

    /** Returns the object from the identity map, or loads it from the database. */
    public T find(Connection connection, Long id) throws SQLException {

        T cached = identityMap.get(id);

        if (cached != null) {
            return cached;
        }

        T loaded = load(connection, id);

        if (loaded != null) {
            identityMap.put(id, loaded);
        }

        return loaded;
    }

    public boolean isKnown(Long id) {
        return identityMap.containsKey(id);
    }

    /** Inserts the object, or updates it when its row already exists. */
    public abstract void save(Connection connection, T object)
            throws SQLException;

    protected abstract T load(Connection connection, Long id)
            throws SQLException;

    protected abstract String allIdsSql();

    public List<T> findAll(Connection connection) throws SQLException {

        List<Long> ids = queryList(
                connection, allIdsSql(), rs -> rs.getLong(1));

        List<T> all = new ArrayList<>();

        for (Long id : ids) {
            all.add(find(connection, id));
        }

        return all;
    }

    // ---- JDBC helpers ----

    protected static String text(LocalDateTime time) {
        return time.format(TIMESTAMP);
    }

    protected static LocalDateTime time(String text) {
        return LocalDateTime.parse(text, TIMESTAMP);
    }

    protected static Long nullableLong(ResultSet rs, int column)
            throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static void bind(PreparedStatement ps, Object[] params)
            throws SQLException {

        for (int i = 0; i < params.length; i++) {

            Object value = params[i];
            int index = i + 1;

            if (value == null) {
                ps.setNull(index, Types.VARCHAR);
            } else if (value instanceof Long) {
                ps.setLong(index, (Long) value);
            } else if (value instanceof Integer) {
                ps.setInt(index, (Integer) value);
            } else if (value instanceof Boolean) {
                ps.setInt(index, ((Boolean) value) ? 1 : 0);
            } else {
                ps.setString(index, value.toString());
            }
        }
    }

    protected static int execute(
            Connection connection, String sql, Object... params)
            throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    protected static <R> List<R> queryList(
            Connection connection, String sql,
            RowMapper<R> mapper, Object... params) throws SQLException {

        List<R> rows = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
            }
        }

        return rows;
    }

    protected static <R> R queryOne(
            Connection connection, String sql,
            RowMapper<R> mapper, Object... params) throws SQLException {

        List<R> rows = queryList(connection, sql, mapper, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Returns the id of the specialty with this name, creating it when needed. */
    protected static Long specialtyId(Connection connection, String name)
            throws SQLException {

        execute(connection,
                "INSERT OR IGNORE INTO specialty(name) VALUES (?)", name);

        return queryOne(connection,
                "SELECT specialty_id FROM specialty WHERE name = ?",
                rs -> rs.getLong(1), name);
    }
}
