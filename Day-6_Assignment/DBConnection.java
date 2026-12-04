import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/bankdb";
    private static final String USER = "root";
    private static final String PASS = "root";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public static void printSQLException(SQLException e) {
        System.out.println("[SQL ERROR]");
        System.out.println("  Error Code : " + e.getErrorCode());
        System.out.println("  SQL State  : " + e.getSQLState());
        System.out.println("  Message    : " + e.getMessage());
    }
}