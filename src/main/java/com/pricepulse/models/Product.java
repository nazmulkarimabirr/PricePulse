package com.pricepulse.models;

import com.pricepulse.config.AppConfig;
import java.util.Objects;

/**
 * Product - Base class for all e-commerce products in PricePulse.
 *
 * OOP concepts demonstrated:
 *   - Encapsulation   : all fields private, setters validate input
 *   - Inheritance     : LaptopProduct, PhoneProduct, BookProduct extend this
 *   - Abstraction     : business logic (deal score, loyalty price) hidden here
 *   - Polymorphism    : getProductType() overridden by each subclass
 *
 * Key design decisions:
 *   - Loyalty logic delegates to User.getLoyaltyDiscountPercent()
 *     instead of duplicating it here — Single Responsibility Principle
 *   - No emojis in deal labels — consistent with the rest of the project
 *   - equals() / hashCode() based on productUrl + siteName so
 *     PriceAnalysisService.findBestPrice() works correctly
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 3.0.0
 */
public class Product {

    // ─── Core Fields ──────────────────────────────────────────────────────────
    private String title;
    private double price;
    private String currency;
    private String productUrl;
    private double rating;
    private double originalPrice;
    private double discountedPrice;
    private double discountPercentage;
    private String category;
    private String brand;
    private String availability;
    private String siteName;        // "Amazon", "Daraz", "Alibaba", "Flipkart"

    // ─── Extra Fields ─────────────────────────────────────────────────────────
    private String imageUrl;
    private int    reviewCount;
    private String dealLabel;       // computed: "HOT DEAL", "GOOD DEAL", etc.

    // ─── Deal Label Constants ─────────────────────────────────────────────────
    public static final String DEAL_HOT     = "HOT DEAL";
    public static final String DEAL_GOOD    = "GOOD DEAL";
    public static final String DEAL_FAIR    = "FAIR DEAL";
    public static final String DEAL_REGULAR = "REGULAR";

    // ─── Constructors ─────────────────────────────────────────────────────────

    /** Required by Gson for JSON deserialization from cache files. */
    public Product() {}

    /** Full constructor — all fields in one call. */
    public Product(String title, double price, String currency, String productUrl,
                   double rating, double originalPrice, double discountedPrice,
                   double discountPercentage, String category, String brand,
                   String availability, String siteName) {
        this.title              = title;
        this.price              = Math.max(0, price);
        this.currency           = currency;
        this.productUrl         = productUrl;
        this.rating             = clampRating(rating);
        this.originalPrice      = Math.max(0, originalPrice);
        this.discountedPrice    = Math.max(0, discountedPrice);
        this.discountPercentage = Math.max(0, discountPercentage);
        this.category           = category;
        this.brand              = brand;
        this.availability       = availability;
        this.siteName           = siteName;
        this.dealLabel          = computeDealLabel();
    }

    // =========================================================================
    //  BUSINESS LOGIC
    // =========================================================================

    /**
     * Returns the best available price.
     * Uses discountedPrice if it is set and lower than price,
     * otherwise falls back to the regular price.
     */
    public double getEffectivePrice() {
        if (discountedPrice > 0 && discountedPrice < price) return discountedPrice;
        return price;
    }

    /**
     * Returns a formatted display string, e.g. "USD 649.99".
     * Used by DashboardScreen's price column and best-deal card.
     */
    public String getFormattedPrice() {
        String cur = (currency != null && !currency.isBlank()) ? currency : "USD";
        return String.format("%s %.2f", cur, getEffectivePrice());
    }

    /**
     * Returns the discount percentage.
     * If discountPercentage was not set but both prices are available,
     * it is auto-calculated so the deal label and badge are always correct.
     */
    public double getDiscountPercent() {
        if (discountPercentage <= 0 && originalPrice > 0 && getEffectivePrice() < originalPrice) {
            return ((originalPrice - getEffectivePrice()) / originalPrice) * 100.0;
        }
        return discountPercentage;
    }

    /**
     * Alias for getSiteName() — called by DashboardScreen source column.
     */
    public String getSource() {
        return siteName;
    }

    /**
     * Computes the deal label from the discount percentage.
     * No emojis — consistent with the rest of the project.
     *
     * Thresholds (from AppConfig):
     *   >= 20%  →  "HOT DEAL"
     *   >= 10%  →  "GOOD DEAL"
     *   >= 5%   →  "FAIR DEAL"
     *   else    →  "REGULAR"
     */
    public String computeDealLabel() {
        double disc = getDiscountPercent();
        if (disc >= AppConfig.DEAL_HOT_THRESHOLD)  return DEAL_HOT;
        if (disc >= AppConfig.DEAL_GOOD_THRESHOLD) return DEAL_GOOD;
        if (disc >= AppConfig.DEAL_FAIR_THRESHOLD) return DEAL_FAIR;
        return DEAL_REGULAR;
    }

    /**
     * Returns the stored deal label, recomputing it if not yet set.
     * DashboardScreen deal badge column calls this.
     */
    public String getDealLabel() {
        if (dealLabel == null || dealLabel.isEmpty()) {
            dealLabel = computeDealLabel();
        }
        return dealLabel;
    }

    /**
     * Returns the product type name for the type column in the table.
     * Base class returns category. Subclasses override this:
     *   LaptopProduct  → "Laptop"
     *   PhoneProduct   → "Smartphone"
     *   BookProduct    → "Book"
     */
    public String getProductType() {
        return (category != null && !category.isEmpty()) ? category : "Product";
    }

    /**
     * Computes a deal score from 0 to 100 combining discount, rating, and stock.
     * Used by the Price Analytics Dashboard.
     *
     *   Discount  →  up to 50 pts  (discountPercent x 2.5, capped at 50)
     *   Rating    →  up to 30 pts  (rating / 5.0 x 30)
     *   In Stock  →  20 pts bonus
     */
    public double computeDealScore() {
        double discScore   = Math.min(getDiscountPercent() * 2.5, 50.0);
        double ratingScore = (rating / 5.0) * 30.0;
        double availScore  = isInStock() ? 20.0 : 0.0;
        return Math.min(discScore + ratingScore + availScore, 100.0);
    }

    /**
     * Calculates the loyalty-adjusted price for a given user.
     *
     * Instead of duplicating tier logic here, this delegates to
     * User.getLoyaltyDiscountPercent() — Single Responsibility Principle.
     *
     * Example: effective price = $100, user has 20 searches (Silver = 5% off)
     *          → loyalty price = $100 x (1 - 0.05) = $95.00
     *
     * @param user the currently logged-in user
     * @return price after loyalty discount applied
     */
    public double getLoyaltyAdjustedPrice(User user) {
        if (user == null) return getEffectivePrice();
        double discountPct = user.getLoyaltyDiscountPercent();
        return getEffectivePrice() * (1.0 - (discountPct / 100.0));
    }

    /**
     * Overloaded version that accepts a raw search count directly.
     * Kept for backward compatibility with existing calls in DashboardScreen.
     *
     * @param searchCount total searches made by the user
     * @return price after loyalty discount applied
     */
    public double getLoyaltyAdjustedPrice(int searchCount) {
        double discountPct = User.getLoyaltyDiscountPercent(searchCount);
        return getEffectivePrice() * (1.0 - (discountPct / 100.0));
    }

    /** Returns true if this product is currently in stock. */
    public boolean isInStock() {
        return availability != null
                && availability.toLowerCase().contains("in stock");
    }

    /**
     * Returns true if this product has any discount applied.
     */
    public boolean isDiscounted() {
        return getDiscountPercent() > 0;
    }

    /**
     * Returns a one-line summary for tooltips and history entries.
     * Example: "Samsung Galaxy S24 — USD 799.99 (Amazon) — GOOD DEAL"
     */
    public String getSummary() {
        return String.format("%s — %s (%s) — %s",
                title, getFormattedPrice(), siteName, getDealLabel());
    }

    // =========================================================================
    //  EQUALS, HASHCODE, TOSTRING
    // =========================================================================

    /**
     * Two products are equal if they have the same URL and come from the same site.
     * This prevents duplicates in search results and makes findBestPrice() reliable.
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Product other = (Product) obj;
        return Objects.equals(productUrl, other.productUrl)
                && Objects.equals(siteName,   other.siteName);
    }

    /**
     * hashCode consistent with equals() — based on URL and site.
     * Required by Java contract: always override hashCode when overriding equals.
     */
    @Override
    public int hashCode() {
        return Objects.hash(productUrl, siteName);
    }

    @Override
    public String toString() {
        return String.format(
                "Product{title='%s', price=%s, site='%s', deal='%s', score=%.1f}",
                title, getFormattedPrice(), siteName, getDealLabel(), computeDealScore()
        );
    }

    // =========================================================================
    //  VALIDATED GETTERS & SETTERS
    // =========================================================================

    public String getTitle()                { return title; }
    public void   setTitle(String v)        { this.title = v; }

    public double getPrice()                { return price; }
    public void   setPrice(double v)        { this.price = Math.max(0, v); }

    public String getCurrency()             { return currency; }
    public void   setCurrency(String v)     { this.currency = v; }

    public String getProductUrl()           { return productUrl; }
    public void   setProductUrl(String v)   { this.productUrl = v; }

    /** Rating is clamped to 0.0 – 5.0 range on set. */
    public double getRating()               { return rating; }
    public void   setRating(double v)       { this.rating = clampRating(v); }

    public double getOriginalPrice()        { return originalPrice; }
    public void   setOriginalPrice(double v){ this.originalPrice = Math.max(0, v); }

    public double getDiscountedPrice()      { return discountedPrice; }
    public void   setDiscountedPrice(double v) {
        this.discountedPrice = Math.max(0, v);
        this.dealLabel = null; // force recompute on next getDealLabel() call
    }

    public double getDiscountPercentage()   { return discountPercentage; }
    public void   setDiscountPercentage(double v) {
        this.discountPercentage = Math.max(0, v);
        this.dealLabel = null; // force recompute
    }

    public String getCategory()             { return category; }
    public void   setCategory(String v)     { this.category = v; }

    public String getBrand()                { return brand; }
    public void   setBrand(String v)        { this.brand = v; }

    public String getAvailability()         { return availability; }
    public void   setAvailability(String v) { this.availability = v; }

    public String getSiteName()             { return siteName; }
    public void   setSiteName(String v)     { this.siteName = v; }

    public String getImageUrl()             { return imageUrl; }
    public void   setImageUrl(String v)     { this.imageUrl = v; }

    public int    getReviewCount()          { return reviewCount; }
    public void   setReviewCount(int v)     { this.reviewCount = Math.max(0, v); }

    public void   setDealLabel(String v)    { this.dealLabel = v; }

    // ─── Private helper ───────────────────────────────────────────────────────

    private double clampRating(double r) {
        return Math.max(0.0, Math.min(5.0, r));
    }
}