package com.scc.dao;

import com.scc.model.ActivityLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    private ActivityLog mapLog(ResultSet rs) throws SQLException {
        return new ActivityLog(
                rs.getInt("log_id"),
                rs.getInt("u_id"),
                rs.getString("action_type"),
                rs.getString("description"),
                rs.getString("timestamp"));
    }

    // Records one action in the audit trail
    public boolean logAction(int userId, String actionType, String description) {
        String sql = "INSERT INTO activity_logs (u_id, action_type, description, timestamp) " +
                "VALUES (?, ?, ?, datetime('now','localtime'))";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            pstmt.setString(2, actionType);
            pstmt.setString(3, description);
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Could not write activity log: " + e.getMessage());
            return false;
        }
    }

    // All logs, newest first
    public List<ActivityLog> getAllLogs() {
        List<ActivityLog> logs = new ArrayList<>();
        String sql = "SELECT log_id, u_id, action_type, description, timestamp " +
                "FROM activity_logs ORDER BY timestamp DESC, log_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                logs.add(mapLog(rs));
            }
        } catch (SQLException e) {
            System.err.println("Could not load activity logs: " + e.getMessage());
        }
        return logs;
    }

    // Logs of one user, newest first
    public List<ActivityLog> getLogsByUserId(int userId) {
        List<ActivityLog> logs = new ArrayList<>();
        String sql = "SELECT log_id, u_id, action_type, description, timestamp " +
                "FROM activity_logs WHERE u_id = ? ORDER BY timestamp DESC, log_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapLog(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not load user logs: " + e.getMessage());
        }
        return logs;
    }

    // Deletes all log entries
    public boolean clearLogs() {
        String sql = "DELETE FROM activity_logs";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.err.println("Could not clear logs: " + e.getMessage());
            return false;
        }
    }
}