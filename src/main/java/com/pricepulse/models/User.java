package com.pricepulse.models;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * User - Represents a registered PricePulse user.
 *
 * Responsibilities:
 *   - Stores and validates user credentials (SHA-256 hashed password)
 *   - Tracks search activity and computes loyalty tier + discount
 *   - Provides proper object equality via equals() and hashCode()
 *
 * OOP concepts demonstrated:
 *   - Encapsulation  : all fields private, accessed via validated getters/setters
 *   - Abstraction    : loyalty logic hidden behind clean public methods
 *   - Static utility : hashPassword() is stateless, so it's static
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 3.0.0
 */
public class User {

    // ─── Constants ────────────────────────────────────────────────────────────

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Loyalty tier search-count thresholds
    private static final int TIER_BRONZE  = 5;
    private static final int TIER_SILVER  = 15;
    private static final int TIER_GOLD    = 30;
    private static final int TIER_DIAMOND = 50;

    // Validation constraints
    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 30;
    public static final int MIN_PASSWORD_LENGTH = 6;

    // ─── Fields ───────────────────────────────────────────────────────────────

    private String username;
    private String password;          // always stored as SHA-256 hex — never plain text
    private String fullName;
    private String email;
    private String registrationDate;
    private String lastLoginDate;
    private int    searchCount;

    // ─── Constructors ─────────────────────────────────────────────────────────

    /** Required by Gson for JSON deserialization. */
    public User() {}

    /**
     * Minimal constructor — backward compatible with old code.
     * NOTE: pass an already-hashed password here, not plain text.
     */
    public User(String username, String password) {
        this.username    = username;
        this.password    = password;
        this.searchCount = 0;
    }

    /**
     * Full constructor used by AuthService.registerFull().
     * NOTE: password must already be hashed before passing in.
     */
    public User(String username, String password, String fullName,
                String email, String registrationDate) {
        this.username         = username;
        this.password         = password;
        this.fullName         = fullName;
        this.email            = email;
        this.registrationDate = registrationDate;
        this.searchCount      = 0;
    }

    // =========================================================================
    //  PASSWORD — SHA-256 HASHING
    // =========================================================================

    /**
     * Hashes a plain-text password with SHA-256.
     *
     * Usage in AuthService:
     *   String hash = User.hashPassword("myPassword123");
     *   user.setPassword(hash);
     *
     * @param plainText the raw password typed by the user
     * @return 64-character lowercase hex string
     * @throws RuntimeException if SHA-256 is unavailable (extremely unlikely)
     */
    public static String hashPassword(String plainText) {
        if (plainText == null || plainText.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty.");
        }
        try {
            MessageDigest digest  = MessageDigest.getInstance("SHA-256");
            byte[]        bytes   = digest.digest(plainText.getBytes());
            StringBuilder hex     = new StringBuilder(64);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available on this JVM.", e);
        }
    }

    /**
     * Verifies a plain-text password against the stored hash.
     * Use this in AuthService.login() instead of .equals().
     *
     * @param plainText the password entered at the login screen
     * @return true if the hashed input matches the stored hash
     */
    public boolean verifyPassword(String plainText) {
        if (plainText == null || plainText.isEmpty()) return false;
        return hashPassword(plainText).equals(this.password);
    }

    // =========================================================================
    //  INPUT VALIDATION
    // =========================================================================

    /**
     * Validates a username string.
     * Rules:
     *   - Not null or blank
     *   - Between 3 and 30 characters
     *   - Only letters, digits, underscores, and hyphens
     *
     * @param username the username to check
     * @return a descriptive error message, or null if valid
     */
    public static String validateUsername(String username) {
        if (username == null || username.isBlank())
            return "Username cannot be empty.";
        if (username.length() < MIN_USERNAME_LENGTH)
            return "Username must be at least " + MIN_USERNAME_LENGTH + " characters.";
        if (username.length() > MAX_USERNAME_LENGTH)
            return "Username cannot exceed " + MAX_USERNAME_LENGTH + " characters.";
        if (!username.matches("[a-zA-Z0-9_\\-]+"))
            return "Username can only contain letters, digits, underscores, and hyphens.";
        return null; // null = valid
    }

    /**
     * Validates a plain-text password string.
     * Rules:
     *   - Not null or blank
     *   - At least 6 characters
     *   - At least one digit
     *
     * @param password the plain-text password to check
     * @return a descriptive error message, or null if valid
     */
    public static String validatePassword(String password) {
        if (password == null || password.isBlank())
            return "Password cannot be empty.";
        if (password.length() < MIN_PASSWORD_LENGTH)
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        if (!password.matches(".*[0-9].*"))
            return "Password must contain at least one number.";
        return null; // null = valid
    }

    /**
     * Validates an email address (basic format check).
     * Returns null if email is blank — email is optional in this app.
     *
     * @param email the email address to check
     * @return a descriptive error message, or null if valid or blank
     */
    public static String validateEmail(String email) {
        if (email == null || email.isBlank()) return null; // optional
        if (!email.matches("^[\\w._%+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}$"))
            return "Please enter a valid email address.";
        return null;
    }

    // =========================================================================
    //  LOYALTY SYSTEM
    // =========================================================================

    /**
     * Returns the loyalty tier name based on total search count.
     * Plain text — no emojis.
     *
     * Tiers:
     *   0  – 4   searches  →  Newcomer
     *   5  – 14  searches  →  Bronze    (2% discount)
     *   15 – 29  searches  →  Silver    (5% discount)
     *   30 – 49  searches  →  Gold      (8% discount)
     *   50+      searches  →  Diamond   (12% discount)
     */
    public String getLoyaltyTier() {
        if (searchCount >= TIER_DIAMOND) return "Diamond";
        if (searchCount >= TIER_GOLD)    return "Gold";
        if (searchCount >= TIER_SILVER)  return "Silver";
        if (searchCount >= TIER_BRONZE)  return "Bronze";
        return "Newcomer";
    }

    /**
     * Returns the loyalty discount percentage for this user.
     * Used by DashboardScreen loyalty card and LoyaltyService.
     */
    public double getLoyaltyDiscountPercent() {
        if (searchCount >= TIER_DIAMOND) return 12.0;
        if (searchCount >= TIER_GOLD)    return 8.0;
        if (searchCount >= TIER_SILVER)  return 5.0;
        if (searchCount >= TIER_BRONZE)  return 2.0;
        return 0.0;
    }

    /**
     * Static version — called by Product.getLoyaltyAdjustedPrice(int searchCount).
     * Allows Product to use loyalty logic WITHOUT needing a User instance.
     *
     * This is why the error occurred: Product called User.getLoyaltyDiscountPercent(int)
     * as if it were static, but only the instance version existed. Now both exist.
     *
     * @param searchCount total searches made by the user
     * @return discount percentage: 0.0, 2.0, 5.0, 8.0, or 12.0
     */
    public static double getLoyaltyDiscountPercent(int searchCount) {
        if (searchCount >= TIER_DIAMOND) return 12.0;
        if (searchCount >= TIER_GOLD)    return 8.0;
        if (searchCount >= TIER_SILVER)  return 5.0;
        if (searchCount >= TIER_BRONZE)  return 2.0;
        return 0.0;
    }

    /**
     * Static version of getLoyaltyTier() — called by DashboardScreen and LoyaltyService
     * when only a search count is available, not a full User object.
     *
     * @param searchCount total searches made by the user
     * @return "Diamond", "Gold", "Silver", "Bronze", or "Newcomer"
     */
    public static String getLoyaltyTierName(int searchCount) {
        if (searchCount >= TIER_DIAMOND) return "Diamond";
        if (searchCount >= TIER_GOLD)    return "Gold";
        if (searchCount >= TIER_SILVER)  return "Silver";
        if (searchCount >= TIER_BRONZE)  return "Bronze";
        return "Newcomer";
    }


    /**
     * Returns how many more searches are needed to reach the next tier.
     * Returns 0 if the user is already at Diamond (max tier).
     */
    public int getSearchesUntilNextTier() {
        if (searchCount < TIER_BRONZE)  return TIER_BRONZE  - searchCount;
        if (searchCount < TIER_SILVER)  return TIER_SILVER  - searchCount;
        if (searchCount < TIER_GOLD)    return TIER_GOLD    - searchCount;
        if (searchCount < TIER_DIAMOND) return TIER_DIAMOND - searchCount;
        return 0;
    }

    /**
     * Returns progress (0.0 to 1.0) within the current tier.
     * Used by DashboardScreen's ProgressBar to show tier progress.
     *
     * Example: 8 searches = Bronze tier (5–14), so progress = (8-5)/(15-5) = 0.3
     */
    public double getTierProgress() {
        if (searchCount < TIER_BRONZE)
            return (double) searchCount / TIER_BRONZE;
        if (searchCount < TIER_SILVER)
            return (double)(searchCount - TIER_BRONZE) / (TIER_SILVER - TIER_BRONZE);
        if (searchCount < TIER_GOLD)
            return (double)(searchCount - TIER_SILVER) / (TIER_GOLD - TIER_SILVER);
        if (searchCount < TIER_DIAMOND)
            return (double)(searchCount - TIER_GOLD) / (TIER_DIAMOND - TIER_GOLD);
        return 1.0; // Diamond — fully complete
    }

    /**
     * Returns a formatted loyalty summary string for display.
     * Example: "Gold tier — 8% discount  (12 searches to Diamond)"
     */
    public String getLoyaltySummary() {
        String tier     = getLoyaltyTier();
        double discount = getLoyaltyDiscountPercent();
        int    toNext   = getSearchesUntilNextTier();
        if (toNext == 0) {
            return tier + " tier — " + (int) discount + "% discount  (Max tier reached!)";
        }
        return tier + " tier — " + (int) discount + "% discount"
                + "  (" + toNext + " searches to next tier)";
    }

    // =========================================================================
    //  COMPATIBILITY ALIASES  (called by DashboardScreen)
    // =========================================================================

    /** Alias for getSearchCount() */
    public int  getTotalSearchCount()        { return searchCount; }

    /** Alias for setSearchCount() */
    public void setTotalSearchCount(int v)   { this.searchCount = v; }

    // =========================================================================
    //  EQUALS, HASHCODE, TOSTRING
    // =========================================================================

    /**
     * Two User objects are equal if and only if their usernames match
     * (case-insensitive). Username is the unique identifier in users.json.
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        User other = (User) obj;
        return username != null
                && username.equalsIgnoreCase(other.username);
    }

    /**
     * hashCode consistent with equals() — based on lowercase username.
     * Required whenever equals() is overridden (Java contract).
     * Allows User objects to be stored correctly in HashSet / HashMap.
     */
    @Override
    public int hashCode() {
        return Objects.hash(username != null ? username.toLowerCase() : null);
    }

    @Override
    public String toString() {
        return "User{" +
                "username='"         + username          + '\'' +
                ", fullName='"       + fullName           + '\'' +
                ", email='"          + email              + '\'' +
                ", searchCount="     + searchCount        +
                ", tier='"           + getLoyaltyTier()   + '\'' +
                ", discount="        + getLoyaltyDiscountPercent() + "%" +
                ", registered='"     + registrationDate   + '\'' +
                '}';
    }

    // =========================================================================
    //  STANDARD GETTERS & SETTERS
    // =========================================================================

    public String getUsername()                 { return username; }
    public void   setUsername(String v)         {
        // Trim whitespace silently on set
        this.username = (v != null) ? v.trim() : null;
    }

    public String getPassword()                 { return password; }
    public void   setPassword(String v)         { this.password = v; }

    public String getFullName()                 { return fullName; }
    public void   setFullName(String v)         { this.fullName = (v != null) ? v.trim() : null; }

    public String getEmail()                    { return email; }
    public void   setEmail(String v)            { this.email = (v != null) ? v.trim() : null; }

    public String getRegistrationDate()         { return registrationDate; }
    public void   setRegistrationDate(String v) { this.registrationDate = v; }

    public String getLastLoginDate()            { return lastLoginDate; }
    public void   setLastLoginDate(String v)    { this.lastLoginDate = v; }

    public int    getSearchCount()              { return searchCount; }
    public void   setSearchCount(int v)         { this.searchCount = Math.max(0, v); }
    public void   incrementSearchCount()        { this.searchCount++; }

    /** Convenience: returns fullName if set, otherwise falls back to username. */
    public String getDisplayName() {
        return (fullName != null && !fullName.isBlank()) ? fullName : username;
    }

    /** Returns true if this user has reached the maximum loyalty tier. */
    public boolean isMaxTier() {
        return searchCount >= TIER_DIAMOND;
    }

    /** Records the current timestamp as the last login date. */
    public void stampLastLogin() {
        this.lastLoginDate = LocalDateTime.now().format(DATE_FMT);
    }
}