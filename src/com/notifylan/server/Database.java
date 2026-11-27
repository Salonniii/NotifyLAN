package com.notifylan.server;

import com.notifylan.common.Notification;
import com.notifylan.common.Priority;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL storage for notification history (JDBC).
 * If MySQL is not reachable the server keeps working and stores history in memory,
 * so a demo never fails because of the database.
 */
public class Database {

    private static final String CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS notifications ("
            + " id INT AUTO_INCREMENT PRIMARY KEY,"
            + " msg_type VARCHAR(10) NOT NULL,"
            + " priority VARCHAR(10) NOT NULL,"
            + " sender VARCHAR(50) NOT NULL,"
            + " recipient VARCHAR(100) NOT NULL,"
            + " message TEXT NOT NULL,"
            + " sent_at DATETIME NOT NULL)";

    private final ServerConfig config;
    private Connection connection;
    private String lastError = "";

    // Fallback store when MySQL is unavailable
    private final List<Notification> memory = new ArrayList<>();
    private long memoryId = 1;

    public Database(ServerConfig config) {
        this.config = config;
    }

    /** Tries to connect to MySQL. Returns true on success. */
    public synchronized boolean connect() {
        close();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            DriverManager.setLoginTimeout(5);
            connection = DriverManager.getConnection(config.getDbUrl(), config.getDbUser(), config.getDbPassword());
            try (Statement st = connection.createStatement()) {
                st.executeUpdate(CREATE_TABLE);
            }
            lastError = "";
            return true;
        } catch (ClassNotFoundException e) {
            lastError = "MySQL driver missing (put mysql-connector-j.jar in lib folder)";
        } catch (SQLException e) {
            lastError = e.getMessage();
        }
        connection = null;
        return false;
    }

    public synchronized boolean isConnected() {
        try {
            return connection != null && connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    public String getLastError() { return lastError; }

    /** Saves a notification and returns it with its database id. */
    public synchronized Notification save(String type, Priority priority, String sender,
                                          String recipient, String message) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        if (isConnected()) {
            String sql = "INSERT INTO notifications (msg_type, priority, sender, recipient, message, sent_at)"
                    + " VALUES (?,?,?,?,?,?)";
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, type);
                ps.setString(2, priority.name());
                ps.setString(3, sender);
                ps.setString(4, recipient);
                ps.setString(5, message);
                ps.setTimestamp(6, Timestamp.valueOf(now));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    long id = keys.next() ? keys.getLong(1) : 0;
                    return new Notification(id, type, priority, sender, recipient, message, now);
                }
            } catch (SQLException e) {
                lastError = e.getMessage();
            }
        }
        Notification n = new Notification(memoryId++, type, priority, sender, recipient, message, now);
        memory.add(n);
        return n;
    }

    /** History visible to one client: all broadcasts + private messages to that client. */
    public synchronized List<Notification> historyFor(String clientName, int limit) {
        return query("SELECT * FROM notifications WHERE recipient='ALL' OR recipient=?"
                + " ORDER BY id DESC LIMIT ?", clientName, limit);
    }

    /** Full history for the administrator. */
    public synchronized List<Notification> allHistory(int limit) {
        return query("SELECT * FROM notifications ORDER BY id DESC LIMIT ?", null, limit);
    }

    public synchronized boolean clearHistory() {
        memory.clear();
        if (!isConnected()) return true;
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("DELETE FROM notifications");
            return true;
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    private List<Notification> query(String sql, String clientName, int limit) {
        List<Notification> list = new ArrayList<>();
        if (isConnected()) {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                int i = 1;
                if (clientName != null) ps.setString(i++, clientName);
                ps.setInt(i, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new Notification(rs.getLong("id"), rs.getString("msg_type"),
                                Priority.fromString(rs.getString("priority")), rs.getString("sender"),
                                rs.getString("recipient"), rs.getString("message"),
                                rs.getTimestamp("sent_at").toLocalDateTime()));
                    }
                }
                return list;
            } catch (SQLException e) {
                lastError = e.getMessage();
            }
        }
        // memory fallback (newest first)
        for (int i = memory.size() - 1; i >= 0 && list.size() < limit; i--) {
            Notification n = memory.get(i);
            if (clientName == null || "ALL".equals(n.getRecipient()) || clientName.equals(n.getRecipient())) {
                list.add(n);
            }
        }
        return list;
    }

    public synchronized void close() {
        if (connection != null) {
            try { connection.close(); } catch (SQLException ignored) { }
            connection = null;
        }
    }
}
