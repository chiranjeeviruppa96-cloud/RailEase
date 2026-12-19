import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private static final String DATABASE_URL = "jdbc:sqlite:data/railease.db";

    private DatabaseManager() {
        // Prevent object creation.
    }

    public static Connection getConnection() throws SQLException {

        File dataDirectory = new File("data");

        if (!dataDirectory.exists() && !dataDirectory.mkdirs()) {
            throw new SQLException("Could not create the database directory.");
        }

        Connection connection = DriverManager.getConnection(DATABASE_URL);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public static void testConnection() {

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement();
             var resultSet = statement.executeQuery("PRAGMA foreign_keys")) {

            System.out.println("SQLite database connected successfully!");
            System.out.println("Database location: data/railease.db");

            if (resultSet.next()) {
                System.out.println(
                    "Foreign-key enforcement: "
                    + (resultSet.getInt(1) == 1 ? "ON" : "OFF")
                );
            }

        } catch (SQLException e) {
            System.err.println("SQLite connection failed!");
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        testConnection();
    }
}