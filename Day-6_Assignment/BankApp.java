import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
1
public class BankApp {

    private static final Scanner sc = new Scanner(System.in);
    private static final AccountDAO accountDAO = new AccountDAO();
    private static final TransactionDAO txnDAO = new TransactionDAO();

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n===== Bank Account Management System =====");
            System.out.println("1. Create New Account");
            System.out.println("2. Deposit Money");
            System.out.println("3. Withdraw Money");
            System.out.println("4. Fund Transfer");
            System.out.println("5. View Account Details");
            System.out.println("6. View All Accounts");
            System.out.println("7. Mini Statement");
            System.out.println("8. Batch Create Accounts");
            System.out.println("9. Update Balance (Updatable ResultSet)");
            System.out.println("10. Exit");
            System.out.println("==========================================");

            int choice = readInt("Enter choice: ");

            switch (choice) {
                case 1 -> handleCreateAccount();
                case 2 -> handleDeposit();
                case 3 -> handleWithdraw();
                case 4 -> handleFundTransfer();
                case 5 -> accountDAO.viewAccount(readInt("Enter Account ID: "));
                case 6 -> accountDAO.viewAllAccounts();
                case 7 -> txnDAO.printMiniStatement(readInt("Enter Account ID: "));
                case 8 -> handleBatchCreate();
                case 9 -> handleUpdatableResultSet();
                case 10 -> {
                    System.out.println("Thank you for using Bank Account Management System.");
                    sc.close();
                    return;
                }
                default -> System.out.println("[ERROR] Invalid choice. Select 1-10.");
            }
        }
    }

    private static void handleCreateAccount() {
        String name = readNonEmpty("Account Holder Name: ");
        String email = readValidEmail("Email: ");
        BigDecimal balance = readNonNegativeAmount("Initial Deposit: ");
        String type = readAccountType();
        Date today = Date.valueOf(LocalDate.now());

        accountDAO.createAccount(new Account(name, email, balance, type, today));
    }

    private static void handleDeposit() {
        int id = readInt("Enter Account ID: ");
        BigDecimal amount = readPositiveAmount("Enter Deposit Amount: ");
        accountDAO.deposit(id, amount);
    }

    private static void handleWithdraw() {
        int id = readInt("Enter Account ID: ");
        BigDecimal amount = readPositiveAmount("Enter Withdrawal Amount: ");
        try {
            accountDAO.withdraw(id, amount);
        } catch (AccountDAO.InsufficientBalanceException e) {
            System.out.println("[BUSINESS ERROR] " + e.getMessage());
        }
    }

    private static void handleFundTransfer() {
        int fromId = readInt("From Account ID: ");
        int toId = readInt("To Account ID: ");
        BigDecimal amount = readPositiveAmount("Transfer Amount: ");
        try {
            accountDAO.transferFunds(fromId, toId, amount);
        } catch (AccountDAO.InsufficientBalanceException e) {
            System.out.println("[BUSINESS ERROR] " + e.getMessage());
        }
    }

    private static void handleBatchCreate() {
        int count = readInt("How many accounts to create in batch? ");
        if (count <= 0) {
            System.out.println("[ERROR] Count must be greater than 0.");
            return;
        }
        List<Account> list = new ArrayList<>();
        Date today = Date.valueOf(LocalDate.now());

        for (int i = 1; i <= count; i++) {
            System.out.println("\n--- Account " + i + " of " + count + " ---");
            String name = readNonEmpty("Holder Name: ");
            String email = readValidEmail("Email: ");
            BigDecimal balance = readNonNegativeAmount("Initial Balance: ");
            String type = readAccountType();
            list.add(new Account(name, email, balance, type, today));
        }
        accountDAO.batchCreateAccounts(list);
    }

    private static void handleUpdatableResultSet() {
        int id = readInt("Enter Account ID: ");
        BigDecimal newBal = readNonNegativeAmount("Enter New Balance: ");
        accountDAO.updateBalanceViaResultSet(id, newBal);
    }

    // ---------------- INPUT VALIDATION HELPERS ----------------

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Enter a valid integer.");
            }
        }
    }

    private static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("[ERROR] Field cannot be empty.");
        }
    }

    private static String readValidEmail(String prompt) {
        while (true) {
            System.out.print(prompt);
            String email = sc.nextLine().trim();
            if (email.contains("@") && email.contains(".") && email.indexOf('@') < email.lastIndexOf('.')) {
                return email;
            }
            System.out.println("[ERROR] Invalid email format.");
        }
    }

    private static String readAccountType() {
        while (true) {
            System.out.print("Account Type (Savings / Current): ");
            String type = sc.nextLine().trim();
            if (type.equalsIgnoreCase("Savings")) return "Savings";
            if (type.equalsIgnoreCase("Current")) return "Current";
            System.out.println("[ERROR] Enter either 'Savings' or 'Current'.");
        }
    }

    private static BigDecimal readPositiveAmount(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                BigDecimal amt = new BigDecimal(sc.nextLine().trim());
                if (amt.compareTo(BigDecimal.ZERO) > 0) return amt;
                System.out.println("[ERROR] Amount must be greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Enter a valid decimal amount.");
            }
        }
    }

    private static BigDecimal readNonNegativeAmount(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                BigDecimal amt = new BigDecimal(sc.nextLine().trim());
                if (amt.compareTo(BigDecimal.ZERO) >= 0) return amt;
                System.out.println("[ERROR] Amount cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Enter a valid decimal amount.");
            }
        }
    }
}