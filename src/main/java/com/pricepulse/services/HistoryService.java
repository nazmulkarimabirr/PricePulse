package com.pricepulse.services;

import com.pricepulse.config.AppConfig;
import com.pricepulse.models.SearchHistoryEntry;
import com.pricepulse.utils.JsonUtils;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * HistoryService - Manages the persistent search history for PricePulse.
 *
 * Each search performed on the DashboardScreen is recorded as a
 * {@link SearchHistoryEntry} and written to history.json. Entries are
 * stored newest-first and capped at {@link AppConfig#MAX_HISTORY_ENTRIES}.
 *
 * history.json structure:
 * [
 *   {
 *     "query"      : "macbook pro",
 *     "timestamp"  : "2026-05-09 14:32:00",
 *     "resultCount": 9,
 *     "platforms"  : "Amazon, Daraz",
 *     "username"   : "abir",
 *     "cacheFile"  : "data/cache/macbook_pro.json"
 *   },
 *   ...
 * ]
 *
 * OOP concepts demonstrated:
 *   - Encapsulation : file I/O and list management are fully private
 *   - Abstraction   : callers never touch Gson, File, or DateTimeFormatter
 *   - Overloading   : addEntry() has a minimal and a full-signature variant
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.1.0
 */
public class HistoryService {

    // ─── Constants ────────────────────────────────────────────────────────────

    /**
     * Uses AppConfig instead of a hardcoded magic number.
     * Change the cap in one place (AppConfig) and it applies everywhere.
     */
    private static final int MAX_HISTORY = AppConfig.MAX_HISTORY_ENTRIES;

    /**
     * Full timestamp including year — avoids ambiguity for entries made
     * in a previous calendar year.
     * Example: "2026-05-09 14:32"
     */
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // =========================================================================
    //  PUBLIC API — ADD
    // =========================================================================

    /**
     * Records a search event with full metadata.
     * Called by DashboardScreen after every successful search.
     *
     * Behaviour:
     *   - If the same query already exists in history, it is removed first
     *     so the new entry floats to the top (no duplicates).
     *   - The list is capped at MAX_HISTORY after adding.
     *
     * @param query       the search term entered by the user
     * @param resultCount number of products returned (0 is valid)
     * @param platforms   comma-separated marketplace names, e.g. "Amazon, Daraz"
     * @param username    the logged-in user's username; "" for guest
     * @param cacheFile   path to the result cache file; "" if not cached
     */
    public void addEntry(String query, int resultCount,
                         String platforms, String username, String cacheFile) {
        if (query == null || query.isBlank()) return; // nothing to record

        List<SearchHistoryEntry> history = loadHistory();

        // Remove any existing entry for the same query (case-insensitive)
        // so the refreshed entry floats to the top without creating duplicates
        history.removeIf(e -> e.getQuery().equalsIgnoreCase(query));

        // Prepend new entry at position 0 (newest first)
        history.add(0, new SearchHistoryEntry(
                query,
                LocalDateTime.now().format(FORMATTER),
                resultCount,
                platforms,
                username,
                cacheFile
        ));

        // Cap the list — use new ArrayList to avoid subList's view limitation
        if (history.size() > MAX_HISTORY) {
            history = new ArrayList<>(history.subList(0, MAX_HISTORY));
        }

        saveHistory(history);
    }

    /**
     * Convenience overload — records a search with only query + result count.
     * Platforms, username, and cacheFile default to empty strings.
     * Used by unit tests or older callers that don't have full metadata.
     *
     * @param query       the search term
     * @param resultCount number of products returned
     */
    public void addEntry(String query, int resultCount) {
        addEntry(query, resultCount, "", "", "");
    }

    // =========================================================================
    //  PUBLIC API — READ
    // =========================================================================

    /**
     * Returns the full history list, newest entry first.
     * Never returns null — returns an empty list if history is empty or missing.
     *
     * @return all recorded search history entries
     */
    public List<SearchHistoryEntry> getHistory() {
        return loadHistory();
    }

    /**
     * Returns the most recent {@code limit} entries, newest first.
     * Useful for dashboard preview panels that only show the last 5–10 entries
     * without loading the entire history list.
     *
     * @param limit maximum number of entries to return; clamped to list size
     * @return a list of at most {@code limit} entries
     */
    public List<SearchHistoryEntry> getRecentHistory(int limit) {
        if (limit <= 0) return new ArrayList<>();
        List<SearchHistoryEntry> all = loadHistory();
        return new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
    }

    /**
     * Returns only the entries recorded by a specific user, newest first.
     * Allows per-user history panels to filter out other users' searches.
     *
     * @param username the username to filter by (case-insensitive)
     * @return entries belonging to the given user; empty list if none found
     */
    public List<SearchHistoryEntry> getHistoryForUser(String username) {
        if (username == null || username.isBlank()) return new ArrayList<>();
        return loadHistory().stream()
                .filter(e -> username.equalsIgnoreCase(e.getUsername()))
                .collect(Collectors.toList());
    }

    /**
     * Returns the total number of recorded history entries.
     */
    public int getHistoryCount() {
        return loadHistory().size();
    }

    /**
     * Returns true if there are no history entries on disk.
     */
    public boolean isEmpty() {
        return loadHistory().isEmpty();
    }

    // =========================================================================
    //  PUBLIC API — DELETE
    // =========================================================================

    /**
     * Removes all history entries and writes an empty list to history.json.
     * Called by DashboardScreen's "Clear History" button.
     */
    public void clearHistory() {
        saveHistory(new ArrayList<>());
    }

    /**
     * Removes a single entry by its exact query string (case-insensitive).
     * Called when the user clicks a delete/remove button on an individual entry.
     *
     * @param query the query string of the entry to remove
     * @return true if an entry was found and removed; false if not found
     */
    public boolean deleteEntry(String query) {
        if (query == null || query.isBlank()) return false;

        List<SearchHistoryEntry> history = loadHistory();
        boolean removed = history.removeIf(
                e -> e.getQuery().equalsIgnoreCase(query));

        if (removed) saveHistory(history);
        return removed;
    }

    /**
     * Removes all history entries belonging to a specific user.
     * Useful when a user account is deleted or requests a data wipe.
     *
     * @param username the username whose entries should be removed
     * @return the number of entries removed
     */
    public int clearHistoryForUser(String username) {
        if (username == null || username.isBlank()) return 0;

        List<SearchHistoryEntry> history = loadHistory();
        int before = history.size();
        history.removeIf(e -> username.equalsIgnoreCase(e.getUsername()));
        int removed = before - history.size();

        if (removed > 0) saveHistory(history);
        return removed;
    }

    // =========================================================================
    //  PRIVATE — FILE I/O
    // =========================================================================

    /**
     * Loads the history list from history.json.
     * Returns an empty list (never null) on any error.
     *
     * JsonSyntaxException no longer needs to be caught here because the
     * improved JsonUtils wraps it as an IOException with a clear message.
     */
    private List<SearchHistoryEntry> loadHistory() {
        try {
            ensureDataDirExists();
            List<SearchHistoryEntry> history =
                    JsonUtils.readListFromFile(AppConfig.HISTORY_FILE, SearchHistoryEntry.class);
            return history != null ? history : new ArrayList<>();

        } catch (IOException e) {
            // Covers both real I/O failures and malformed JSON (wrapped by JsonUtils)
            System.err.println("[HistoryService] Failed to load history.json: " + e.getMessage());

            // If the file is corrupt, back it up and start fresh
            backupCorruptFile(AppConfig.HISTORY_FILE);
            return new ArrayList<>();
        }
    }

    /**
     * Persists the history list to history.json.
     * Logs an error (never throws) so a save failure doesn't crash the UI.
     */
    private void saveHistory(List<SearchHistoryEntry> history) {
        try {
            ensureDataDirExists();
            JsonUtils.writeListToFile(AppConfig.HISTORY_FILE, history);
        } catch (IOException e) {
            System.err.println("[HistoryService] Failed to save history.json: " + e.getMessage());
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
                System.err.println("[HistoryService] Warning: could not create data directory.");
            }
        }
    }

    /**
     * Renames a corrupt file to <filename>.bak so data isn't lost,
     * allowing a fresh empty file to be written in its place.
     * Only attempts the rename if the file actually exists.
     */
    private void backupCorruptFile(String filePath) {
        File original = new File(filePath);
        if (!original.exists()) return;

        File backup = new File(filePath + ".bak");
        boolean renamed = original.renameTo(backup);
        if (!renamed) {
            System.err.println(
                    "[HistoryService] Warning: could not backup corrupt file: " + filePath);
        }
    }
}