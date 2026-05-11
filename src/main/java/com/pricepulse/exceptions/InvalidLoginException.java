package com.pricepulse.exceptions;

/**
 * InvalidLoginException - Thrown when a login attempt fails.
 *
 * Covers three failure scenarios:
 *   1. Empty username or password (caught before any disk access)
 *   2. Username not found in users.json
 *   3. Correct username but wrong password
 *
 * Each constructor stores the username that triggered the failure so
 * LoginScreen can use it to pre-fill the username field after a bad attempt.
 *
 * Usage:
 *   throw new InvalidLoginException("Incorrect password.", username);
 *   catch (InvalidLoginException ex) { label.setText(ex.getMessage()); }
 *
 * OOP concepts demonstrated:
 *   - Inheritance  : extends Exception, inheriting getMessage() / getCause()
 *   - Encapsulation: username stored privately, exposed only via getUsername()
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.1.0
 */
public class InvalidLoginException extends Exception {

    // ─── Field ────────────────────────────────────────────────────────────────

    /**
     * The username that triggered this exception.
     * Never null — defaults to "unknown" if not supplied.
     * LoginScreen reads this to pre-fill the username field after failure.
     */
    private final String username;

    // ─── Constructors ─────────────────────────────────────────────────────────

    /**
     * Basic constructor — message only.
     * Use when the username itself is unknown (e.g. blank input).
     *
     * @param message a user-facing description of what went wrong
     */
    public InvalidLoginException(String message) {
        super(message);
        this.username = "unknown";
    }

    /**
     * Standard constructor — used by AuthService for all normal login failures.
     *
     * @param message  a user-facing description of what went wrong
     * @param username the account username that was attempted; null → "unknown"
     */
    public InvalidLoginException(String message, String username) {
        super(message);
        this.username = username != null && !username.isBlank() ? username : "unknown";
    }

    /**
     * Wrapping constructor — for re-throwing lower-level exceptions (e.g. IOException).
     *
     * @param message  a user-facing description of what went wrong
     * @param username the account username that was attempted; null → "unknown"
     * @param cause    the underlying exception that triggered this failure
     */
    public InvalidLoginException(String message, String username, Throwable cause) {
        super(message, cause);
        this.username = username != null && !username.isBlank() ? username : "unknown";
    }

    // ─── Getter ───────────────────────────────────────────────────────────────

    /**
     * Returns the username that triggered this exception.
     * Never null.
     *
     * @return the attempted username, or "unknown" if it wasn't supplied
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns true if the failure involved a known username.
     * LoginScreen can use this to decide whether to pre-fill the field.
     */
    public boolean hasKnownUsername() {
        return !"unknown".equals(username);
    }

    // ─── Override ─────────────────────────────────────────────────────────────

    /**
     * Returns a debug-friendly string that includes the username.
     * getMessage() (from Exception) still returns just the user-facing message.
     */
    @Override
    public String toString() {
        return "InvalidLoginException[user='" + username + "']: " + getMessage();
    }
}