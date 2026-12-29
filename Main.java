import java.math.BigDecimal;
import java.sql.*;
import java.util.InputMismatchException;
import java.util.Scanner;

public class Main {
    static final String URL = "jdbc:mysql://localhost:3306/banking_db";
    static final String USER = "root";
    static final String PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "your_password");

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        try (Connection con = DriverManager.getConnection(URL, USER, PASSWORD)) {
            while (true) {
                System.out.println("\n--- Banking Management System ---");
                System.out.println("1. Create Account\n2. Deposit\n3. Withdraw\n4. Balance Enquiry\n5. Exit");
                System.out.print("Enter your choice: ");

                try {
                    int choice = sc.nextInt();
                    switch (choice) {
                        case 1 -> createAccount(con, sc);
                        case 2 -> deposit(con, sc);
                        case 3 -> withdraw(con, sc);
                        case 4 -> balanceEnquiry(con, sc);
                        case 5 -> { System.out.println("Thank You!"); return; }
                        default -> System.out.println("Invalid Choice!");
                    }
                } catch (InputMismatchException e) {
                    System.out.println("Invalid input. Please enter numbers only.");
                    sc.nextLine(); // clear bad input
                } catch (SQLIntegrityConstraintViolationException e) {
                    System.out.println("Account number already exists!");
                } catch (SQLException e) {
                    System.out.println("Database error: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            System.out.println("Could not connect to database: " + e.getMessage());
        }
    }

    static BigDecimal readPositiveAmount(Scanner sc, String prompt) {
        System.out.print(prompt);
        BigDecimal amt = sc.nextBigDecimal();
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InputMismatchException();
        }
        return amt;
    }

    static void createAccount(Connection con, Scanner sc) throws SQLException {
        System.out.print("Enter Account Number: ");
        int accNo = sc.nextInt();
        sc.nextLine();
        System.out.print("Enter Name: ");
        String name = sc.nextLine().trim();
        System.out.print("Enter Initial Balance: ");
        BigDecimal balance = sc.nextBigDecimal();
        if (balance.signum() < 0) { System.out.println("Balance cannot be negative!"); return; }

        String sql = "INSERT INTO accounts (account_number, name, balance) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accNo);
            ps.setString(2, name);
            ps.setBigDecimal(3, balance);
            ps.executeUpdate();
            System.out.println("Account Created Successfully!");
        }
    }

    static void deposit(Connection con, Scanner sc) throws SQLException {
        System.out.print("Enter Account Number: ");
        int acc = sc.nextInt();
        BigDecimal amt = readPositiveAmount(sc, "Enter Deposit Amount: ");

        String sql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, amt);
            ps.setInt(2, acc);
            System.out.println(ps.executeUpdate() > 0 ? "Deposit Successful!" : "Account Not Found!");
        }
    }

    static void withdraw(Connection con, Scanner sc) throws SQLException {
        System.out.print("Enter Account Number: ");
        int acc = sc.nextInt();
        BigDecimal amt = readPositiveAmount(sc, "Enter Withdrawal Amount: ");

        String sql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ? AND balance >= ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, amt);
            ps.setInt(2, acc);
            ps.setBigDecimal(3, amt);
            System.out.println(ps.executeUpdate() > 0 ? "Withdrawal Successful!" : "Insufficient Balance or Account Not Found!");
        }
    }

    static void balanceEnquiry(Connection con, Scanner sc) throws SQLException {
        System.out.print("Enter Account Number: ");
        int acc = sc.nextInt();

        String sql = "SELECT name, balance FROM accounts WHERE account_number = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, acc);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Name: " + rs.getString("name"));
                    System.out.println("Balance: " + rs.getBigDecimal("balance"));
                } else {
                    System.out.println("Account Not Found!");
                }
            }
        }
    }
}