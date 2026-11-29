package database;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import util.ConfigLoader;
import util.ValidationUtils;

/** Reusable JDBC connection factory. Credentials come only from db.properties. */
public final class DatabaseConnection {
    private static boolean driverLoaded;

    private DatabaseConnection() {
    }

    public static synchronized Connection getConnection() throws SQLException {
        try {
            loadDriver();
            String url = ConfigLoader.getRequired("db.url");
            String username = ConfigLoader.getRequired("db.username");
            String password = ConfigLoader.getRequired("db.password");
            return DriverManager.getConnection(url, username, password);
        } catch (IOException e) {
            SQLException exception = new SQLException(e.getMessage());
            exception.initCause(e);
            throw exception;
        }
    }

    public static int getAverageServiceMinutes() throws SQLException {
        try {
            return ValidationUtils.requirePositiveMinutes(
                    ConfigLoader.getInt("average.service.minutes", 5));
        } catch (IOException e) {
            SQLException exception = new SQLException(e.getMessage());
            exception.initCause(e);
            throw exception;
        }
    }

    private static void loadDriver() throws SQLException {
        if (driverLoaded) {
            return;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            driverLoaded = true;
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Connector/J driver was not found on the classpath.");
        }
    }
}
