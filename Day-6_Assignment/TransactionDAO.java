import java.math.BigDecimal;
import java.sql.*;

public class TransactionDAO {

    // Log a transaction using the caller's Connection (for atomic transactions)
    public void logTransaction(Connection conn, int accountId, String txnType, BigDecimal amount, String description)
            throws SQLException {
        String sql = "INSERT INTO transactions (account_id, txn_type, amount, description) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, accountId);
            pstmt.setString(2, txnType);
            pstmt.setBigDecimal(3, amount);
            pstmt.setString(4, description);
            pstmt.executeUpdate();
        }
    }

    // Mini Statement: Show last 5 transactions of an account
    public void printMiniStatement(int accountId) {
        String sql = "SELECT txn_id, txn_type, amount, txn_date, description " +
                     "FROM transactions WHERE account_id = ? ORDER BY txn_date DESC, txn_id DESC LIMIT 5";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, accountId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n--- Mini Statement (Last 5 Transactions for Account ID: " + accountId + ") ---");
                System.out.println("--------------------------------------------------------------------------------");
                System.out.printf("%-8s %-10s %-14s %-22s %-25s%n",
                        "TXN_ID", "TYPE", "AMOUNT", "DATE", "DESCRIPTION");
                System.out.println("--------------------------------------------------------------------------------");

                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.printf("%-8d %-10s %-14.2f %-22s %-25s%n",
                            rs.getInt("txn_id"),
                            rs.getString("txn_type"),
                            rs.getBigDecimal("amount"),
                            rs.getTimestamp("txn_date"),
                            rs.getString("description"));
                }
                if (!found) {
                    System.out.println("No transactions found for this account.");
                }
                System.out.println("--------------------------------------------------------------------------------");
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }
}