import java.sql.*;
import java.util.Scanner;

public class StudentManagementSystem {

    
    private static final String DB_URL = "jdbc:mysql://localhost:3306/studentdb";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("==========================================");
        System.out.println("   STUDENT MANAGEMENT SYSTEM (JDBC)");
        System.out.println("==========================================");

        while (true) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> addStudent();
                case 2 -> viewAllStudents();
                case 3 -> searchStudent();
                case 4 -> updateStudent();
                case 5 -> deleteStudent();
                case 6 -> displayTableMetadata();
                case 7 -> {
                    System.out.println("\nExiting Student Management System. Goodbye!");
                    sc.close();
                    return;
                }
                default -> System.out.println("[ERROR] Invalid choice. Please select between 1 and 7.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n---------------- MENU ----------------");
        System.out.println("1. Add New Student");
        System.out.println("2. View All Students");
        System.out.println("3. Search Student by ID or Name");
        System.out.println("4. Update Student Details");
        System.out.println("5. Delete Student");
        System.out.println("6. Display Table Metadata");
        System.out.println("7. Exit");
        System.out.println("--------------------------------------");
    }

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // 1. Add New Student
    private static void addStudent() {
        System.out.println("\n--- Add New Student ---");

        String name = readNonEmptyString("Enter Name: ");
        String email = readValidEmail("Enter Email: ");
        int age = readValidAge("Enter Age: ");
        String course = readNonEmptyString("Enter Course: ");
        double marks = readValidMarks("Enter Marks (0-100): ");

        String sql = "INSERT INTO students (name, email, age, course, marks) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setInt(3, age);
            pstmt.setString(4, course);
            pstmt.setDouble(5, marks);

            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("[SUCCESS] Student added successfully.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("[ERROR] A student with this email already exists.");
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to add student: " + e.getMessage());
        }
    }

    
    private static void viewAllStudents() {
        System.out.println("\n--- All Students ---");
        String sql = "SELECT * FROM students";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            printResultSetTable(rs);

        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to fetch students: " + e.getMessage());
        }
    }

    
    private static void searchStudent() {
        System.out.println("\n--- Search Student ---");
        System.out.println("1. Search by ID");
        System.out.println("2. Search by Name");
        int option = readInt("Choose search type: ");

        if (option == 1) {
            int id = readInt("Enter Student ID: ");
            String sql = "SELECT * FROM students WHERE id = ?";

            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setInt(1, id);
                try (ResultSet rs = pstmt.executeQuery()) {
                    printResultSetTable(rs);
                }
            } catch (SQLException e) {
                System.out.println("[ERROR] Search failed: " + e.getMessage());
            }

        } else if (option == 2) {
            String name = readNonEmptyString("Enter Name (or partial name): ");
            String sql = "SELECT * FROM students WHERE name LIKE ?";

            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, "%" + name + "%");
                try (ResultSet rs = pstmt.executeQuery()) {
                    printResultSetTable(rs);
                }
            } catch (SQLException e) {
                System.out.println("[ERROR] Search failed: " + e.getMessage());
            }

        } else {
            System.out.println("[ERROR] Invalid search option.");
        }
    }

    
    private static void updateStudent() {
        System.out.println("\n--- Update Student Details ---");
        int id = readInt("Enter Student ID to update: ");

        String course = readNonEmptyString("Enter New Course: ");
        double marks = readValidMarks("Enter New Marks (0-100): ");
        int age = readValidAge("Enter New Age: ");

        String sql = "UPDATE students SET course = ?, marks = ?, age = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, course);
            pstmt.setDouble(2, marks);
            pstmt.setInt(3, age);
            pstmt.setInt(4, id);

            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("[SUCCESS] Student ID " + id + " updated successfully.");
            } else {
                System.out.println("[INFO] No student found with ID " + id + ".");
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Update failed: " + e.getMessage());
        }
    }

    
    private static void deleteStudent() {
        System.out.println("\n--- Delete Student ---");
        int id = readInt("Enter Student ID to delete: ");

        String sql = "DELETE FROM students WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("[SUCCESS] Student ID " + id + " deleted successfully.");
            } else {
                System.out.println("[INFO] No student found with ID " + id + ".");
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Delete failed: " + e.getMessage());
        }
    }

    
    private static void displayTableMetadata() {
        System.out.println("\n--- Table Metadata (students) ---");
        String sql = "SELECT * FROM students LIMIT 1";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();

            System.out.println("Table Name   : " + meta.getTableName(1));
            System.out.println("Column Count : " + colCount);
            System.out.println("-------------------------------------------------------------------");
            System.out.printf("%-5s %-15s %-15s %-12s %-10s%n",
                    "No.", "Column Name", "Data Type", "Max Size", "Nullable");
            System.out.println("-------------------------------------------------------------------");

            for (int i = 1; i <= colCount; i++) {
                String nullable = (meta.isNullable(i) == ResultSetMetaData.columnNoNulls) ? "NO" : "YES";
                System.out.printf("%-5d %-15s %-15s %-12d %-10s%n",
                        i,
                        meta.getColumnName(i),
                        meta.getColumnTypeName(i),
                        meta.getColumnDisplaySize(i),
                        nullable);
            }
            System.out.println("-------------------------------------------------------------------");

        } catch (SQLException e) {
            System.out.println("[ERROR] Could not retrieve metadata: " + e.getMessage());
        }
    }

   
    private static void printResultSetTable(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int colCount = meta.getColumnCount();

        // Build dynamic header
        StringBuilder divider = new StringBuilder();
        for (int i = 1; i <= colCount; i++) {
            divider.append("--------------------");
        }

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
            System.out.println("No records found.");
        }
        System.out.println(divider);
    }

   

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a valid integer.");
            }
        }
    }

    private static String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("[ERROR] Input cannot be empty.");
        }
    }

    private static String readValidEmail(String prompt) {
        while (true) {
            System.out.print(prompt);
            String email = sc.nextLine().trim();
            if (email.contains("@") && email.contains(".") && email.indexOf('@') < email.lastIndexOf('.')) {
                return email;
            }
            System.out.println("[ERROR] Invalid email format. Example: student@example.com");
        }
    }

    private static int readValidAge(String prompt) {
        while (true) {
            int age = readInt(prompt);
            if (age > 0 && age <= 120) {
                return age;
            }
            System.out.println("[ERROR] Age must be between 1 and 120.");
        }
    }

    private static double readValidMarks(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double marks = Double.parseDouble(sc.nextLine().trim());
                if (marks >= 0 && marks <= 100) {
                    return marks;
                }
                System.out.println("[ERROR] Marks must be between 0 and 100.");
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a valid number.");
            }
        }
    }
}