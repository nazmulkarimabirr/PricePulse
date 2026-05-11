package com.pricepulse.exceptions;

/**
 * InvalidSearchException — thrown when a product search cannot be completed.
 *
 * Why this matters for DashboardScreen:
 *   handleSearch() currently catches a bare Exception and shows ex.getMessage()
 *   to the user with no context about what went wrong or whether to retry.
 *   This class gives the search worker thread a structured way to signal exactly
 *   what failed, so the UI can show the right message and take the right action.
 *
 * Usage in DashboardScreen.handleSearch():
 *   catch (InvalidSearchException ex) {
 *       Platform.runLater(() -> {
 *           setSearching(false);
 *           showError(ex.getErrorCode().getTitle(), ex.getUserMessage());
 *       });
 *   }
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 2.0.0
 */
public class InvalidSearchException extends Exception {

    // =========================================================================
    //  ERROR CODES
    // =========================================================================

    /**
     * Categorises every failure mode the search worker thread can encounter.
     * DashboardScreen can switch on these instead of parsing message strings.
     *
     * Example:
     *   if (ex.getErrorCode() == ErrorCode.EMPTY_QUERY) focusSearch();
     */
    public enum ErrorCode {

        /** User submitted a blank or whitespace-only query. */
        EMPTY_QUERY(
                "Empty Search",
                "Please type a product name before searching."
        ),

        /** Query is too short to be meaningful (e.g. a single character). */
        QUERY_TOO_SHORT(
                "Query Too Short",
                "Search query must be at least 2 characters long."
        ),

        /** Query exceeds the maximum length the scraper API accepts. */
        QUERY_TOO_LONG(
                "Query Too Long",
                "Search query is too long. Please shorten it and try again."
        ),

        /** Query contains characters that are not allowed (e.g. SQL/script injection). */
        INVALID_CHARACTERS(
                "Invalid Characters",
                "Your query contains unsupported characters. Please use letters, numbers, and spaces."
        ),

        /** The scraper / API service could not be reached. */
        SERVICE_UNAVAILABLE(
                "Service Unavailable",
                "The search service is currently unreachable. Please check your connection and try again."
        ),

        /** The service responded but returned no products. */
        NO_RESULTS(
                "No Results Found",
                "No products matched your search. Try different keywords or remove filters."
        ),

        /** The service responded with an unexpected error. */
        UNEXPECTED_ERROR(
                "Search Failed",
                "An unexpected error occurred. Please try again."
        );

        private final String title;
        private final String userMessage;

        ErrorCode(String title, String userMessage) {
            this.title       = title;
            this.userMessage = userMessage;
        }

        /** Short title suitable for DashboardScreen's showError() header. */
        public String getTitle() { return title; }

        /** Plain-English message safe to show directly in the UI. */
        public String getUserMessage() { return userMessage; }
    }

    // =========================================================================
    //  FIELDS
    // =========================================================================

    private final ErrorCode errorCode;

    /** The raw query string that triggered this exception (may be null). */
    private final String query;

    // =========================================================================
    //  CONSTRUCTORS
    // =========================================================================

    /**
     * Primary constructor — used when the error code's built-in message is enough.
     *
     * Example:
     *   throw new InvalidSearchException(ErrorCode.EMPTY_QUERY);
     *
     * @param errorCode category of the failure
     */
    public InvalidSearchException(ErrorCode errorCode) {
        super(errorCode.getUserMessage());
        this.errorCode = errorCode;
        this.query     = null;
    }

    /**
     * Constructor with the offending query — helps with logging and debug output.
     *
     * Example:
     *   throw new InvalidSearchException(ErrorCode.QUERY_TOO_SHORT, query);
     *
     * @param errorCode category of the failure
     * @param query     the raw query string that caused the error
     */
    public InvalidSearchException(ErrorCode errorCode, String query) {
        super(errorCode.getUserMessage());
        this.errorCode = errorCode;
        this.query     = query;
    }

    /**
     * Constructor with a custom message — for cases where the error code's
     * default message isn't specific enough.
     *
     * Example:
     *   throw new InvalidSearchException(ErrorCode.INVALID_CHARACTERS, query, "Symbol '@' is not allowed.");
     *
     * @param errorCode category of the failure
     * @param query     the raw query string that caused the error
     * @param message   custom detail message (used by getMessage())
     */
    public InvalidSearchException(ErrorCode errorCode, String query, String message) {
        super(message);
        this.errorCode = errorCode;
        this.query     = query;
    }

    /**
     * Constructor with a root cause — wraps lower-level exceptions from the
     * scraper or network layer so the full stack trace is preserved.
     *
     * Example (in ApiService):
     *   } catch (IOException e) {
     *       throw new InvalidSearchException(ErrorCode.SERVICE_UNAVAILABLE, query, e);
     *   }
     *
     * @param errorCode category of the failure
     * @param query     the raw query string that caused the error
     * @param cause     the underlying exception
     */
    public InvalidSearchException(ErrorCode errorCode, String query, Throwable cause) {
        super(errorCode.getUserMessage(), cause);
        this.errorCode = errorCode;
        this.query     = query;
    }

    // =========================================================================
    //  ACCESSORS
    // =========================================================================

    /** Returns the error category. Use this to drive UI decisions in DashboardScreen. */
    public ErrorCode getErrorCode() { return errorCode; }

    /** Returns the raw query that caused this exception, or null if not recorded. */
    public String getQuery() { return query; }

    /**
     * Returns the user-safe message from the error code.
     * Always prefer this over getMessage() when building UI dialogs.
     */
    public String getUserMessage() { return errorCode.getUserMessage(); }

    // =========================================================================
    //  CONVENIENCE FACTORIES
    // =========================================================================

    /**
     * Creates an EMPTY_QUERY exception.
     * Replaces the blank-check inside DashboardScreen.handleSearch():
     *
     *   Before: if (query.isBlank()) { showInfo(...); }
     *   After:  throw InvalidSearchException.emptyQuery();
     */
    public static InvalidSearchException emptyQuery() {
        return new InvalidSearchException(ErrorCode.EMPTY_QUERY);
    }

    /**
     * Creates a NO_RESULTS exception for the given query.
     * Throw this in ApiService when the scraper returns an empty list.
     *
     * @param query the query that returned no results
     */
    public static InvalidSearchException noResults(String query) {
        return new InvalidSearchException(ErrorCode.NO_RESULTS, query);
    }

    /**
     * Wraps a lower-level network or I/O exception as SERVICE_UNAVAILABLE.
     * Use this in ApiService's catch block to preserve the original stack trace.
     *
     * @param query the query that was running when the service failed
     * @param cause the original exception
     */
    public static InvalidSearchException serviceUnavailable(String query, Throwable cause) {
        return new InvalidSearchException(ErrorCode.SERVICE_UNAVAILABLE, query, cause);
    }

    // =========================================================================
    //  VALIDATION HELPER
    // =========================================================================

    /**
     * Validates a search query and throws the right InvalidSearchException if
     * it fails. Call this at the top of DashboardScreen.handleSearch() or
     * ApiService.searchProducts() to centralise all query validation.
     *
     * Example:
     *   InvalidSearchException.validateQuery(query);   // throws if invalid
     *   List<Product> results = scraperService.searchProducts(query);
     *
     * @param query the raw query string from the search field
     * @throws InvalidSearchException with the appropriate ErrorCode
     */
    public static void validateQuery(String query) throws InvalidSearchException {
        if (query == null || query.isBlank()) {
            throw new InvalidSearchException(ErrorCode.EMPTY_QUERY, query);
        }
        if (query.trim().length() < 2) {
            throw new InvalidSearchException(ErrorCode.QUERY_TOO_SHORT, query);
        }
        if (query.length() > 200) {
            throw new InvalidSearchException(ErrorCode.QUERY_TOO_LONG, query);
        }
        if (!query.matches("[\\w\\s\\-.,+&'\"()%]+")) {
            throw new InvalidSearchException(ErrorCode.INVALID_CHARACTERS, query);
        }
    }

    // =========================================================================
    //  TOSTRING
    // =========================================================================

    @Override
    public String toString() {
        return String.format(
                "InvalidSearchException{code=%s, query='%s', message='%s'}",
                errorCode, query != null ? query : "null", getMessage()
        );
    }
}