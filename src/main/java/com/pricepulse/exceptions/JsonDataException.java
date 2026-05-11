package com.pricepulse.exceptions;

/**
 * JsonDataException — thrown when JSON data cannot be read, parsed, or written.
 *
 * Three places in PricePulse produce or consume JSON:
 *
 *   1. CacheService  — reads and writes product cache files (Gson)
 *   2. ApiService    — parses scraper / REST API responses (Gson)
 *   3. Product       — deserialized from cache via Gson (no-arg constructor)
 *
 * The original class had only one constructor (message + cause), which meant
 * all three failure modes looked identical to callers. This version adds error
 * codes so callers can react differently — e.g. DashboardScreen can silently
 * skip a corrupt cache entry but surface an API parse failure to the user.
 *
 * Usage examples:
 *
 *   // CacheService — file missing
 *   throw new JsonDataException(ErrorCode.FILE_NOT_FOUND, cachePath, ioEx);
 *
 *   // ApiService — Gson can't map a field
 *   throw new JsonDataException(ErrorCode.PARSE_ERROR, "price", gsonEx);
 *
 *   // CacheService — writing failed
 *   throw JsonDataException.writeFailed(cachePath, ioEx);
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 2.0.0
 */
public class JsonDataException extends Exception {

    // =========================================================================
    //  ERROR CODES
    // =========================================================================

    /**
     * Categorises every JSON failure mode in PricePulse.
     * Callers switch on these instead of comparing message strings.
     */
    public enum ErrorCode {

        /** JSON string or file is null, blank, or completely empty. */
        EMPTY_DATA(
                "Empty JSON Data",
                "No data was found to parse. The response or file may be empty."
        ),

        /** JSON is present but malformed — missing brackets, bad escapes, etc. */
        MALFORMED_JSON(
                "Malformed JSON",
                "The data could not be read because it is not valid JSON."
        ),

        /** JSON is valid but a required field is missing or null. */
        MISSING_FIELD(
                "Missing Required Field",
                "A required field is missing from the data."
        ),

        /** A field exists but its value has the wrong type (e.g. string where double expected). */
        TYPE_MISMATCH(
                "Field Type Mismatch",
                "A field in the data has an unexpected type."
        ),

        /** The cache file could not be found on disk. */
        FILE_NOT_FOUND(
                "Cache File Not Found",
                "The cache file does not exist or could not be located."
        ),

        /** The cache file exists but could not be read (permissions, lock, corruption). */
        FILE_READ_ERROR(
                "Cache Read Error",
                "The cache file could not be read. It may be corrupt or locked."
        ),

        /** JSON data could not be written to the cache file. */
        FILE_WRITE_ERROR(
                "Cache Write Error",
                "Product data could not be saved to the cache file."
        ),

        /** Gson successfully parsed JSON but produced a null or unusable object. */
        DESERIALIZATION_FAILED(
                "Deserialization Failed",
                "The data was parsed but could not be converted into a usable product."
        ),

        /** A catch-all for unexpected JSON-related failures. */
        UNEXPECTED_ERROR(
                "Unexpected JSON Error",
                "An unexpected error occurred while processing JSON data."
        );

        private final String title;
        private final String userMessage;

        ErrorCode(String title, String userMessage) {
            this.title       = title;
            this.userMessage = userMessage;
        }

        /** Short title suitable for log headers and error dialogs. */
        public String getTitle() { return title; }

        /** Plain-English message safe to show in the UI or logs. */
        public String getUserMessage() { return userMessage; }
    }

    // =========================================================================
    //  FIELDS
    // =========================================================================

    private final ErrorCode errorCode;

    /**
     * Context string that pinpoints where the error occurred.
     * For CacheService: the file path. For ApiService: the field name or endpoint.
     * May be null if not recorded.
     */
    private final String context;

    // =========================================================================
    //  CONSTRUCTORS
    // =========================================================================

    /**
     * Original constructor — preserved for full backward compatibility.
     * Defaults to UNEXPECTED_ERROR so existing catch blocks still compile.
     *
     * @param message detail message
     * @param cause   root cause
     */
    public JsonDataException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = ErrorCode.UNEXPECTED_ERROR;
        this.context   = null;
    }

    /**
     * Code-only constructor — uses the error code's built-in user message.
     * Use when there is no meaningful context string to attach.
     *
     * Example:
     *   throw new JsonDataException(ErrorCode.EMPTY_DATA);
     *
     * @param errorCode category of the failure
     */
    public JsonDataException(ErrorCode errorCode) {
        super(errorCode.getUserMessage());
        this.errorCode = errorCode;
        this.context   = null;
    }

    /**
     * Code + context constructor — the most useful form for CacheService and
     * ApiService, where knowing the file path or field name saves debug time.
     *
     * Example:
     *   throw new JsonDataException(ErrorCode.FILE_NOT_FOUND, "/cache/laptop.json");
     *
     * @param errorCode category of the failure
     * @param context   file path, field name, or endpoint that failed
     */
    public JsonDataException(ErrorCode errorCode, String context) {
        super(buildMessage(errorCode, context));
        this.errorCode = errorCode;
        this.context   = context;
    }

    /**
     * Full constructor — code, context, and root cause.
     * Use this in CacheService and ApiService catch blocks so the original
     * IOException / JsonSyntaxException stack trace is never lost.
     *
     * Example:
     *   throw new JsonDataException(ErrorCode.PARSE_ERROR, "price", gsonEx);
     *
     * @param errorCode category of the failure
     * @param context   file path, field name, or endpoint that failed
     * @param cause     the underlying exception (Gson, IO, etc.)
     */
    public JsonDataException(ErrorCode errorCode, String context, Throwable cause) {
        super(buildMessage(errorCode, context), cause);
        this.errorCode = errorCode;
        this.context   = context;
    }

    // =========================================================================
    //  ACCESSORS
    // =========================================================================

    /** Returns the error category — use this to drive different UI or retry logic. */
    public ErrorCode getErrorCode() { return errorCode; }

    /**
     * Returns the context string (file path, field name, endpoint), or null if
     * not recorded.
     */
    public String getContext() { return context; }

    /**
     * Returns the user-safe message from the error code.
     * Prefer this over getMessage() when building UI dialogs to avoid leaking
     * internal paths or stack details to the user.
     */
    public String getUserMessage() { return errorCode.getUserMessage(); }

    /**
     * Returns true if this exception represents a cache file I/O problem
     * (read, write, or missing). Callers can use this to decide whether to
     * silently rebuild the cache instead of surfacing an error to the user.
     *
     * Example in CacheService:
     *   } catch (JsonDataException ex) {
     *       if (ex.isCacheError()) rebuildCache();
     *       else throw ex;
     *   }
     */
    public boolean isCacheError() {
        return errorCode == ErrorCode.FILE_NOT_FOUND
                || errorCode == ErrorCode.FILE_READ_ERROR
                || errorCode == ErrorCode.FILE_WRITE_ERROR;
    }

    /**
     * Returns true if this exception represents a parse or deserialization
     * problem — meaning the data arrived but couldn't be understood.
     * Callers can use this to skip a single bad product without aborting the
     * whole result list.
     */
    public boolean isParseError() {
        return errorCode == ErrorCode.MALFORMED_JSON
                || errorCode == ErrorCode.MISSING_FIELD
                || errorCode == ErrorCode.TYPE_MISMATCH
                || errorCode == ErrorCode.DESERIALIZATION_FAILED;
    }

    // =========================================================================
    //  FACTORY METHODS
    // =========================================================================

    /**
     * Wraps an I/O failure reading a cache file.
     * Use in CacheService when Gson or FileReader throws on load.
     *
     * @param filePath the cache file path that failed
     * @param cause    the underlying IOException
     */
    public static JsonDataException readFailed(String filePath, Throwable cause) {
        return new JsonDataException(ErrorCode.FILE_READ_ERROR, filePath, cause);
    }

    /**
     * Wraps an I/O failure writing a cache file.
     * Use in CacheService when Gson or FileWriter throws on save.
     *
     * @param filePath the cache file path that failed
     * @param cause    the underlying IOException
     */
    public static JsonDataException writeFailed(String filePath, Throwable cause) {
        return new JsonDataException(ErrorCode.FILE_WRITE_ERROR, filePath, cause);
    }

    /**
     * Wraps a Gson parse failure from an API response or cache file.
     * Preserves the original JsonSyntaxException stack trace.
     *
     * @param context field name, endpoint, or file path where parsing failed
     * @param cause   the underlying Gson / parse exception
     */
    public static JsonDataException parseFailed(String context, Throwable cause) {
        return new JsonDataException(ErrorCode.MALFORMED_JSON, context, cause);
    }

    /**
     * Creates a MISSING_FIELD exception for the named field.
     * Use in ApiService when a required product field is absent from the response.
     *
     * @param fieldName the JSON field that was expected but not found
     */
    public static JsonDataException missingField(String fieldName) {
        return new JsonDataException(ErrorCode.MISSING_FIELD, fieldName);
    }

    /**
     * Creates a DESERIALIZATION_FAILED exception.
     * Use when Gson returns a non-null object but it fails Product validation
     * (e.g. null title, negative price).
     *
     * @param context description of what was being deserialized
     */
    public static JsonDataException deserializationFailed(String context) {
        return new JsonDataException(ErrorCode.DESERIALIZATION_FAILED, context);
    }

    // =========================================================================
    //  VALIDATION HELPER
    // =========================================================================

    /**
     * Validates a raw JSON string before passing it to Gson.
     * Call this at the top of any parse method in CacheService or ApiService
     * to catch the most common problems before Gson even runs.
     *
     * Example:
     *   JsonDataException.validateJsonString(rawJson, "laptop endpoint");
     *   Product p = gson.fromJson(rawJson, Product.class);
     *
     * @param json    the raw JSON string to validate
     * @param context description of the source (endpoint name, file path, etc.)
     * @throws JsonDataException if the string is null, blank, or clearly not JSON
     */
    public static void validateJsonString(String json, String context)
            throws JsonDataException {
        if (json == null || json.isBlank()) {
            throw new JsonDataException(ErrorCode.EMPTY_DATA, context);
        }
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            throw new JsonDataException(ErrorCode.MALFORMED_JSON, context);
        }
    }

    // =========================================================================
    //  PRIVATE HELPERS
    // =========================================================================

    private static String buildMessage(ErrorCode code, String context) {
        if (context == null || context.isBlank()) return code.getUserMessage();
        return code.getUserMessage() + " [context: " + context + "]";
    }

    // =========================================================================
    //  TOSTRING
    // =========================================================================

    @Override
    public String toString() {
        return String.format(
                "JsonDataException{code=%s, context='%s', message='%s'}",
                errorCode,
                context != null ? context : "null",
                getMessage()
        );
    }
}