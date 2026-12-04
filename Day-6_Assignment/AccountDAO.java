import java.math.BigDecimal;
import java.sql.*;
import java.util.List;

public class AccountDAO {

    // Custom business exception for insufficient balance
    public static class InsufficientBalanceException extends Exception {
        public InsufficientBalanceException(String message) {
            super(message);
        }
    }

    private final TransactionDAO txnDAO = new TransactionDAO();

    // 1. Create New Account
    public void createAccount(Account acc) {
        String sql = "INSERT INTO accounts (account_holder, email, balance, account_type, created_date) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, acc.getAccountHolder());
            pstmt.setString(2, acc.getEmail());
            pstmt.setBigDecimal(3, acc.getBalance());
            pstmt.setString(4, acc.getAccountType());
            pstmt.setDate(5, acc.getCreatedDate());

            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        System.out.println("[SUCCESS] Account created! Account ID: " + keys.getInt(1));
                    }
                }
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 2. Deposit Money (Transactional)
    public void deposit(int accountId, BigDecimal amount) {
        String updateSql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setBigDecimal(1, amount);
                pstmt.setInt(2, accountId);

                int rows = pstmt.executeUpdate();
                if (rows == 0) {
                    conn.rollback();
                    System.out.println("[ERROR] Account ID " + accountId + " not found.");
                    return;
                }

                txnDAO.logTransaction(conn, accountId, "CREDIT", amount, "Cash Deposit");
                conn.commit();
                System.out.println("[SUCCESS] Deposited " + amount + " to Account ID " + accountId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 3. Withdraw Money (Transactional + Balance Check)
    public void withdraw(int accountId, BigDecimal amount) throws InsufficientBalanceException {
        String checkSql = "SELECT balance FROM accounts WHERE account_id = ?";
        String updateSql = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal currentBalance = getBalance(conn, checkSql, accountId);
                if (currentBalance == null) {
                    conn.rollback();
                    System.out.println("[ERROR] Account ID " + accountId + " not found.");
                    return;
                }
                if (currentBalance.compareTo(amount) < 0) {
                    conn.rollback();
                    throw new InsufficientBalanceException(
                            "Insufficient balance! Available: " + currentBalance + ", Requested: " + amount);
                }

                try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                    pstmt.setBigDecimal(1, amount);
                    pstmt.setInt(2, accountId);
                    pstmt.executeUpdate();
                }

                txnDAO.logTransaction(conn, accountId, "DEBIT", amount, "Cash Withdrawal");
                conn.commit();
                System.out.println("[SUCCESS] Withdrew " + amount + " from Account ID " + accountId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 4. Atomic Fund Transfer (commit / rollback)
    public void transferFunds(int fromAccId, int toAccId, BigDecimal amount) throws InsufficientBalanceException {
        if (fromAccId == toAccId) {
            System.out.println("[ERROR] Source and destination accounts cannot be the same.");
            return;
        }

        String checkSql = "SELECT balance FROM accounts WHERE account_id = ?";
        String debitSql = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
        String creditSql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal senderBalance = getBalance(conn, checkSql, fromAccId);
                if (senderBalance == null) {
                    conn.rollback();
                    System.out.println("[ERROR] Sender Account ID " + fromAccId + " not found.");
                    return;
                }
                if (getBalance(conn, checkSql, toAccId) == null) {
                    conn.rollback();
                    System.out.println("[ERROR] Receiver Account ID " + toAccId + " not found.");
                    return;
                }
                if (senderBalance.compareTo(amount) < 0) {
                    conn.rollback();
                    throw new InsufficientBalanceException(
                            "Transfer failed! Available balance: " + senderBalance + ", Required: " + amount);
                }

                // Debit sender
                try (PreparedStatement debitStmt = conn.prepareStatement(debitSql)) {
                    debitStmt.setBigDecimal(1, amount);
                    debitStmt.setInt(2, fromAccId);
                    debitStmt.executeUpdate();
                }

                // Credit receiver
                try (PreparedStatement creditStmt = conn.prepareStatement(creditSql)) {
                    creditStmt.setBigDecimal(1, amount);
                    creditStmt.setInt(2, toAccId);
                    creditStmt.executeUpdate();
                }

                // Log both transactions
                txnDAO.logTransaction(conn, fromAccId, "DEBIT", amount, "Transfer to Acc #" + toAccId);
                txnDAO.logTransaction(conn, toAccId, "CREDIT", amount, "Transfer from Acc #" + fromAccId);

                conn.commit();
                System.out.println("[SUCCESS] Transferred " + amount + " from Account " + fromAccId + " to Account " + toAccId);
            } catch (SQLException e) {
                conn.rollback();
                System.out.println("[ROLLBACK] Transaction rolled back due to an error.");
                throw e;
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 5. View Single Account Details
    public void viewAccount(int accountId) {
        String sql = "SELECT * FROM accounts WHERE account_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, accountId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("\n--- Account Details ---");
                    System.out.println("Account ID   : " + rs.getInt("account_id"));
                    System.out.println("Holder Name  : " + rs.getString("account_holder"));
                    System.out.println("Email        : " + rs.getString("email"));
                    System.out.println("Balance      : " + rs.getBigDecimal("balance"));
                    System.out.println("Account Type : " + rs.getString("account_type"));
                    System.out.println("Created Date : " + rs.getDate("created_date"));
                } else {
                    System.out.println("[INFO] No account found with ID " + accountId);
                }
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 6. View All Accounts (ResultSet + ResultSetMetaData)
    public void viewAllAccounts() {
        String sql = "SELECT * FROM accounts";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();

            StringBuilder divider = new StringBuilder();
            for (int i = 1; i <= colCount; i++) divider.append("--------------------");

            System.out.println("\n--- All Accounts ---");
            System.out.println(divider);
            for (int i = 1; i <= colCount; i++) {
                System.out.printf("%-20s", meta.getColumnLabel(i).toUpperCase());
            }
            System.out.println();
            System.out.println(divider);

            boolean hasRows = false;
            while (rs.next()) {
                hasRows = true;
                for (int i = 1; i <= colCount; i++) {
                    Object val = rs.getObject(i);
                    System.out.printf("%-20s", val != null ? val.toString() : "NULL");
                }
                System.out.println();
            }
            if (!hasRows) {
                System.out.println("No accounts found.");
            }
            System.out.println(divider);

        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 8. Batch Account Creation
    public void batchCreateAccounts(List<Account> accounts) {
        String sql = "INSERT INTO accounts (account_holder, email, balance, account_type, created_date) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                for (Account acc : accounts) {
                    pstmt.setString(1, acc.getAccountHolder());
                    pstmt.setString(2, acc.getEmail());
                    pstmt.setBigDecimal(3, acc.getBalance());
                    pstmt.setString(4, acc.getAccountType());
                    pstmt.setDate(5, acc.getCreatedDate());
                    pstmt.addBatch();
                }

                int[] results = pstmt.executeBatch();
                conn.commit();
                System.out.println("[SUCCESS] Batch insert completed. Accounts created: " + results.length);
            } catch (SQLException e) {
                conn.rollback();
                System.out.println("[ROLLBACK] Batch insert failed and was rolled back.");
                throw e;
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    // 9. Bonus: Update Balance via Updatable ResultSet
    public void updateBalanceViaResultSet(int accountId, BigDecimal newBalance) {
        String sql = "SELECT account_id, balance FROM accounts WHERE account_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     sql, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE)) {

            pstmt.setInt(1, accountId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    BigDecimal oldBalance = rs.getBigDecimal("balance");
                    rs.updateBigDecimal("balance", newBalance);
                    rs.updateRow();
                    System.out.println("[SUCCESS] Balance updated via Updatable ResultSet: "
                            + oldBalance + " -> " + newBalance);
                } else {
                    System.out.println("[INFO] No account found with ID " + accountId);
                }
            }
        } catch (SQLException e) {
            DBConnection.printSQLException(e);
        }
    }

    private BigDecimal getBalance(Connection conn, String sql, int accountId) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, accountId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("balance") : null;
            }
        }
    }
}