package com.pricepulse.services;

import com.pricepulse.exceptions.ApiRequestException;
import com.pricepulse.exceptions.JsonDataException;
import com.pricepulse.models.BookProduct;
import com.pricepulse.models.LaptopProduct;
import com.pricepulse.models.PhoneProduct;
import com.pricepulse.models.Product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * MockApiService
 *
 * A realistic in-memory web-scraping stub. It keeps product data clean enough
 * for the dashboard, filters, charts, and ProductDetailsPanel to behave like
 * they are receiving scraped marketplace data.
 *
 * Updated for v2.0.0 — all three product subclasses now use their full
 * constructors so the catalogue carries complete spec data, and
 * buildSearchHaystack indexes every new field.
 */
public class MockApiService implements ApiService {

    private static final String USD          = "USD";
    private static final String IN_STOCK     = "In Stock";
    private static final String OUT_OF_STOCK = "Out of Stock";
    private static final int    MAX_RESULTS  = 24;

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "for", "with", "and", "or", "to", "of", "in",
            "product", "products", "item", "items", "search", "show", "find"
    ));

    private static final Set<String> DEAL_WORDS = new HashSet<>(Arrays.asList(
            "deal", "deals", "best", "top", "discount", "discounts", "sale", "offer", "offers"
    ));

    private static final Set<String> CHEAP_WORDS = new HashSet<>(Arrays.asList(
            "cheap", "budget", "affordable", "lowest", "low", "under"
    ));

    private static final Set<String> ALL_WORDS = new HashSet<>(Arrays.asList(
            "all", "everything", "catalogue", "catalog", "any"
    ));

    private static final List<Product> CATALOGUE = buildCatalogue();

    // =========================================================================
    //  PUBLIC API
    // =========================================================================

    @Override
    public List<Product> searchProducts(String query)
            throws ApiRequestException, JsonDataException {

        simulateScrapingLatency();

        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }

        List<String> rawTokens = tokenize(query);
        if (rawTokens.isEmpty()) {
            return Collections.emptyList();
        }

        boolean wantsAll   = rawTokens.stream().anyMatch(ALL_WORDS::contains);
        boolean wantsDeals = rawTokens.stream().anyMatch(DEAL_WORDS::contains);
        boolean wantsCheap = rawTokens.stream().anyMatch(CHEAP_WORDS::contains);

        List<String> searchTokens = rawTokens.stream()
                .filter(token -> !STOP_WORDS.contains(token))
                .filter(token -> !DEAL_WORDS.contains(token))
                .filter(token -> !CHEAP_WORDS.contains(token))
                .filter(token -> !ALL_WORDS.contains(token))
                .collect(Collectors.toList());

        if (wantsAll || searchTokens.isEmpty()) {
            return CATALOGUE.stream()
                    .sorted(productComparator(wantsDeals, wantsCheap))
                    .limit(MAX_RESULTS)
                    .collect(Collectors.toList());
        }

        String normalizedQuery = normalize(query);

        return CATALOGUE.stream()
                .map(product -> scoreProduct(product, normalizedQuery, searchTokens, wantsDeals, wantsCheap))
                .filter(match -> match.score > 0)
                .sorted(matchComparator(wantsDeals, wantsCheap))
                .limit(MAX_RESULTS)
                .map(match -> match.product)
                .collect(Collectors.toList());
    }

    // =========================================================================
    //  PRIVATE — LATENCY SIMULATION
    // =========================================================================

    private void simulateScrapingLatency() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(240, 461));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    // =========================================================================
    //  PRIVATE — SEARCH SCORING
    // =========================================================================

    private ProductMatch scoreProduct(Product product,
                                      String normalizedQuery,
                                      List<String> tokens,
                                      boolean wantsDeals,
                                      boolean wantsCheap) {
        String haystack = buildSearchHaystack(product);
        String title    = normalize(product.getTitle());
        String brand    = normalize(product.getBrand());
        String category = normalize(product.getCategory());
        String source   = normalize(product.getSource());

        int score        = 0;
        int matchedTokens = 0;

        if (!normalizedQuery.isBlank() && haystack.contains(normalizedQuery)) {
            score += 60;
        }

        for (String token : tokens) {
            int tokenScore = 0;

            if (title.contains(token))                          tokenScore += 35;
            if (brand.equals(token) || brand.contains(token))  tokenScore += 30;
            if (category.equals(token) || category.contains(token)) tokenScore += 25;
            if (source.equals(token) || source.contains(token)) tokenScore += 20;
            if (haystack.contains(token))                       tokenScore += 10;

            if (tokenScore > 0) {
                matchedTokens++;
                score += tokenScore;
            }
        }

        if (matchedTokens == tokens.size()) {
            score += 45;
        } else if (tokens.size() > 1 && matchedTokens == 0) {
            return new ProductMatch(product, 0);
        }

        double discount = getDiscountPercent(product);
        if (wantsDeals) score += (int) Math.round(discount * 2.0);
        if (wantsCheap) score += Math.max(0, 60 - (int) Math.round(product.getEffectivePrice() / 40.0));

        score += (int) Math.round(product.getRating() * 3.0);
        return new ProductMatch(product, score);
    }

    private Comparator<ProductMatch> matchComparator(boolean wantsDeals, boolean wantsCheap) {
        Comparator<ProductMatch> comparator = Comparator
                .comparingInt((ProductMatch match) -> match.score).reversed();

        if (wantsCheap) {
            comparator = comparator.thenComparingDouble(match -> match.product.getEffectivePrice());
        }
        if (wantsDeals) {
            comparator = comparator.thenComparing(
                    Comparator.comparingDouble((ProductMatch match) -> getDiscountPercent(match.product)).reversed());
        }

        return comparator
                .thenComparing(Comparator.comparingDouble((ProductMatch match) -> match.product.getRating()).reversed())
                .thenComparingDouble(match -> match.product.getEffectivePrice())
                .thenComparing(match -> safe(match.product.getTitle()));
    }

    private Comparator<Product> productComparator(boolean wantsDeals, boolean wantsCheap) {
        Comparator<Product> comparator;

        if (wantsCheap) {
            comparator = Comparator.comparingDouble(Product::getEffectivePrice);
        } else {
            comparator = Comparator.comparingDouble((Product p) -> getDiscountPercent(p)).reversed();
        }

        if (wantsDeals) {
            comparator = comparator.thenComparing(
                    Comparator.comparingDouble((Product p) -> getDiscountPercent(p)).reversed());
        }

        return comparator
                .thenComparing(Comparator.comparingDouble(Product::getRating).reversed())
                .thenComparingDouble(Product::getEffectivePrice)
                .thenComparing(Product::getTitle);
    }

    // =========================================================================
    //  PRIVATE — SEARCH HELPERS
    // =========================================================================

    private List<String> tokenize(String query) {
        String normalized = normalize(query);
        if (normalized.isBlank()) return Collections.emptyList();

        return Arrays.stream(normalized.split("\\s+"))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .collect(Collectors.toList());
    }

    /**
     * Builds a normalized searchable string from every field of a product,
     * including all subclass-specific fields introduced in v2.0.0.
     */
    private String buildSearchHaystack(Product product) {
        StringBuilder sb = new StringBuilder();

        // ── Base fields (all products) ───────────────────────────────────────
        sb.append(safe(product.getTitle())).append(" ");
        sb.append(safe(product.getBrand())).append(" ");
        sb.append(safe(product.getCategory())).append(" ");
        sb.append(safe(product.getSource())).append(" ");
        sb.append(safe(product.getAvailability())).append(" ");
        sb.append(safe(product.getDealLabel())).append(" ");

        // ── Subclass-specific fields ─────────────────────────────────────────
        if (product instanceof LaptopProduct laptop) {
            sb.append(safe(laptop.getProcessor())).append(" ");
            sb.append(safe(laptop.getRam())).append(" ");
            sb.append(safe(laptop.getStorage())).append(" ");
            sb.append(safe(laptop.getDisplaySize())).append(" ");
            sb.append(safe(laptop.getGpu())).append(" ");
            sb.append(safe(laptop.getOperatingSystem())).append(" ");
            if (laptop.getBatteryLifeHrs() > 0)
                sb.append(laptop.getBatteryLifeHrs()).append("hrs ");
            // Generic search synonyms
            sb.append("laptop notebook computer pc gaming business ultrabook ");

        } else if (product instanceof PhoneProduct phone) {
            sb.append(safe(phone.getScreenSize())).append(" ");
            sb.append(safe(phone.getProcessor())).append(" ");
            sb.append(safe(phone.getRam())).append(" ");
            sb.append(safe(phone.getStorage())).append(" ");
            sb.append(safe(phone.getRearCamera())).append(" ");
            sb.append(safe(phone.getFrontCamera())).append(" ");
            sb.append(safe(phone.getOperatingSystem())).append(" ");
            if (phone.getBatteryMah() > 0)
                sb.append(phone.getBatteryMah()).append("mah ");
            if (phone.isHas5G())
                sb.append("5g ");
            // Generic search synonyms
            sb.append("phone smartphone mobile android ios camera ");

        } else if (product instanceof BookProduct book) {
            sb.append(safe(book.getAuthor())).append(" ");
            sb.append(safe(book.getIsbn())).append(" ");
            sb.append(safe(book.getPublisher())).append(" ");
            sb.append(safe(book.getEdition())).append(" ");
            sb.append(safe(book.getLanguage())).append(" ");
            sb.append(safe(book.getFormat())).append(" ");
            if (book.getPublicationYear() > 0)
                sb.append(book.getPublicationYear()).append(" ");
            // Generic search synonyms
            sb.append("book textbook programming software engineering ");

        } else {
            sb.append("accessory accessories gadget electronics tech ");
        }

        return normalize(sb.toString());
    }

    private String normalize(String value) {
        return safe(value)
                .toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private double getDiscountPercent(Product product) {
        double direct = invokeDiscountGetter(product, "getDiscountPercentage");
        if (direct >= 0) return direct;

        direct = invokeDiscountGetter(product, "getDiscountPercent");
        if (direct >= 0) return direct;

        if (product.getOriginalPrice() <= 0) return 0;
        return Math.max(0, (product.getOriginalPrice() - product.getEffectivePrice())
                / product.getOriginalPrice() * 100.0);
    }

    private double invokeDiscountGetter(Product product, String methodName) {
        try {
            Object value = product.getClass().getMethod(methodName).invoke(product);
            if (value instanceof Number number) return number.doubleValue();
        } catch (Exception ignored) { }
        return -1;
    }

    private static double discount(double originalPrice, double effectivePrice) {
        if (originalPrice <= 0) return 0;
        return Math.round(((originalPrice - effectivePrice) / originalPrice * 100.0) * 10.0) / 10.0;
    }

    // =========================================================================
    //  PRIVATE — CATALOGUE  (full constructors for every entry)
    // =========================================================================

    private static List<Product> buildCatalogue() {
        List<Product> list = new ArrayList<>();

        // ── Laptops ──────────────────────────────────────────────────────────
        //  LaptopProduct full constructor arg order:
        //  title, price, currency, url, rating, originalPrice, discountedPrice,
        //  discountPct, category, brand, availability, siteName,
        //  processor, ram, storage, displaySize, operatingSystem, gpu,
        //  batteryLifeHrs, weightKg

        list.add(new LaptopProduct(
                "ASUS ROG Strix G16 Gaming Laptop",
                899.99, USD, "https://amazon.com/asus-rog-strix-g16",
                4.6, 1299.99, 899.99, discount(1299.99, 899.99),
                "Laptop", "ASUS", IN_STOCK, "Amazon",
                "Intel Core i9-13980HX", "16GB DDR5",
                "1TB NVMe SSD", "16 inch FHD 165Hz",
                "Windows 11 Home", "NVIDIA GeForce RTX 4070",
                8.0, 2.5
        ));

        list.add(new LaptopProduct(
                "Dell Inspiron 15 3520",
                949.00, USD, "https://daraz.com/dell-inspiron-15",
                4.2, 1199.00, 949.00, discount(1199.00, 949.00),
                "Laptop", "Dell", IN_STOCK, "Daraz",
                "Intel Core i7-1255U", "16GB DDR4",
                "512GB NVMe SSD", "15.6 inch FHD IPS",
                "Windows 11 Home", "Intel Iris Xe Graphics",
                7.5, 1.9
        ));

        list.add(new LaptopProduct(
                "Apple MacBook Air M2 13-inch",
                1099.00, USD, "https://amazon.com/macbook-air-m2",
                4.8, 1299.00, 1099.00, discount(1299.00, 1099.00),
                "Laptop", "Apple", IN_STOCK, "Amazon",
                "Apple M2 8-core", "8GB Unified Memory",
                "256GB SSD", "13.6 inch Liquid Retina",
                "macOS Ventura", "Apple M2 8-core GPU",
                18.0, 1.24
        ));

        list.add(new LaptopProduct(
                "Lenovo IdeaPad Slim 3",
                749.00, USD, "https://alibaba.com/lenovo-ideapad-slim3",
                4.1, 899.00, 749.00, discount(899.00, 749.00),
                "Laptop", "Lenovo", IN_STOCK, "Alibaba",
                "AMD Ryzen 5 7530U", "8GB DDR4",
                "512GB SSD", "15.6 inch FHD",
                "Windows 11 Home", "AMD Radeon Graphics",
                7.0, 1.65
        ));

        list.add(new LaptopProduct(
                "HP Pavilion 14 Performance",
                699.00, USD, "https://flipkart.com/hp-pavilion-14",
                4.0, 799.00, 699.00, discount(799.00, 699.00),
                "Laptop", "HP", OUT_OF_STOCK, "Flipkart",
                "Intel Core i5-1235U", "8GB DDR4",
                "256GB NVMe SSD", "14 inch FHD IPS",
                "Windows 11 Home", "Intel Iris Xe Graphics",
                8.0, 1.55
        ));

        list.add(new LaptopProduct(
                "Acer Aspire 5 Thin and Light",
                649.00, USD, "https://daraz.com/acer-aspire-5",
                3.9, 749.00, 649.00, discount(749.00, 649.00),
                "Laptop", "Acer", IN_STOCK, "Daraz",
                "AMD Ryzen 5 5500U", "16GB DDR4",
                "512GB SSD", "15.6 inch FHD",
                "Windows 11 Home", "AMD Radeon Graphics",
                7.5, 1.8
        ));

        list.add(new LaptopProduct(
                "MSI Stealth 16 Studio",
                1799.00, USD, "https://amazon.com/msi-stealth-16",
                4.5, 2199.00, 1799.00, discount(2199.00, 1799.00),
                "Laptop", "MSI", IN_STOCK, "Amazon",
                "Intel Core i9-13900H", "32GB DDR5",
                "2TB NVMe SSD", "16 inch QHD+ 240Hz",
                "Windows 11 Pro", "NVIDIA GeForce RTX 4080",
                6.0, 2.15
        ));

        list.add(new LaptopProduct(
                "Razer Blade 15 Advanced",
                2299.00, USD, "https://amazon.com/razer-blade-15",
                4.4, 2799.00, 2299.00, discount(2799.00, 2299.00),
                "Laptop", "Razer", IN_STOCK, "Amazon",
                "Intel Core i7-13800H", "16GB DDR5",
                "1TB NVMe SSD", "15.6 inch QHD 240Hz",
                "Windows 11 Home", "NVIDIA GeForce RTX 4070",
                6.5, 2.01
        ));

        list.add(new LaptopProduct(
                "ASUS Vivobook 15 OLED",
                579.00, USD, "https://flipkart.com/asus-vivobook-15-oled",
                4.3, 729.00, 579.00, discount(729.00, 579.00),
                "Laptop", "ASUS", IN_STOCK, "Flipkart",
                "Intel Core i5-1335U", "16GB DDR4",
                "512GB SSD", "15.6 inch OLED FHD",
                "Windows 11 Home", "Intel Iris Xe Graphics",
                7.0, 1.8
        ));

        // ── Phones ────────────────────────────────────────────────────────────
        //  PhoneProduct full constructor arg order:
        //  title, price, currency, url, rating, originalPrice, discountedPrice,
        //  discountPct, category, brand, availability, siteName,
        //  screenSize, batteryMah,
        //  processor, ram, storage, rearCamera, frontCamera,
        //  operatingSystem, has5G

        list.add(new PhoneProduct(
                "Apple iPhone 15 Pro",
                1099.00, USD, "https://amazon.com/iphone-15-pro",
                4.8, 1199.00, 1099.00, discount(1199.00, 1099.00),
                "Phone", "Apple", IN_STOCK, "Amazon",
                "6.1 inch Super Retina XDR OLED", 3274,
                "Apple A17 Pro", "8GB RAM", "256GB",
                "48MP + 12MP + 12MP", "12MP",
                "iOS 17", true
        ));

        list.add(new PhoneProduct(
                "Samsung Galaxy S24 Ultra",
                1199.00, USD, "https://flipkart.com/galaxy-s24-ultra",
                4.7, 1399.00, 1199.00, discount(1399.00, 1199.00),
                "Phone", "Samsung", IN_STOCK, "Flipkart",
                "6.8 inch Dynamic AMOLED 120Hz", 5000,
                "Snapdragon 8 Gen 3", "12GB LPDDR5X", "256GB UFS 4.0",
                "200MP + 10MP + 50MP + 12MP", "12MP",
                "Android 14", true
        ));

        list.add(new PhoneProduct(
                "OnePlus 12 5G",
                649.00, USD, "https://daraz.com/oneplus-12-5g",
                4.5, 699.00, 649.00, discount(699.00, 649.00),
                "Phone", "OnePlus", IN_STOCK, "Daraz",
                "6.7 inch LTPO AMOLED 120Hz", 5400,
                "Snapdragon 8 Gen 3", "12GB LPDDR5X", "256GB UFS 4.0",
                "50MP + 48MP + 64MP", "32MP",
                "OxygenOS 14 (Android 14)", true
        ));

        list.add(new PhoneProduct(
                "Google Pixel 8 Pro",
                899.00, USD, "https://amazon.com/pixel-8-pro",
                4.6, 999.00, 899.00, discount(999.00, 899.00),
                "Phone", "Google", IN_STOCK, "Amazon",
                "6.7 inch LTPO OLED 120Hz", 5050,
                "Google Tensor G3", "12GB LPDDR5", "128GB UFS 3.1",
                "50MP + 48MP + 48MP", "10.5MP",
                "Android 14", true
        ));

        list.add(new PhoneProduct(
                "Xiaomi 14 Ultra",
                799.00, USD, "https://alibaba.com/xiaomi-14-ultra",
                4.4, 929.00, 799.00, discount(929.00, 799.00),
                "Phone", "Xiaomi", IN_STOCK, "Alibaba",
                "6.73 inch LTPO AMOLED 120Hz", 5000,
                "Snapdragon 8 Gen 3", "16GB LPDDR5X", "512GB UFS 4.0",
                "50MP + 50MP + 50MP + 50MP", "32MP",
                "HyperOS (Android 14)", true
        ));

        list.add(new PhoneProduct(
                "Samsung Galaxy A54",
                399.00, USD, "https://daraz.com/galaxy-a54",
                4.2, 449.00, 399.00, discount(449.00, 399.00),
                "Phone", "Samsung", IN_STOCK, "Daraz",
                "6.4 inch Super AMOLED 120Hz", 5000,
                "Exynos 1380", "8GB LPDDR4X", "128GB UFS 2.1",
                "50MP + 12MP + 5MP", "32MP",
                "Android 14", false
        ));

        list.add(new PhoneProduct(
                "Nothing Phone 2a",
                329.00, USD, "https://alibaba.com/nothing-phone-2a",
                4.1, 399.00, 329.00, discount(399.00, 329.00),
                "Phone", "Nothing", OUT_OF_STOCK, "Alibaba",
                "6.7 inch AMOLED 120Hz", 5000,
                "MediaTek Dimensity 7200 Pro", "8GB LPDDR4X", "128GB UFS 2.2",
                "50MP + 50MP", "32MP",
                "Nothing OS 2.5 (Android 14)", true
        ));

        // ── Books ─────────────────────────────────────────────────────────────
        //  BookProduct full constructor arg order:
        //  title, price, currency, url, rating, originalPrice, discountedPrice,
        //  discountPct, category, brand, availability, siteName,
        //  author, isbn,
        //  publisher, edition, pages, language, format, publicationYear

        list.add(new BookProduct(
                "Effective Java, 3rd Edition",
                45.00, USD, "https://amazon.com/effective-java-3e",
                4.9, 55.00, 45.00, discount(55.00, 45.00),
                "Book", "Pearson", IN_STOCK, "Amazon",
                "Joshua Bloch", "978-0134685991",
                "Addison-Wesley", "3rd Edition", 412,
                "English", "Paperback", 2018
        ));

        list.add(new BookProduct(
                "Clean Code: A Handbook of Agile Software",
                38.00, USD, "https://daraz.com/clean-code",
                4.7, 45.00, 38.00, discount(45.00, 38.00),
                "Book", "Prentice Hall", IN_STOCK, "Daraz",
                "Robert C. Martin", "978-0132350884",
                "Prentice Hall", "1st Edition", 431,
                "English", "Paperback", 2008
        ));

        list.add(new BookProduct(
                "The Pragmatic Programmer",
                42.00, USD, "https://amazon.com/pragmatic-programmer",
                4.8, 49.99, 42.00, discount(49.99, 42.00),
                "Book", "Addison-Wesley", IN_STOCK, "Amazon",
                "David Thomas and Andrew Hunt", "978-0135957059",
                "Addison-Wesley", "20th Anniversary Edition", 352,
                "English", "Paperback", 2019
        ));

        list.add(new BookProduct(
                "Design Patterns: Elements of Reusable OO Software",
                50.00, USD, "https://amazon.com/design-patterns-gof",
                4.6, 59.99, 50.00, discount(59.99, 50.00),
                "Book", "Addison-Wesley", IN_STOCK, "Amazon",
                "Gang of Four", "978-0201633610",
                "Addison-Wesley", "1st Edition", 395,
                "English", "Hardcover", 1994
        ));

        list.add(new BookProduct(
                "Introduction to Algorithms CLRS",
                89.00, USD, "https://amazon.com/clrs-algorithms",
                4.5, 99.00, 89.00, discount(99.00, 89.00),
                "Book", "MIT Press", IN_STOCK, "Amazon",
                "Cormen, Leiserson, Rivest, Stein", "978-0262046305",
                "MIT Press", "4th Edition", 1292,
                "English", "Hardcover", 2022
        ));

        // ── Accessories & Monitors ────────────────────────────────────────────
        //  Base Product constructor — no subclass, no extra fields needed.

        list.add(new Product(
                "Logitech MX Master 3S Wireless Mouse",
                89.99, USD, "https://amazon.com/logitech-mx-master-3s",
                4.6, 99.99, 89.99, discount(99.99, 89.99),
                "Accessories", "Logitech", IN_STOCK, "Amazon"
        ));

        list.add(new Product(
                "Sony WH-1000XM5 Noise Cancelling Headphones",
                299.99, USD, "https://amazon.com/sony-wh1000xm5",
                4.8, 349.99, 299.99, discount(349.99, 299.99),
                "Accessories", "Sony", IN_STOCK, "Amazon"
        ));

        list.add(new Product(
                "Samsung 27 inch 4K UHD Monitor",
                349.00, USD, "https://daraz.com/samsung-27-4k-monitor",
                4.3, 429.00, 349.00, discount(429.00, 349.00),
                "Monitor", "Samsung", IN_STOCK, "Daraz"
        ));

        list.add(new Product(
                "Keychron K2 Pro Mechanical Keyboard",
                99.99, USD, "https://amazon.com/keychron-k2-pro",
                4.7, 119.99, 99.99, discount(119.99, 99.99),
                "Accessories", "Keychron", IN_STOCK, "Amazon"
        ));

        list.add(new Product(
                "WD 2TB External Hard Drive",
                59.99, USD, "https://amazon.com/wd-2tb-external",
                4.4, 74.99, 59.99, discount(74.99, 59.99),
                "Storage", "Western Digital", IN_STOCK, "Amazon"
        ));

        list.add(new Product(
                "Anker 100W USB-C Charger GaN",
                45.99, USD, "https://amazon.com/anker-gan-100w",
                4.5, 55.99, 45.99, discount(55.99, 45.99),
                "Accessories", "Anker", IN_STOCK, "Amazon"
        ));

        list.add(new Product(
                "Baseus 65W Power Bank 20000mAh",
                39.99, USD, "https://daraz.com/baseus-65w-power-bank",
                4.2, 59.99, 39.99, discount(59.99, 39.99),
                "Accessories", "Baseus", IN_STOCK, "Daraz"
        ));

        return Collections.unmodifiableList(list);
    }

    // =========================================================================
    //  PRIVATE — INNER CLASS
    // =========================================================================

    private static final class ProductMatch {
        private final Product product;
        private final int     score;

        private ProductMatch(Product product, int score) {
            this.product = product;
            this.score   = score;
        }
    }
}