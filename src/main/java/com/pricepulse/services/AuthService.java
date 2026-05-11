package com.pricepulse.services;

import com.pricepulse.config.AppConfig;
import com.pricepulse.exceptions.InvalidLoginException;
import com.pricepulse.models.User;
import com.pricepulse.utils.JsonUtils;
import com.google.gson.JsonSyntaxException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * AuthService - Handles user registration, login, logout, and persistence.
 *
 * Passwords are NEVER stored in plain text.
 * They are hashed with SHA-256 via User.hashPassword() before being
 * written to users.json, and verified via User.verifyPassword() on login.
 *
 * users.json structure (one entry per user):
 * [
 *   {
 *     "username"        : "abir",
 *     "password"        : "<sha256-hex>",
 *     "fullName"        : "Nazmul Karim Abir",
 *     "email"           : null,
 *     "registrationDate": "2026-05-09 07:30:00",
 *     "lastLoginDate"   : "2026-05-09 08:00:00",
 *     "searchCount"     : 12
 *   }
 * ]
 *
 * OOP concepts demonstrated:
 *   - Encapsulation : file I/O and session state are fully private
 *   - Abstraction   : callers never touch Gson, File, or SHA-256 directly
 *   - Overloading   : register() has three variants (minimal, no-email, full-profile)
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.4.0
 */
public class AuthService {

    // ─── Session State ────────────────────────────────────────────────────────

    /** Tracks the currently logged-in user in memory. Null when no session. */
    private User currentUser = null;

    // =========================================================================
    //  LOGIN
    // =========================================================================

    /**
     * Authenticates a user by username + plain-text password.
     *
     * Uses User.verifyPassword() for secure hash comparison — the plain-text
     * password is never stored or logged anywhere in this method.
     *
     * On success:
     *   - Stamps the user's lastLoginDate via User.stampLastLogin()
     *   - Persists the updated record to users.json
     *   - Sets currentUser so isLoggedIn() returns true
     *
     * @param username the account username (case-insensitive)
     * @param password the plain-text password entered by the user
     * @return the authenticated User object
     * @throws InvalidLoginException if credentials are wrong or user not found
     */
    public User login(String username, String password) throws InvalidLoginException {
        validateLoginInput(username, password);

        List<User> users = loadUsers();

        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {

                // ── Use User.verifyPassword() — no manual hashing here ────────
                if (u.verifyPassword(password)) {
                    u.stampLastLogin();   // cleaner than u.setLastLoginDate(now())
                    saveUsers(users);
                    currentUser = u;
                    return u;
                }

                throw new InvalidLoginException(
                        "Incorrect password for user: " + username, username);
            }
        }

        throw new InvalidLoginException(
                "No account found with username: " + username, username);
    }

    // =========================================================================
    //  LOGOUT
    // =========================================================================

    /**
     * Clears the in-memory session.
     * Does NOT delete anything from disk — the account is preserved.
     * The UI is responsible for navigating back to LoginScreen after this call.
     */
    public void logout() {
        currentUser = null;
    }

    /**
     * Returns the currently logged-in user, or null if no session is active.
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Returns true if a user is currently logged in.
     */
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    // =========================================================================
    //  REGISTER  (overloaded — demonstrates Method Overloading)
    // =========================================================================

    /**
     * Registers a new user with just username + password (minimal).
     * Demonstrates: Custom Method Overloading.
     *
     * @param username the desired username
     * @param password the plain-text password (will be hashed before storing)
     * @return true if registered successfully; false if username already exists
     *         or if input fails validation
     */
    public boolean register(String username, String password) {
        return registerCore(username, password, null, null);
    }

    /**
     * Registers a new user with username, password, and full name — NO email.
     * Called by SignupScreen (email field was removed from the signup form).
     * Demonstrates: Custom Method Overloading — same name, different parameters.
     *
     * @param username the desired username
     * @param password the plain-text password (will be hashed before storing)
     * @param fullName the user's display name (optional — may be null)
     * @return true if registered successfully; false if username already exists
     *         or if input fails validation
     */
    public boolean register(String username, String password, String fullName) {
        return registerCore(username, password, fullName, null);
    }

    /**
     * Registers a new user with a full profile (username, password, email, fullName).
     * Kept for backwards compatibility — email is stored as null if blank.
     * Demonstrates: Custom Method Overloading — same name, different parameters.
     *
     * @param username the desired username
     * @param password the plain-text password (will be hashed before storing)
     * @param email    the user's email address (optional — may be null or blank)
     * @param fullName the user's display name  (optional — may be null)
     * @return true if registered successfully; false if username already exists
     *         or if input fails validation
     */
    public boolean register(String username, String password,
                            String email, String fullName) {
        return registerCore(username, password, fullName, email);
    }

    // =========================================================================
    //  UPDATE
    // =========================================================================

    /**
     * Updates an existing user record in users.json.
     * Called by DashboardScreen after incrementing search count.
     * Also keeps the in-memory session in sync.
     *
     * @param user the updated User object; silently ignored if null
     */
    public void updateUser(User user) {
        if (user == null) return;

        List<User> users = loadUsers();
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUsername().equalsIgnoreCase(user.getUsername())) {
                users.set(i, user);
                break;
            }
        }
        saveUsers(users);

        // Keep in-memory session in sync
        if (currentUser != null &&
                currentUser.getUsername().equalsIgnoreCase(user.getUsername())) {
            currentUser = user;
        }
    }

    // =========================================================================
    //  QUERY
    // =========================================================================

    /**
     * Returns true if the username is already taken (case-insensitive check).
     *
     * @param username the username to check
     * @return true if taken; false if available
     */
    public boolean usernameExists(String username) {
        if (username == null || username.isBlank()) return false;
        return loadUsers().stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
    }

    /**
     * Returns the User with the given username, or null if not found.
     *
     * @param username the username to look up (case-insensitive)
     * @return the matching User, or null
     */
    public User findUser(String username) {
        if (username == null || username.isBlank()) return null;
        return loadUsers().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst()
                .orElse(null);
    }

    /**
     * Returns the total number of registered users.
     */
    public int getUserCount() {
        return loadUsers().size();
    }

    // =========================================================================
    //  PRIVATE — CORE REGISTRATION LOGIC
    // =========================================================================

    /**
     * Core registration logic shared by all three register() overloads.
     *
     * Validates input using User's static validators before touching disk.
     * Password is SHA-256 hashed via User.hashPassword() — never stored plain.
     * Email is validated only when provided and non-blank; otherwise stored as null.
     *
     * Made private deliberately — external code must go through the public
     * register() overloads, which have clear, named parameters.
     *
     * @return true if registered successfully; false if username taken or invalid
     */
    private boolean registerCore(String username, String password,
                                 String fullName, String email) {

        // ── Validate with User's own validators (reuse existing logic) ────────
        if (User.validateUsername(username) != null) return false;
        if (User.validatePassword(password) != null) return false;

        // ── Email validation only if provided and non-blank ───────────────────
        if (email != null && !email.isBlank() &&
                User.validateEmail(email) != null) return false;

        // ── Username uniqueness check ─────────────────────────────────────────
        List<User> users = loadUsers();
        boolean exists = users.stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
        if (exists) return false;

        // ── Build and save new user ───────────────────────────────────────────
        // email is null when not provided — stored as null in users.json
        String storedEmail = (email != null && !email.isBlank()) ? email : null;

        User newUser = new User(
                username,
                User.hashPassword(password),          // hash here, never earlier
                fullName != null ? fullName : username,
                storedEmail,
                nowTimestamp()
        );

        users.add(newUser);
        saveUsers(users);
        return true;
    }

    // =========================================================================
    //  PRIVATE — INPUT VALIDATION
    // =========================================================================

    /**
     * Validates raw login inputs before any disk or hash operation.
     * Throws immediately so the caller gets a clear error message.
     */
    private void validateLoginInput(String username, String password)
            throws InvalidLoginException {
        if (username == null || username.isBlank())
            throw new InvalidLoginException("Username cannot be empty.", username);
        if (password == null || password.isBlank())
            throw new InvalidLoginException("Password cannot be empty.", username);
    }

    // =========================================================================
    //  PRIVATE — FILE I/O
    // =========================================================================

    /**
     * Loads the full user list from users.json.
     * Returns an empty list (never null) on any error.
     */
    private List<User> loadUsers() {
        try {
            ensureDataDirExists();
            File file = new File(AppConfig.USERS_FILE);
            if (!file.exists() || file.length() == 0) return new ArrayList<>();

            List<User> users = JsonUtils.readListFromFile(AppConfig.USERS_FILE, User.class);
            return users != null ? users : new ArrayList<>();

        } catch (IOException e) {
            System.err.println("[AuthService] Failed to load users.json: " + e.getMessage());
            return new ArrayList<>();

        } catch (JsonSyntaxException e) {
            System.err.println("[AuthService] users.json is corrupted — backing up and starting fresh.");
            backupCorruptFile(AppConfig.USERS_FILE);
            return new ArrayList<>();
        }
    }

    /**
     * Persists the full user list to users.json.
     * Logs an error (never throws) so a save failure doesn't crash the UI.
     */
    private void saveUsers(List<User> users) {
        try {
            ensureDataDirExists();
            JsonUtils.writeListToFile(AppConfig.USERS_FILE, users);
        } catch (IOException e) {
            System.err.println("[AuthService] Failed to save users.json: " + e.getMessage());
        }
    }

    // =========================================================================
    //  PRIVATE — HELPERS
    // =========================================================================

    /** Creates the data directory if it doesn't exist yet. */
    private void ensureDataDirExists() {
        File dataDir = new File(AppConfig.DATA_DIR);
        if (!dataDir.exists()) {
            boolean created = dataDir.mkdirs();
            if (!created) {
                System.err.println("[AuthService] Warning: could not create data directory.");
            }
        }
    }

    /**
     * Renames a corrupt JSON file to <filename>.bak so it isn't lost,
     * and a fresh empty file can be started in its place.
     */
    private void backupCorruptFile(String filePath) {
        File original = new File(filePath);
        File backup   = new File(filePath + ".bak");
        if (original.exists()) {
            boolean renamed = original.renameTo(backup);
            if (!renamed) {
                System.err.println("[AuthService] Warning: could not backup corrupt file: " + filePath);
            }
        }
    }

    /**
     * Returns the current timestamp in the format used throughout the app.
     * Mirrors the pattern used by User.stampLastLogin() for consistency.
     */
    private String nowTimestamp() {
        return java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}