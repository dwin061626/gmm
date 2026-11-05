package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.UserDao;
import com.scc.model.ActivityLog;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

public class Admin {

    // Shared Scanner and UserDao passed in from Main
    private final Scanner scanner;
    private final UserDao userDao;
    private final ActivityLogDao logDao = new ActivityLogDao();

    public Admin(Scanner scanner, UserDao userDao) {
        this.scanner = scanner;
        this.userDao = userDao;
    }

    //////////////////////////////////////////////////////////////
    // ADMIN DASHBOARD
    //////////////////////////////////////////////////////////////

    public void display(User admin) {
        boolean loggedIn = true;

        while (loggedIn) {
            System.out.println();
            System.out.println("+----------------------------------------------------------+");
            System.out.println("|                     ADMIN DASHBOARD                      |");
            System.out.println("+----------------------------------------------------------+");
            System.out.printf("| %-56s |%n", "Welcome, " + admin.name());
            System.out.println("+----------------------------------------------------------+");
            System.out.println("| 1. View All Users                                        |");
            System.out.println("| 2. View Pending User Approvals                           |");
            System.out.println("| 3. Approve User Registration                             |");
            System.out.println("| 4. Add New User                                          |");
            System.out.println("| 5. Update User Role / Status                             |");
            System.out.println("| 6. Delete User Account                                   |");
            System.out.println("| 7. View System Audit Logs                                |");
            System.out.println("| 8. Logout                                                |");
            System.out.println("+----------------------------------------------------------+");
            System.out.print("Select: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    viewAllUsers();
                    break;
                case "2":
                    viewPendingUsers();
                    break;
                case "3":
                    approveUser(admin);
                    break;
                case "4":
                    addUser(admin);
                    break;
                case "5":
                    updateUser(admin);
                    break;
                case "6":
                    deleteUser(admin);
                    break;
                case "7":
                    viewAuditLogs(admin);
                    break;
                case "8":
                    loggedIn = false;
                    break;
                default:
                    System.out.println("->Invalid option. Please choose 1-8.");
            }
        }
    }


    // Formatted table for any list of users, with a title above it
    private void displayUserTable(List<User> users, String title) {
        int left = (60 - title.length()) / 2;
        int right = 60 - title.length() - left;
        System.out.println("\n" + "=".repeat(left) + title + "=".repeat(right));

        if (users.isEmpty()) {
            System.out.println(" -> No records found.");
            return;
        }

        System.out.println("+-------+-----------------+--------------+------------+");
        System.out.printf("| %-5s | %-15s | %-12s | %-10s |%n", "ID", "USERNAME", "ROLE", "STATUS");
        System.out.println("+-------+-----------------+--------------+------------+");

        for (User u : users) {
            System.out.printf("| %-5s | %-15s | %-12s | %-10s |%n",
                    u.u_id(), u.name(), u.roles(), u.status());
        }

        System.out.println("+-------+-----------------+--------------+------------+");
    }

    private void viewAllUsers() {
        List<User> users = userDao.getAllUsers();
        displayUserTable(users, "ALL SYSTEM USERS");
    }

    // Shows the pending table and returns the pending list
    private List<User> viewPendingUsers() {
        List<User> pending = userDao.getPendingUsers();
        displayUserTable(pending, "PENDING APPROVALS");
        return pending;
    }



    private void approveUser(User admin) {
        List<User> pending = viewPendingUsers();
        if (pending.isEmpty()) {
            return;
        }

        while (true) {
            int id = readIntInput("\nEnter User ID to Approve (or 0 to cancel): ");

            // 0 cancels
            if (id == 0) {
                System.out.println("->Approval cancelled.");
                return;
            }

            // The ID must be in the pending list
            boolean inPending = false;
            for (User u : pending) {
                if (u.u_id() == id) {
                    inPending = true;
                }
            }
            if (!inPending) {
                System.out.println("->User ID " + id + " is not in the pending list. Try again or enter 0 to cancel.");
                continue;
            }

            // Approve
            if (userDao.approveUser(id)) {
                System.out.println("->USER ID: " + id + " APPROVED SUCCESSFULLY!");
                logDao.logAction(admin.u_id(), "USER_APPROVED",
                        "Admin [" + admin.u_id() + "] approved account for User ID " + id);
            } else {
                System.out.println("->Approval failed.");
            }
            return;
        }
    }



    private void updateUser(User currentAdmin) {
        // Display all users in a table
        List<User> users = userDao.getAllUsers();
        displayUserTable(users, "SELECT USER TO UPDATE");

        if (users.isEmpty()) {
            return;
        }

        // Pick the user (0 cancels)
        int userId = readIntInput("\nEnter selected ID to update (or 0 to cancel): ");

        if (userId == 0) {
            System.out.println(" -> Operation Cancelled.");
            return;
        }

        // Self-edit restriction
        if (userId == currentAdmin.u_id()) {
            System.out.println(" -> [WARNING] Modifying current active Admin is restricted");
            return;
        }

        // New role (keeps asking until valid, 0 cancels)
        String newRole = readValidRole();
        if (newRole == null) {
            System.out.println(" ->Operation Cancelled.");
            return;
        }

        // New status (keeps asking until valid, 0 cancels)
        String newStatus = readValidStatus();
        if (newStatus == null) {
            System.out.println(" ->Operation Cancelled.");
            return;
        }

        // Save (only the role and status change). The DAO prints the result message.
        if (userDao.updateUserAndStatus(userId, newRole, newStatus)) {
            logDao.logAction(currentAdmin.u_id(), "USER_UPDATED",
                    "Admin [" + currentAdmin.u_id() + "] changed role of User " + userId
                            + " to " + newRole + " (" + newStatus + ")");
        }
    }



    // Keeps asking until a whole number is typed (letters never crash the program)
    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("-> [ERROR] Please enter a valid numeric ID.");
            }
        }
    }

    // Keeps asking until a valid role is chosen (1, 2, 3 or the role name). Returns null if 0 is entered to cancel.
    private String readValidRole() {
        while (true) {
            System.out.print("Enter Role [1] FRONT DESK [2] ADMIN [3] CUSTOMER [0 to cancel]: ");
            String role = scanner.nextLine().trim().toUpperCase();

            if (role.equals("0") || role.equals("CANCEL")) {
                return null;
            }
            if (role.equals("1") || role.equals("FRONT DESK")) {
                return "FRONT DESK";
            }
            if (role.equals("2") || role.equals("ADMIN")) {
                return "ADMIN";
            }
            if (role.equals("3") || role.equals("CUSTOMER")) {
                return "CUSTOMER";
            }
            System.out.println("-> [ERROR] Invalid role. Must be 1 (FRONT DESK), 2 (ADMIN) or 3 (CUSTOMER).");
        }
    }

    // Keeps asking until a valid status is typed. Returns null if 0 is entered to cancel.
    private String readValidStatus() {
        while (true) {
            System.out.print("Enter Status (APPROVED / PENDING) [0 to cancel]: ");
            String status = scanner.nextLine().trim().toUpperCase();

            if (status.equals("0") || status.equals("CANCEL")) {
                return null;
            }
            if (status.equals("APPROVED") || status.equals("PENDING")) {
                return status;
            }
            System.out.println("-> [ERROR] Invalid status. Must be APPROVED or PENDING.");
        }
    }



    private void addUser(User admin) {
        System.out.println("\n========================ADD NEW USER========================");

        // Ask for the details
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();
        System.out.print("Role [1] FRONT DESK | [2] ADMIN | [3] CUSTOMER: ");
        String roleChoice = scanner.nextLine().trim();

        // Convert the role number to a role name
        String role;
        if (roleChoice.equals("1")) {
            role = "FRONT DESK";
        } else if (roleChoice.equals("2")) {
            role = "ADMIN";
        } else if (roleChoice.equals("3")) {
            role = "CUSTOMER";
        } else {
            System.out.println("->Invalid role.");
            return;
        }

        // No duplicate emails
        if (userDao.emailExists(email, -1)) {
            System.out.println("->Email already exists.");
            return;
        }

        // Save (admin-created accounts need no approval)
        if (userDao.createUser(name, email, password, role, "APPROVED")) {
            System.out.println("->USER ADDED SUCCESSFULLY!");
            logDao.logAction(admin.u_id(), "USER_CREATED",
                    "Admin [" + admin.u_id() + "] created " + role + " account: " + name);
        } else {
            System.out.println("->Failed to add user.");
        }
    }



    private void deleteUser(User admin) {
        viewAllUsers();

        // Pick the user
        int id = readIntInput("\nEnter User ID to Delete (or 0 to cancel): ");

        if (id == 0) {
            System.out.println("->Delete cancelled.");
            return;
        }

        // Admin cannot delete their own account
        if (id == admin.u_id()) {
            System.out.println("->You cannot delete your own account.");
            return;
        }

        // Delete
        if (userDao.deleteUser(id)) {
            System.out.println("->USER ID: " + id + " DELETED SUCCESSFULLY!");
            logDao.logAction(admin.u_id(), "USER_DELETED",
                    "Admin [" + admin.u_id() + "] deleted User ID " + id);
        } else {
            System.out.println("->User not found or delete failed.");
        }
    }



    //////////////////////////////////////////////////////////////
    // SYSTEM AUDIT LOGS
    //////////////////////////////////////////////////////////////

    // Audit log submenu
    private void viewAuditLogs(User admin) {
        boolean back = false;

        while (!back) {
            System.out.println("\n=======================SYSTEM AUDIT LOGS====================");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Clear Historical Logs");
            System.out.println("0. Back");
            System.out.print("Select: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    displayLogTable(logDao.getAllLogs(), "ALL SYSTEM LOGS");
                    break;
                case "2":
                    viewAllUsers();
                    int id = readIntInput("\nEnter User ID to filter (or 0 to cancel): ");
                    if (id == 0) {
                        System.out.println("->Filter cancelled.");
                    } else {
                        displayLogTable(logDao.getLogsByUserId(id), "LOGS FOR USER ID " + id);
                    }
                    break;
                case "3":
                    clearLogs(admin);
                    break;
                case "0":
                    back = true;
                    break;
                default:
                    System.out.println("->Invalid option. Please choose 0-3.");
            }
        }
    }

    // Aligned console table: %-5s | %-6s | %-18s | %-35s | %-20s
    private void displayLogTable(List<ActivityLog> logs, String title) {
        int left = (60 - title.length()) / 2;
        int right = 60 - title.length() - left;
        System.out.println("\n" + "=".repeat(left) + title + "=".repeat(right));

        if (logs.isEmpty()) {
            System.out.println(" -> No records found.");
            return;
        }

        String line = "+" + "-".repeat(7) + "+" + "-".repeat(8) + "+" + "-".repeat(20)
                + "+" + "-".repeat(37) + "+" + "-".repeat(22) + "+";

        System.out.println(line);
        System.out.printf("| %-5s | %-6s | %-18s | %-35s | %-20s |%n",
                "LOG", "USER", "ACTION", "DESCRIPTION", "TIMESTAMP");
        System.out.println(line);

        for (ActivityLog l : logs) {
            String desc = l.description();
            if (desc.length() > 35) {
                desc = desc.substring(0, 32) + "...";
            }
            System.out.printf("| %-5s | %-6s | %-18s | %-35s | %-20s |%n",
                    l.logId(), l.uId(), l.actionType(), desc, l.timestamp());
        }

        System.out.println(line);
    }

    // Clears the logs only after an explicit YES, and records that the clearing happened
    private void clearLogs(User admin) {
        System.out.print("This will permanently delete ALL logs. Type YES to confirm: ");
        String confirm = scanner.nextLine().trim();

        if (!confirm.equals("YES")) {
            System.out.println("->Clear cancelled.");
            return;
        }

        if (logDao.clearLogs()) {
            System.out.println("->ALL LOGS CLEARED SUCCESSFULLY!");
            logDao.logAction(admin.u_id(), "LOGS_CLEARED",
                    "Admin [" + admin.u_id() + "] cleared all activity logs");
        } else {
            System.out.println("->Failed to clear logs.");
        }
    }
}