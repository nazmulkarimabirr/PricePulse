package com.pricepulse.models;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SearchHistoryEntry - Represents a single recorded search event.
 *
 * OOP concepts demonstrated:
 *   - Encapsulation  : all fields private with validated getters/setters
 *   - Abstraction    : display helpers hide formatting logic from the UI layer
 *
 * Stores metadata about one user search: the query text, when it ran,
 * how many results were found, which platforms were scraped, who ran it,
 * and where the result cache lives on disk.
 *
 * Backwards-compatible — the minimal 3-arg constructor still works for
 * any old callers that only supply query + timestamp + resultCount.
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.0.0
 */
public class SearchHistoryEntry {

    // ─── Fields ───────────────────────────────────────────────────────────────

    private String query;         // Search term entered by the user; never null
    private String timestamp;     // ISO-8601 or display string, e.g. "2024-05-10 14:32"
    private int    resultCount;   // Number of products returned; always >= 0
    private String platforms;     // Comma-separated marketplace names, e.g. "Amazon, Daraz"
    private String username;      // Account that performed the search; "" if guest
    private String cacheFile;     // Relative path to JSON cache; "" if not cached

    // ─── Constructors ─────────────────────────────────────────────────────────

    /**
     * No-arg constructor required by Gson for JSON deserialization.
     * Sets safe defaults so no field is ever left null after deserialization.
     */
    public SearchHistoryEntry() {
        this.query       = "";
        this.timestamp   = "";
        this.resultCount = 0;
        this.platforms   = "";
        this.username    = "";
        this.cacheFile   = "";
    }

    /**
     * Minimal constructor — backwards-compatible with old callers that only
     * supply the three core fields. Platform, username, and cacheFile
     * default to empty strings.
     *
     * @param query       the search term; null is coerced to ""
     * @param timestamp   when the search ran
     * @param resultCount number of results; clamped to 0 if negative
     */
    public SearchHistoryEntry(String query, String timestamp, int resultCount) {
        this(query, timestamp, resultCount, "", "", "");
    }

    /**
     * Full constructor — used by HistoryService when all metadata is available.
     *
     * @param query       the search term; null is coerced to ""
     * @param timestamp   when the search ran
     * @param resultCount number of results; clamped to 0 if negative
     * @param platforms   comma-separated marketplace names; null → ""
     * @param username    account name; null → "" (guest)
     * @param cacheFile   relative cache path; null → "" (not cached)
     */
    public SearchHistoryEntry(String query, String timestamp, int resultCount,
                              String platforms, String username, String cacheFile) {
        this.query       = query       != null ? query.trim() : "";
        this.timestamp   = timestamp   != null ? timestamp    : "";
        this.resultCount = Math.max(0, resultCount);
        this.platforms   = platforms   != null ? platforms    : "";
        this.username    = username    != null ? username     : "";
        this.cacheFile   = cacheFile   != null ? cacheFile    : "";
    }

    // =========================================================================
    //  DISPLAY HELPERS  (used by history UI panels)
    // =========================================================================

    /**
     * Returns a one-line human-readable summary for history list rows.
     * Example: "macbook pro  →  9 results  |  Amazon, Daraz  |  2024-05-10 14:32"
     */
    public String getDisplaySummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(query.isBlank() ? "(empty query)" : query);
        sb.append("  →  ").append(resultCount).append(resultCount == 1 ? " result" : " results");

        if (!platforms.isBlank()) {
            sb.append("  |  ").append(platforms);
        }
        if (!timestamp.isBlank()) {
            sb.append("  |  ").append(timestamp);
        }
        return sb.toString();
    }

    /**
     * Returns the platforms string split into a trimmed, non-empty list.
     * Safe to iterate — returns an empty list if no platforms were recorded.
     *
     * Example: "Amazon, Daraz, Flipkart" → ["Amazon", "Daraz", "Flipkart"]
     */
    public List<String> getPlatformList() {
        if (platforms == null || platforms.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(platforms.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());
    }

    /**
     * Returns true if this entry has a non-blank query and at least one result.
     * Useful for filtering out empty or failed searches in the history UI.
     */
    public boolean isValid() {
        return !query.isBlank() && resultCount > 0;
    }

    /**
     * Returns true if a cache file path has been recorded for this entry.
     * The UI can use this to show a "Load from cache" option.
     */
    public boolean isCached() {
        return cacheFile != null && !cacheFile.isBlank();
    }

    /**
     * Returns true if this entry was made by a guest (no username recorded).
     */
    public boolean isGuestSearch() {
        return username == null || username.isBlank();
    }

    /**
     * Returns a short label for the result count.
     * Example: 0 → "No results", 1 → "1 result", 9 → "9 results"
     */
    public String getResultCountLabel() {
        if (resultCount == 0) return "No results";
        return resultCount + (resultCount == 1 ? " result" : " results");
    }

    // =========================================================================
    //  OVERRIDDEN METHODS
    // =========================================================================

    /**
     * Returns a concise string for logging and debugging.
     * Example: SearchHistoryEntry{query='macbook pro', results=9,
     *          platforms='Amazon, Daraz', user='abir', cached=true}
     */
    @Override
    public String toString() {
        return String.format(
                "SearchHistoryEntry{query='%s', results=%d, platforms='%s', user='%s', cached=%b}",
                query, resultCount, platforms,
                isGuestSearch() ? "guest" : username,
                isCached()
        );
    }

    // =========================================================================
    //  GETTERS & SETTERS
    // =========================================================================

    public String getQuery()             { return query; }
    public void   setQuery(String v)     { this.query = v != null ? v.trim() : ""; }

    public String getTimestamp()         { return timestamp; }
    public void   setTimestamp(String v) { this.timestamp = v != null ? v : ""; }

    public int    getResultCount()           { return resultCount; }
    public void   setResultCount(int v)      { this.resultCount = Math.max(0, v); }

    public String getPlatforms()             { return platforms; }
    public void   setPlatforms(String v)     { this.platforms = v != null ? v : ""; }

    public String getUsername()              { return username; }
    public void   setUsername(String v)      { this.username = v != null ? v : ""; }

    public String getCacheFile()             { return cacheFile; }
    public void   setCacheFile(String v)     { this.cacheFile = v != null ? v : ""; }
}