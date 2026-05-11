package com.pricepulse.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * JsonUtils - Utility class for reading and writing JSON files via Gson.
 *
 * All methods are static — this class is never instantiated.
 * Gson is configured once as a shared constant with pretty-printing enabled
 * so all saved JSON files are human-readable.
 *
 * Supported operations:
 *   - writeListToFile   : serialize a List<T> to a JSON array file
 *   - readListFromFile  : deserialize a JSON array file into a List<T>
 *   - writeObjectToFile : serialize a single object to a JSON file
 *   - readObjectFromFile: deserialize a single object from a JSON file
 *
 * Error handling policy:
 *   - IOException        → re-thrown to the caller (they decide how to handle)
 *   - JsonSyntaxException→ re-thrown as IOException with a descriptive message
 *   - Null inputs        → throw IllegalArgumentException immediately
 *
 * OOP concepts demonstrated:
 *   - Abstraction : callers never touch Gson or FileReader/FileWriter directly
 *   - Utility class pattern: private constructor prevents instantiation
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.1.0
 */
public final class JsonUtils {

    // ─── Shared Gson Instance ─────────────────────────────────────────────────

    /**
     * Single shared Gson instance, configured with pretty-printing.
     *
     * Pretty-printing makes users.json and history.json readable
     * in any text editor — important for debugging and grading.
     *
     * serializeNulls() ensures fields like email (which may be null)
     * are still written to the file so Gson can deserialize them later.
     */
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .serializeNulls()
            .create();

    /** Prevent instantiation — this is a static utility class. */
    private JsonUtils() {}

    // =========================================================================
    //  LIST OPERATIONS
    // =========================================================================

    /**
     * Serializes a list of objects to a JSON array file.
     *
     * The file is created if it doesn't exist; overwritten if it does.
     * The output is pretty-printed for human readability.
     *
     * @param filePath the path to write to (e.g. "data/users.json")
     * @param list     the list to serialize; must not be null
     * @param <T>      the element type
     * @throws IllegalArgumentException if filePath or list is null
     * @throws IOException              if the file cannot be written
     */
    public static <T> void writeListToFile(String filePath, List<T> list)
            throws IOException {
        requireNonNull(filePath, "filePath");
        requireNonNull(list,     "list");

        try (Writer writer = new BufferedWriter(new FileWriter(filePath))) {
            GSON.toJson(list, writer);
        }
    }

    /**
     * Deserializes a JSON array file into a typed List.
     *
     * Returns an empty list (never null) if:
     *   - the file does not exist
     *   - the file is empty
     *   - the JSON root is null
     *
     * @param filePath the path to read from (e.g. "data/users.json")
     * @param clazz    the element class, e.g. User.class
     * @param <T>      the element type
     * @return a non-null List<T>, possibly empty
     * @throws IllegalArgumentException if filePath or clazz is null
     * @throws IOException              if the file cannot be read or is malformed JSON
     */
    public static <T> List<T> readListFromFile(String filePath, Class<T> clazz)
            throws IOException {
        requireNonNull(filePath, "filePath");
        requireNonNull(clazz,   "clazz");

        File file = new File(filePath);
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        try (Reader reader = new BufferedReader(new FileReader(file))) {
            Type listType = TypeToken.getParameterized(List.class, clazz).getType();
            List<T> data  = GSON.fromJson(reader, listType);
            return data != null ? data : new ArrayList<>();

        } catch (JsonSyntaxException e) {
            // Wrap so the caller gets a single IOException type to handle,
            // with a message that clearly identifies the bad file.
            throw new IOException(
                    "Malformed JSON in file: " + filePath + " — " + e.getMessage(), e);
        }
    }

    // =========================================================================
    //  SINGLE OBJECT OPERATIONS
    // =========================================================================

    /**
     * Serializes a single object to a JSON file.
     *
     * The file is created if it doesn't exist; overwritten if it does.
     *
     * @param filePath the path to write to
     * @param object   the object to serialize; must not be null
     * @param <T>      the object type
     * @throws IllegalArgumentException if filePath or object is null
     * @throws IOException              if the file cannot be written
     */
    public static <T> void writeObjectToFile(String filePath, T object)
            throws IOException {
        requireNonNull(filePath, "filePath");
        requireNonNull(object,   "object");

        try (Writer writer = new BufferedWriter(new FileWriter(filePath))) {
            GSON.toJson(object, writer);
        }
    }

    /**
     * Deserializes a single object from a JSON file.
     *
     * Returns null if the file does not exist or is empty.
     *
     * @param filePath the path to read from
     * @param clazz    the target class, e.g. AppSettings.class
     * @param <T>      the object type
     * @return the deserialized object, or null if the file is absent/empty
     * @throws IllegalArgumentException if filePath or clazz is null
     * @throws IOException              if the file cannot be read or is malformed JSON
     */
    public static <T> T readObjectFromFile(String filePath, Class<T> clazz)
            throws IOException {
        requireNonNull(filePath, "filePath");
        requireNonNull(clazz,   "clazz");

        File file = new File(filePath);
        if (!file.exists() || file.length() == 0) {
            return null;
        }

        try (Reader reader = new BufferedReader(new FileReader(file))) {
            return GSON.fromJson(reader, clazz);

        } catch (JsonSyntaxException e) {
            throw new IOException(
                    "Malformed JSON in file: " + filePath + " — " + e.getMessage(), e);
        }
    }

    // =========================================================================
    //  CONVENIENCE UTILITIES
    // =========================================================================

    /**
     * Serializes any object to a pretty-printed JSON string.
     * Useful for logging or debugging without writing to disk.
     *
     * @param object the object to serialize
     * @return a formatted JSON string, or "null" if object is null
     */
    public static String toJson(Object object) {
        return GSON.toJson(object);
    }

    /**
     * Deserializes a JSON string into an object of the given class.
     * Useful for testing or processing API responses.
     *
     * @param json  the JSON string to parse
     * @param clazz the target class
     * @param <T>   the object type
     * @return the deserialized object
     * @throws IOException if the JSON is malformed
     */
    public static <T> T fromJson(String json, Class<T> clazz) throws IOException {
        requireNonNull(json,  "json");
        requireNonNull(clazz, "clazz");
        try {
            return GSON.fromJson(json, clazz);
        } catch (JsonSyntaxException e) {
            throw new IOException("Malformed JSON string: " + e.getMessage(), e);
        }
    }

    /**
     * Returns true if the given file exists and contains at least one character.
     * Helps callers skip a read attempt on obviously empty files.
     *
     * @param filePath the path to check
     * @return true if the file exists and is non-empty
     */
    public static boolean fileExistsAndNonEmpty(String filePath) {
        if (filePath == null || filePath.isBlank()) return false;
        File file = new File(filePath);
        return file.exists() && file.length() > 0;
    }

    // =========================================================================
    //  PRIVATE — VALIDATION HELPER
    // =========================================================================

    /**
     * Throws IllegalArgumentException if value is null.
     * Keeps the null-check one-liner at each method entry point clean.
     */
    private static void requireNonNull(Object value, String paramName) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "[JsonUtils] Parameter '" + paramName + "' must not be null.");
        }
    }
}