package com.pricepulse.services;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pricepulse.config.AppConfig;
import com.pricepulse.exceptions.ApiRequestException;
import com.pricepulse.exceptions.JsonDataException;
import com.pricepulse.models.Product;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ApifyApiService implements ApiService {

    private static final String IN_STOCK = "In Stock";
    private static final String OUT_OF_STOCK = "Out of Stock";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(AppConfig.API_TIMEOUT_SECONDS))
            .build();
    private final Gson gson = new Gson();

    @Override
    public List<Product> searchProducts(String query)
            throws ApiRequestException, JsonDataException {
        String cleanedQuery = query == null ? "" : query.trim();
        if (cleanedQuery.isBlank()) return List.of();

        String token = resolveToken();
        if (token.isBlank()) {
            throw new ApiRequestException("Apify API token is missing.", null);
        }

        List<Product> allProducts = new ArrayList<>();
        List<String> failures = new ArrayList<>();

        for (ActorTarget target : actorTargets(cleanedQuery)) {
            try {
                allProducts.addAll(fetchFromActor(target, cleanedQuery, token));
            } catch (Exception ex) {
                failures.add(target.sourceName + ": " + ex.getMessage());
            }
        }

        List<Product> uniqueProducts = dedupe(allProducts);
        if (!uniqueProducts.isEmpty()) {
            return uniqueProducts.stream()
                    .limit(AppConfig.MAX_RESULTS_PER_SOURCE * 4L)
                    .toList();
        }

        String message = failures.isEmpty()
                ? "Apify returned no products."
                : "Apify returned no products. " + String.join(" | ", failures);
        throw new ApiRequestException(message, null);
    }

    private List<Product> fetchFromActor(ActorTarget target, String query, String token)
            throws IOException, InterruptedException, ApiRequestException, JsonDataException {
        String endpoint = buildEndpoint(target.actorId, token);
        String inputJson = gson.toJson(target.input);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(AppConfig.API_TIMEOUT_SECONDS + 45L))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(inputJson))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiRequestException("API returned status " + response.statusCode()
                    + " for " + target.sourceName, null);
        }

        JsonDataException.validateJsonString(response.body(), target.sourceName);
        JsonElement root = JsonParser.parseString(response.body());
        JsonArray items = extractItemsArray(root);

        List<Product> products = new ArrayList<>();
        for (JsonElement item : items) {
            if (item != null && item.isJsonObject()) {
                Product product = mapProduct(item.getAsJsonObject(), target.sourceName, query);
                if (product != null) products.add(product);
            }
        }
        return products;
    }

    private String buildEndpoint(String actorId, String token) {
        String normalizedActorId = normalizeActorId(actorId);
        String encodedToken = URLEncoder.encode(token, StandardCharsets.UTF_8);
        int timeout = Math.max(30, AppConfig.API_TIMEOUT_SECONDS + 45);
        return AppConfig.APIFY_BASE_URL
                + normalizedActorId
                + "/run-sync-get-dataset-items?token="
                + encodedToken
                + "&timeout="
                + timeout;
    }

    private String normalizeActorId(String actorId) {
        return safe(actorId)
                .trim()
                .replace("/", "~");
    }

    private String resolveToken() {
        String envToken = System.getenv("APIFY_API_TOKEN");
        if (envToken != null && !envToken.isBlank()) return envToken.trim();
        return safe(AppConfig.APIFY_API_TOKEN).trim();
    }

    private List<ActorTarget> actorTargets(String query) {
        List<ActorTarget> targets = new ArrayList<>();
        targets.add(new ActorTarget("Amazon", AppConfig.ACTOR_AMAZON, amazonInput(query)));
        if (AppConfig.APIFY_SEARCH_ALL_MARKETPLACES) {
            targets.add(new ActorTarget("Daraz", AppConfig.ACTOR_DARAZ, darazInput(query)));
            targets.add(new ActorTarget("Alibaba", AppConfig.ACTOR_ALIBABA, alibabaInput(query)));
            targets.add(new ActorTarget("Flipkart", AppConfig.ACTOR_FLIPKART, flipkartInput(query)));
        }
        return targets.stream()
                .filter(target -> target.actorId != null && !target.actorId.isBlank())
                .toList();
    }

    private JsonObject amazonInput(String query) {
        JsonObject input = new JsonObject();
        JsonArray urls = new JsonArray();
        JsonObject url = new JsonObject();
        url.addProperty("url", "https://www.amazon.com/s?k=" + urlEncode(query));
        urls.add(url);

        input.add("categoryOrProductUrls", urls);
        input.addProperty("maxItemsPerStartUrl", AppConfig.MAX_RESULTS_PER_SOURCE);
        input.addProperty("maxSearchPagesPerStartUrl", 1);
        input.addProperty("scrapeProductDetails", false);
        input.addProperty("useCaptchaSolver", false);
        input.addProperty("countryCode", "US");
        input.addProperty("language", "en");
        return input;
    }

    private JsonObject alibabaInput(String query) {
        JsonObject input = searchUrlInput("https://www.alibaba.com/trade/search?SearchText=" + urlEncode(query));
        input.addProperty("query", query);
        input.addProperty("maxItems", AppConfig.MAX_RESULTS_PER_SOURCE);
        return input;
    }

    private JsonObject darazInput(String query) {
        JsonObject input = new JsonObject();
        input.addProperty("scrape_type", "search");
        input.addProperty("search", query);
        input.addProperty("country", "bd");
        input.addProperty("sort_by", "relevance");
        input.addProperty("max_products", AppConfig.MAX_RESULTS_PER_SOURCE);
        input.addProperty("get_reviews", false);
        input.addProperty("max_reviews_per_product", 0);

        JsonObject proxy = new JsonObject();
        proxy.addProperty("useApifyProxy", true);
        input.add("proxy_config", proxy);
        return input;
    }

    private JsonObject flipkartInput(String query) {
        JsonObject input = new JsonObject();
        input.addProperty("searchQuery", query);
        input.addProperty("categoryUrl", "");
        input.addProperty("maxProducts", AppConfig.MAX_RESULTS_PER_SOURCE);
        input.addProperty("minPrice", 0);
        input.addProperty("maxPrice", 0);
        input.addProperty("minRating", 0);
        input.addProperty("sortBy", "relevance");
        return input;
    }

    private JsonObject searchUrlInput(String searchUrl) {
        JsonObject input = new JsonObject();
        JsonArray urls = new JsonArray();
        JsonObject url = new JsonObject();
        url.addProperty("url", searchUrl);
        urls.add(url);

        input.add("startUrls", urls);
        input.addProperty("maxItems", AppConfig.MAX_RESULTS_PER_SOURCE);
        input.addProperty("maxResults", AppConfig.MAX_RESULTS_PER_SOURCE);

        JsonObject proxy = new JsonObject();
        proxy.addProperty("useApifyProxy", true);
        input.add("proxyConfiguration", proxy);
        return input;
    }

    private JsonArray extractItemsArray(JsonElement root) {
        if (root == null || root.isJsonNull()) return new JsonArray();
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (!root.isJsonObject()) return new JsonArray();

        JsonObject object = root.getAsJsonObject();
        for (String key : List.of("items", "data", "results", "products")) {
            JsonElement value = object.get(key);
            if (value != null && value.isJsonArray()) return value.getAsJsonArray();
        }
        return new JsonArray();
    }

    private Product mapProduct(JsonObject item, String sourceName, String query) {
        String title = firstString(item,
                "title", "name", "productName", "productTitle", "itemName", "displayName",
                "product_title", "product_name");
        if (title.isBlank()) return null;

        double currentPrice = firstNumber(item,
                "price", "currentPrice", "discountedPrice", "salePrice", "finalPrice",
                "priceValue", "priceAmount", "minPrice", "current_price", "sale_price",
                "sellingPrice", "selling_price");
        double originalPrice = firstNumber(item,
                "originalPrice", "listPrice", "mrp", "wasPrice", "regularPrice",
                "oldPrice", "strikePrice", "original_price", "list_price", "maximumRetailPrice");

        if (currentPrice <= 0) currentPrice = nestedNumber(item, "price", "value", "amount", "raw");
        if (originalPrice <= 0) originalPrice = nestedNumber(item, "listPrice", "value", "amount", "raw");
        if (currentPrice <= 0) return null;

        boolean hasDiscount = originalPrice > currentPrice;
        double regularPrice = hasDiscount ? originalPrice : currentPrice;
        double discountedPrice = hasDiscount ? currentPrice : 0.0;
        double discountPercent = hasDiscount
                ? ((originalPrice - currentPrice) / originalPrice) * 100.0
                : firstNumber(item, "discount", "discountPercentage", "discountPercent");

        Product product = new Product(
                title,
                regularPrice,
                firstCurrency(item),
                firstString(item, "url", "productUrl", "productURL", "link", "productLink", "itemUrl",
                        "product_url", "productLinkHref"),
                firstNumber(item, "rating", "stars", "score", "averageRating", "ratingValue"),
                originalPrice,
                discountedPrice,
                Math.max(0, discountPercent),
                inferCategory(title, query),
                firstString(item, "brand", "manufacturer", "sellerName", "seller_name"),
                availability(item),
                sourceName
        );

        product.setImageUrl(firstString(item, "image", "imageUrl", "thumbnail", "thumbnailUrl",
                "mainImage", "image_url", "productImage"));
        product.setReviewCount((int) Math.round(firstNumber(item,
                "reviewCount", "reviewsCount", "numberOfReviews", "ratingsTotal",
                "ratingCount", "rating_count", "reviews")));
        return product;
    }

    private String firstCurrency(JsonObject item) {
        String currency = firstString(item, "currency", "currencyCode", "priceCurrency");
        if (!currency.isBlank()) return currency;

        JsonElement price = item.get("price");
        if (price != null && price.isJsonObject()) {
            String nested = firstString(price.getAsJsonObject(), "currency", "currencyCode", "symbol");
            if (!nested.isBlank()) return nested;
        }
        return "USD";
    }

    private String availability(JsonObject item) {
        String stockText = firstString(item,
                "availability", "stock", "stockStatus", "delivery", "availabilityText");
        if (!stockText.isBlank()) {
            String lower = stockText.toLowerCase(Locale.ROOT);
            if (lower.contains("out of stock") || lower.contains("unavailable")) return OUT_OF_STOCK;
            return IN_STOCK;
        }

        Boolean inStock = firstBoolean(item, "inStock", "isInStock", "available", "isAvailable");
        if (inStock != null) return inStock ? IN_STOCK : OUT_OF_STOCK;
        return IN_STOCK;
    }

    private String inferCategory(String title, String query) {
        String text = (safe(title) + " " + safe(query)).toLowerCase(Locale.ROOT);
        if (text.contains("phone") || text.contains("iphone") || text.contains("galaxy")) return "Phone";
        if (text.contains("book") || text.contains("isbn")) return "Book";
        if (text.contains("laptop") || text.contains("macbook") || text.contains("notebook")) return "Laptop";
        return "Product";
    }

    private List<Product> dedupe(List<Product> products) {
        Map<String, Product> unique = new LinkedHashMap<>();
        for (Product product : products) {
            String key = safe(product.getProductUrl());
            if (key.isBlank()) {
                key = safe(product.getSource()) + "|" + safe(product.getTitle()).toLowerCase(Locale.ROOT);
            }
            unique.putIfAbsent(key, product);
        }
        return new ArrayList<>(unique.values());
    }

    private String firstString(JsonObject object, String... keys) {
        for (String key : keys) {
            JsonElement value = object.get(key);
            String text = stringValue(value);
            if (!text.isBlank()) return text;
        }
        return "";
    }

    private String stringValue(JsonElement value) {
        if (value == null || value.isJsonNull()) return "";
        if (value.isJsonPrimitive()) return value.getAsString().trim();
        if (value.isJsonObject()) {
            JsonObject object = value.getAsJsonObject();
            for (String key : List.of("text", "value", "raw", "displayValue", "name", "url")) {
                String nested = stringValue(object.get(key));
                if (!nested.isBlank()) return nested;
            }
        }
        return "";
    }

    private double firstNumber(JsonObject object, String... keys) {
        for (String key : keys) {
            double value = numberValue(object.get(key));
            if (value > 0) return value;
        }
        return 0.0;
    }

    private double nestedNumber(JsonObject object, String parent, String... children) {
        JsonElement parentElement = object.get(parent);
        if (parentElement == null || !parentElement.isJsonObject()) return 0.0;
        return firstNumber(parentElement.getAsJsonObject(), children);
    }

    private double numberValue(JsonElement value) {
        if (value == null || value.isJsonNull()) return 0.0;
        try {
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                return value.getAsDouble();
            }
            String text = stringValue(value)
                    .replace(",", "")
                    .replaceAll("[^0-9.]", "");
            if (text.isBlank()) return 0.0;
            int firstDot = text.indexOf('.');
            if (firstDot >= 0) {
                int secondDot = text.indexOf('.', firstDot + 1);
                if (secondDot >= 0) text = text.substring(0, secondDot);
            }
            return Double.parseDouble(text);
        } catch (Exception ignored) {
            return 0.0;
        }
    }

    private Boolean firstBoolean(JsonObject object, String... keys) {
        for (String key : keys) {
            JsonElement value = object.get(key);
            if (value == null || value.isJsonNull()) continue;
            try {
                if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
                    return value.getAsBoolean();
                }
                String text = stringValue(value).toLowerCase(Locale.ROOT);
                if (List.of("true", "yes", "1", "available", "in stock").contains(text)) return true;
                if (List.of("false", "no", "0", "unavailable", "out of stock").contains(text)) return false;
            } catch (Exception ignored) {
                // Try the next possible field.
            }
        }
        return null;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(Objects.toString(value, ""), StandardCharsets.UTF_8);
    }

    private static final class ActorTarget {
        private final String sourceName;
        private final String actorId;
        private final JsonObject input;

        private ActorTarget(String sourceName, String actorId, JsonObject input) {
            this.sourceName = sourceName;
            this.actorId = actorId;
            this.input = input;
        }
    }
}
