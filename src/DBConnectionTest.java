import java.sql.Connection;
import java.sql.SQLException;

import database.DatabaseConnection;

/**
 * Original JDBC connectivity test, preserved as a working smoke test.
 * Credentials are now loaded from db.properties instead of source code.
 */
public class DBConnectionTest {
    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (connection != null && !connection.isClosed()) {
                System.out.println("MySQL Connected Successfully!");
            }
        } catch (SQLException e) {
            System.out.println("Connection Failed!");
            e.printStackTrace();
        }
    }
}
