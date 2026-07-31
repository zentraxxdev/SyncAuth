package com.syncauth.database;

import com.syncauth.SyncAuthPlugin;
import com.syncauth.database.models.UserData;

import java.io.File;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class DatabaseManager {

    private final SyncAuthPlugin plugin;
    private final File dbFile;
    private Connection connection;

    public DatabaseManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
        this.dbFile = new File(plugin.getDataFolder(), "database.db");
        initDatabase();
    }

    private synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("org.sqlite.JDBC");
            } catch (ClassNotFoundException e) {
                plugin.getLogger().log(Level.SEVERE, "SQLite JDBC Driver not found!", e);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
        }
        return connection;
    }

    private void initDatabase() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        String sql = "CREATE TABLE IF NOT EXISTS sync_users (" +
                "uuid VARCHAR(36) PRIMARY KEY, " +
                "discord_id VARCHAR(32) NOT NULL, " +
                "two_factor BOOLEAN DEFAULT 0, " +
                "created_at BIGINT NOT NULL, " +
                "last_ip VARCHAR(45) DEFAULT '', " +
                "last_login BIGINT DEFAULT 0" +
                ");";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            
            // Safe migrations for existing databases
            try {
                stmt.execute("ALTER TABLE sync_users ADD COLUMN last_ip VARCHAR(45) DEFAULT '';");
            } catch (SQLException ignored) {}
            try {
                stmt.execute("ALTER TABLE sync_users ADD COLUMN last_login BIGINT DEFAULT 0;");
            } catch (SQLException ignored) {}

        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not initialize SQLite database table", e);
        }
    }

    public CompletableFuture<UserData> getUserData(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM sync_users WHERE uuid = ?;";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return new UserData(
                                UUID.fromString(rs.getString("uuid")),
                                rs.getString("discord_id"),
                                rs.getBoolean("two_factor"),
                                rs.getLong("created_at"),
                                rs.getString("last_ip"),
                                rs.getLong("last_login")
                        );
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Error fetching user data for UUID: " + uuid, e);
            }
            return null;
        });
    }

    public CompletableFuture<UserData> getUserDataByDiscordId(String discordId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM sync_users WHERE discord_id = ?;";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, discordId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return new UserData(
                                UUID.fromString(rs.getString("uuid")),
                                rs.getString("discord_id"),
                                rs.getBoolean("two_factor"),
                                rs.getLong("created_at"),
                                rs.getString("last_ip"),
                                rs.getLong("last_login")
                        );
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Error fetching user data for Discord ID: " + discordId, e);
            }
            return null;
        });
    }

    public CompletableFuture<Void> saveUserData(UserData data) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO sync_users(uuid, discord_id, two_factor, created_at, last_ip, last_login) VALUES(?, ?, ?, ?, ?, ?) " +
                    "ON CONFLICT(uuid) DO UPDATE SET discord_id=excluded.discord_id, two_factor=excluded.two_factor, created_at=excluded.created_at, last_ip=excluded.last_ip, last_login=excluded.last_login;";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, data.getMinecraftUuid().toString());
                pstmt.setString(2, data.getDiscordId());
                pstmt.setBoolean(3, data.isTwoFactorEnabled());
                pstmt.setLong(4, data.getCreatedAt());
                pstmt.setString(5, data.getLastIp() != null ? data.getLastIp() : "");
                pstmt.setLong(6, data.getLastLoginTimestamp());
                pstmt.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Error saving user data for UUID: " + data.getMinecraftUuid(), e);
            }
        });
    }

    public CompletableFuture<Boolean> deleteUserData(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "DELETE FROM sync_users WHERE uuid = ?;";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, uuid.toString());
                int rows = pstmt.executeUpdate();
                return rows > 0;
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Error deleting user data for UUID: " + uuid, e);
                return false;
            }
        });
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Error closing SQLite database connection", e);
        }
    }
}
