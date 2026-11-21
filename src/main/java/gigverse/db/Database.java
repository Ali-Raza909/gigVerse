package gigverse.db;

import gigverse.bl.exception.RepositoryException;
import gigverse.bl.repository.UnitOfWork;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.function.Supplier;

public final class Database implements UnitOfWork {

    private static Database instance;

    private final String url;
    private final String user;
    private final String password;
    private final ThreadLocal<Connection> bound = new ThreadLocal<>();

    Database(Properties properties) {
        this.url = properties.getProperty("db.url");
        this.user = properties.getProperty("db.user");
        this.password = properties.getProperty("db.password");
    }

    public static synchronized Database init(Properties properties) {
        if (instance == null) {
            instance = new Database(properties);
        }
        return instance;
    }

    public static Database get() {
        if (instance == null) {
            throw new IllegalStateException("Database is not initialized.");
        }
        return instance;
    }

    boolean inTransaction() {
        return bound.get() != null;
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }

    public <T> T withConnection(SqlWork<T> work) {
        Connection tx = bound.get();
        try {
            if (tx != null) {
                return work.apply(tx);
            }
            try (Connection connection = open()) {
                return work.apply(connection);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error: " + e.getMessage(), e);
        }
    }

    @Override
    public <T> T transactional(Supplier<T> work) {
        if (bound.get() != null) {
            return work.get();
        }
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            bound.set(connection);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(connection, e);
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(connection, e);
                throw new RepositoryException("Transaction failed: " + e.getMessage(), e);
            } finally {
                bound.remove();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Transaction failed: " + e.getMessage(), e);
        }
    }

    private void rollbackQuietly(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            original.addSuppressed(e);
        }
    }
}
