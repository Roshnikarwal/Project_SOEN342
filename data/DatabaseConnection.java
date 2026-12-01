package data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens the SQLite database, creates the tables and runs work in transactions. */
public class DatabaseConnection implements AutoCloseable {

    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final String url;
    private Connection connection;

    /** @param file path of the database file, or ":memory:" */
    public DatabaseConnection(String file) {
        this.url = "jdbc:sqlite:" + file;
    }

    public static DatabaseConnection inMemory() {
        return new DatabaseConnection(":memory:");
    }

    public synchronized Connection getConnection() {
        if (connection == null) {
            try {
                connection = DriverManager.getConnection(url);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("PRAGMA foreign_keys = ON");
                    for (String sql : Schema.STATEMENTS) {
                        statement.execute(sql);
                    }
                }
            } catch (SQLException e) {
                connection = null;
                throw new PersistenceException(
                        "Cannot open the database: " + e.getMessage(), e);
            }
        }
        return connection;
    }

    /** Runs the work in one transaction: commit when it succeeds, rollback when it fails. */
    public synchronized <T> T inTransaction(SqlWork<T> work) {

        Connection c = getConnection();

        try {
            c.setAutoCommit(false);

            try {
                T result = work.run(c);
                c.commit();
                return result;

            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException ignored) {
                    // the original error is reported below
                }
                throw e;

            } finally {
                c.setAutoCommit(true);
            }

        } catch (SQLException e) {
            String message = String.valueOf(e.getMessage());

            if (message.contains("double booked")) {
                throw new IllegalStateException(
                        "A required resource is already booked at that time.");
            }
            if (message.contains("appointment.slot_id")) {
                throw new IllegalStateException(
                        "This appointment slot is already booked.");
            }
            throw new PersistenceException(
                    "Database error: " + message, e);
        }
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // nothing more to do
            }
            connection = null;
        }
    }
}
