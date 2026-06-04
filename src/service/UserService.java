package service;

import db.DatabaseManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;

/**
 * Handles user authentication: registration and login.
 * Passwords are stored as SHA-256 hashes — never in plain text.
 */
public class UserService {

    private Connection getConnection() {
        return DatabaseManager.getInstance().getConnection();
    }

    // ─── Password Hashing ─────────────────────────────────────────────────────────

    /**
     * Hashes a plain-text password using SHA-256.
     *
     * @param password Plain-text password
     * @return Lowercase hex string of the SHA-256 digest
     */
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    // ─── Registration ─────────────────────────────────────────────────────────────

    /**
     * Registers a new user with the given username and password.
     * Password is hashed before storage.
     *
     * @param username Desired username (must be unique)
     * @param password Plain-text password
     * @return true if registration succeeded, false if username is already taken
     */
    public boolean register(String username, String password) {
        String sql = "INSERT INTO users (username, password_hash) VALUES (?, ?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hashPassword(password));
            ps.executeUpdate();
            System.out.println("[UserService] Registered user: " + username);
            return true;
        } catch (SQLException e) {
            // SQLITE_CONSTRAINT (19) = unique constraint failed → username taken
            System.out.println("[UserService] Registration failed: " + e.getMessage());
            return false;
        }
    }

    // ─── Login ────────────────────────────────────────────────────────────────────

    /**
     * Validates credentials against the stored hash.
     *
     * @param username Username to look up
     * @param password Plain-text password to verify
     * @return The user's id (≥ 1) on success, or -1 on failure
     */
    public int login(String username, String password) {
        String sql = "SELECT id, password_hash FROM users WHERE username = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String stored = rs.getString("password_hash");
                if (stored.equals(hashPassword(password))) {
                    int id = rs.getInt("id");
                    System.out.println("[UserService] Login OK, userId=" + id);
                    return id;
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserService] Login error: " + e.getMessage());
        }
        return -1; // invalid credentials
    }

    // ─── Utility ──────────────────────────────────────────────────────────────────

    /**
     * Checks whether a username is already taken (without revealing the password).
     *
     * @param username Username to check
     * @return true if the username exists in the database
     */
    public boolean userExists(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, username.trim());
            return ps.executeQuery().next();
        } catch (SQLException e) {
            return false;
        }
    }
}
