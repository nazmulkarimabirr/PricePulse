package com.pricepulse.services;

import com.pricepulse.config.AppConfig;
import com.pricepulse.models.BookProduct;
import com.pricepulse.models.LaptopProduct;
import com.pricepulse.models.PhoneProduct;
import com.pricepulse.models.Product;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CacheService - Manages on-disk caching of product search results.
 *
 * Each search query is mapped to a JSON file in the cache directory.
 * The filename is derived from the query by replacing all non-alphanumeric
 * characters with underscores, e.g. "macbook pro" → "macbook_pro.json".
 *
 * Cache directory layout (from AppConfig.CACHE_DIR = "data/cache/"):
 *   data/cache/
 *     macbook_pro.json
 *     samsung_galaxy_s24.json
 *     ...
 *
 * Polymorphism problem solved:
 *   Gson cannot deserialize abstract subclasses (LaptopProduct, PhoneProduct,
 *   BookProduct) from a List<Product> without a type hint. This class uses a
 *   custom Gson instance that writes a "__type" discriminator field into each
 *   JSON object and reads it back on deserialization. This preserves all
 *   subclass-specific fields (processor, ram, screenSize, author, isbn, etc.).
 *
 * OOP concepts demonstrated:
 *   - Encapsulation : all file path logic and Gson config are private
 *   - Abstraction   : callers use query strings, never file paths or Gson
 *   - Polymorphism  : LaptopProduct / PhoneProduct / BookProduct round-trip
 *                     correctly through JSON
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.1.0
 */
public class CacheService {

    // ─── Constants ────────────────────────────────────────────────────────────

    /**
     * How many hours a cache file is considered fresh.
     * After this, isCacheStale() returns true and callers should re-scrape.
     * 24 hours is a sensible default for e-commerce price data.
     */
    private static final long CACHE_STALE_HOURS = 24;

    /**
     * The discriminator field name written into every cached JSON object.
     * Used by the custom Gson instance to reconstruct the correct subclass.
     * Example value: "com.pricepulse.models.LaptopProduct"
     */
    private static final String TYPE_FIELD = "__type";

    // ─── Custom Gson for Polymorphic Product Serialization ────────────────────

    /**
     * A custom Gson instance that handles the Product class hierarchy.
     *
     * The standard Gson (in JsonUtils) is fine for User and SearchHistoryEntry
     * because those are not polymorphic. But a List<Product> can contain
     * LaptopProduct, PhoneProduct, BookProduct, and plain Product objects —
     * standard Gson loses all subclass fields on deserialization.
     *
     * This instance writes a "__type" discriminator into each object and uses
     * it to reconstruct the correct subclass on read-back.
     *
     * Example serialized laptop entry:
     * {
     *   "__type": "com.pricepulse.models.LaptopProduct",
     *   "processor": "Intel Core i9-13980HX",
     *   "ram": "16GB DDR5",
     *   ...all base Product fields...
     * }
     */
    private static final Gson PRODUCT_GSON = buildProductGson();

    private static Gson buildProductGson() {
        // RuntimeTypeAdapterFactory is the standard Gson solution for
        // serializing/deserializing a polymorphic type hierarchy.
        // It is bundled with gson-extras or can be copied inline.
        // If your project does NOT have gson-extras on the classpath,
        // use the manual fallback buildProductGsonManual() below instead.
        try {
            // Attempt to use RuntimeTypeAdapterFactory (gson-extras)
            Class<?> factoryClass = Class.forName(
                    "com.google.gson.typeadapters.RuntimeTypeAdapterFactory");

            Object factory = factoryClass
                    .getMethod("of", Class.class, String.class)
                    .invoke(null, Product.class, TYPE_FIELD);

            factory = factoryClass.getMethod("registerSubtype", Class.class, String.class)
                    .invoke(factory, LaptopProduct.class, "Laptop");
            factory = factoryClass.getMethod("registerSubtype", Class.class, String.class)
                    .invoke(factory, PhoneProduct.class, "Phone");
            factory = factoryClass.getMethod("registerSubtype", Class.class, String.class)
                    .invoke(factory, BookProduct.class, "Book");
            factory = factoryClass.getMethod("registerSubtype", Class.class, String.class)
                    .invoke(factory, Product.class, "Product");

            return new GsonBuilder()
                    .setPrettyPrinting()
                    .serializeNulls()
                    .registerTypeAdapterFactory(
                            (com.google.gson.TypeAdapterFactory) factory)
                    .create();

        } catch (Exception ignored) {
            // gson-extras not available — fall back to the manual adapter
            return buildProductGsonManual();
        }
    }

    /**
     * Manual fallback Gson that uses a custom TypeAdapter for Product.
     *
     * Writes __type as the first field during serialization so it is always
     * present when reading back. Dispatches to the correct subclass constructor
     * during deserialization by reading __type first.
     *
     * This works without any extra Gson dependency.
     */
    private static Gson buildProductGsonManual() {
        return new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .registerTypeHierarchyAdapter(Product.class, new ProductTypeAdapter())
                .create();
    }

    // =========================================================================
    //  PUBLIC API — WRITE
    // =========================================================================

    /**
     * Serializes a list of products to a cache file for the given query.
     *
     * Subclass fields (processor, ram, screenSize, author, isbn, etc.) are
     * preserved because this method uses the polymorphism-aware PRODUCT_GSON.
     *
     * @param query    the search term used to derive the cache filename
     * @param products the list of products to cache; must not be null
     * @throws IOException if the file cannot be written
     */
    public void saveToCache(String query, List<Product> products) throws IOException {
        if (query == null || query.isBlank()) return;
        if (products == null)
            throw new IllegalArgumentException("products list must not be null");

        ensureCacheDirExists();

        String filePath = getCacheFilePath(query);
        try (Writer writer = new BufferedWriter(new FileWriter(filePath))) {
            PRODUCT_GSON.toJson(products, writer);
        }
    }

    // =========================================================================
    //  PUBLIC API — READ
    // =========================================================================

    /**
     * Deserializes the cached product list for the given query.
     *
     * Returns an empty list (never null) if no cache file exists.
     * Subclass-specific fields are restored correctly because the file was
     * written with the polymorphism-aware PRODUCT_GSON.
     *
     * @param query the search term to look up
     * @return the cached product list, or an empty list if not cached
     * @throws IOException if the file exists but cannot be read or is malformed
     */
    public List<Product> loadFromCache(String query) throws IOException {
        if (query == null || query.isBlank()) return new ArrayList<>();

        Path cacheFile = Paths.get(getCacheFilePath(query));
        if (!Files.exists(cacheFile)) return new ArrayList<>();   // not null — never

        try (Reader reader = new BufferedReader(new FileReader(cacheFile.toFile()))) {
            Type listType = new TypeToken<List<Product>>() {}.getType();
            List<Product> products = PRODUCT_GSON.fromJson(reader, listType);
            return products != null ? products : new ArrayList<>();

        } catch (JsonSyntaxException e) {
            // Corrupt cache — delete it so a fresh scrape runs next time
            Files.deleteIfExists(cacheFile);
            throw new IOException(
                    "Corrupt cache for query '" + query + "' — deleted. " + e.getMessage(), e);
        }
    }

    // =========================================================================
    //  PUBLIC API — QUERY
    // =========================================================================

    /**
     * Returns true if a cache file exists for the given query.
     *
     * @param query the search term to check
     * @return true if a cache file is present on disk
     */
    public boolean cacheExists(String query) {
        if (query == null || query.isBlank()) return false;
        return Files.exists(Paths.get(getCacheFilePath(query)));
    }

    /**
     * Returns true if the cache for the given query is older than
     * {@value #CACHE_STALE_HOURS} hours.
     *
     * DashboardScreen should call this before loadFromCache() and re-scrape
     * if the result is true — price data goes stale quickly.
     *
     * Returns true (treat as stale) if the file doesn't exist.
     *
     * @param query the search term to check
     * @return true if the cache is missing or older than CACHE_STALE_HOURS
     */
    public boolean isCacheStale(String query) {
        if (query == null || query.isBlank()) return true;

        Path cacheFile = Paths.get(getCacheFilePath(query));
        if (!Files.exists(cacheFile)) return true;

        try {
            BasicFileAttributes attrs =
                    Files.readAttributes(cacheFile, BasicFileAttributes.class);
            Instant lastModified = attrs.lastModifiedTime().toInstant();
            long hoursOld = ChronoUnit.HOURS.between(lastModified, Instant.now());
            return hoursOld >= CACHE_STALE_HOURS;

        } catch (IOException e) {
            System.err.println("[CacheService] Could not read file attributes: " + e.getMessage());
            return true; // treat as stale on any error
        }
    }

    /**
     * Returns the full file path that would be used for the given query's cache.
     * HistoryService stores this path in SearchHistoryEntry.cacheFile so the
     * dashboard can load cached results directly from the history panel.
     *
     * Example: "macbook pro" → "data/cache/macbook_pro.json"
     *
     * @param query the search term
     * @return the absolute-ish cache file path string
     */
    public String getCacheFilePath(String query) {
        return AppConfig.CACHE_DIR + sanitizeQuery(query);
    }

    /**
     * Returns the filenames of all .json files in the cache directory.
     * DashboardScreen can show these as "cached searches" in a dropdown.
     *
     * @return list of cached filenames (e.g. ["macbook_pro.json", ...]);
     *         empty list if the cache directory doesn't exist or is empty
     */
    public List<String> listCachedQueries() {
        Path cacheDir = Paths.get(AppConfig.CACHE_DIR);
        if (!Files.exists(cacheDir)) return new ArrayList<>();

        try {
            return Files.list(cacheDir)
                    .filter(p -> p.toString().endsWith(".json"))
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .collect(Collectors.toList());

        } catch (IOException e) {
            System.err.println("[CacheService] Could not list cache dir: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // =========================================================================
    //  PUBLIC API — DELETE
    // =========================================================================

    /**
     * Deletes the cache file for the given query if it exists.
     * Called when the user explicitly clears a cached search result.
     *
     * @param query the search term whose cache should be deleted
     * @return true if the file was deleted; false if it didn't exist
     */
    public boolean deleteCache(String query) {
        if (query == null || query.isBlank()) return false;

        try {
            return Files.deleteIfExists(Paths.get(getCacheFilePath(query)));
        } catch (IOException e) {
            System.err.println("[CacheService] Could not delete cache for '"
                    + query + "': " + e.getMessage());
            return false;
        }
    }

    /**
     * Deletes ALL cache files in the cache directory.
     * Called from the dashboard's "Clear All Cache" option.
     *
     * @return the number of files successfully deleted
     */
    public int clearAllCache() {
        Path cacheDir = Paths.get(AppConfig.CACHE_DIR);
        if (!Files.exists(cacheDir)) return 0;

        int deleted = 0;
        try {
            List<Path> files = Files.list(cacheDir)
                    .filter(p -> p.toString().endsWith(".json"))
                    .collect(Collectors.toList());

            for (Path file : files) {
                try {
                    Files.deleteIfExists(file);
                    deleted++;
                } catch (IOException e) {
                    System.err.println("[CacheService] Could not delete: "
                            + file.getFileName() + " — " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[CacheService] Could not list cache dir: " + e.getMessage());
        }
        return deleted;
    }

    // =========================================================================
    //  PRIVATE — HELPERS
    // =========================================================================

    /**
     * Converts a raw query string into a safe filename.
     * Replaces every non-alphanumeric character with an underscore,
     * collapses consecutive underscores, trims leading/trailing underscores,
     * and appends ".json".
     *
     * Examples:
     *   "macbook pro"        → "macbook_pro.json"
     *   "Samsung Galaxy S24" → "samsung_galaxy_s24.json"
     *   "C++ programming"    → "c_programming.json"
     */
    private String sanitizeQuery(String query) {
        return query
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")   // non-alphanumeric → underscore
                .replaceAll("_+", "_")            // collapse consecutive underscores
                .replaceAll("^_|_$", "")          // trim leading / trailing underscores
                + ".json";
    }

    /** Creates the cache directory if it doesn't already exist. */
    private void ensureCacheDirExists() throws IOException {
        Path cacheDir = Paths.get(AppConfig.CACHE_DIR);
        if (!Files.exists(cacheDir)) {
            Files.createDirectories(cacheDir);
        }
    }

    // =========================================================================
    //  INNER CLASS — Manual Polymorphic Type Adapter
    // =========================================================================

    /**
     * A Gson TypeAdapter that handles the Product class hierarchy without
     * requiring the gson-extras library.
     *
     * Serialization  : writes __type as the first field, then all product fields.
     * Deserialization: reads __type to pick the right subclass, then reads fields.
     *
     * This ensures LaptopProduct.processor, PhoneProduct.screenSize,
     * BookProduct.author etc. survive a full cache round-trip.
     */
    private static final class ProductTypeAdapter
            extends com.google.gson.TypeAdapter<Product> {

        // Inner Gson for delegating field serialization (no type adapter to avoid loops)
        private static final Gson DELEGATE = new GsonBuilder()
                .serializeNulls()
                .create();

        @Override
        public void write(com.google.gson.stream.JsonWriter out, Product product)
                throws IOException {
            if (product == null) { out.nullValue(); return; }

            // Determine the type label to write
            String typeLabel;
            if      (product instanceof LaptopProduct) typeLabel = "Laptop";
            else if (product instanceof PhoneProduct)  typeLabel = "Phone";
            else if (product instanceof BookProduct)   typeLabel = "Book";
            else                                       typeLabel = "Product";

            // Serialize using the concrete class so all subclass fields are included
            com.google.gson.JsonObject obj =
                    DELEGATE.toJsonTree(product, product.getClass()).getAsJsonObject();
            obj.addProperty(TYPE_FIELD, typeLabel);

            // Stream the enriched object to the writer
            out.beginObject();
            out.name(TYPE_FIELD);
            out.value(typeLabel);
            for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry
                    : obj.entrySet()) {
                if (entry.getKey().equals(TYPE_FIELD)) continue; // already written
                out.name(entry.getKey());
                DELEGATE.toJson(entry.getValue(), out);
            }
            out.endObject();
        }

        @Override
        public Product read(com.google.gson.stream.JsonReader in) throws IOException {
            if (in.peek() == com.google.gson.stream.JsonToken.NULL) {
                in.nextNull();
                return null;
            }

            // Parse the whole object into a JsonObject first so we can read
            // __type without consuming the stream twice
            com.google.gson.JsonObject obj =
                    DELEGATE.fromJson(in, com.google.gson.JsonObject.class);

            String typeLabel = obj.has(TYPE_FIELD)
                    ? obj.get(TYPE_FIELD).getAsString()
                    : "Product";

            // Remove the discriminator before delegating to the real class
            obj.remove(TYPE_FIELD);

            return switch (typeLabel) {
                case "Laptop"  -> DELEGATE.fromJson(obj, LaptopProduct.class);
                case "Phone"   -> DELEGATE.fromJson(obj, PhoneProduct.class);
                case "Book"    -> DELEGATE.fromJson(obj, BookProduct.class);
                default        -> DELEGATE.fromJson(obj, Product.class);
            };
        }
    }
}