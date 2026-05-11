package com.pricepulse.services;

import com.pricepulse.models.Product;

import java.util.*;
import java.util.stream.Collectors;

/**
 * PriceAnalysisService — business logic for comparing and ranking products.
 *
 * Design decisions:
 *   - Delegates all per-product logic (effective price, discount %, deal label,
 *     in-stock check) to Product's own methods — no duplication, no drift.
 *   - findBestPrice() returns Optional so callers handle the empty case explicitly.
 *   - getDealLabel() removed — Product.getDealLabel() / computeDealLabel() is the
 *     single source of truth for thresholds (20 / 10 / 5 %).
 *   - New methods mirror what DashboardScreen actually needs: deal score ranking,
 *     top store, in-stock filtering, and per-currency average price.
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 2.0.0
 */
public class PriceAnalysisService {

    // =========================================================================
    //  BEST PRICE
    // =========================================================================

    /**
     * Returns the cheapest in-stock product by effective price.
     *
     * Uses Product.getEffectivePrice() — which already handles the
     * discountedPrice-vs-price comparison — instead of reimplementing it here.
     *
     * @param products list to search
     * @return Optional containing the best-priced in-stock product, or empty
     */
    public Optional<Product> findBestPrice(List<Product> products) {
        if (products == null || products.isEmpty()) return Optional.empty();
        return products.stream()
                .filter(Product::isInStock)
                .min(Comparator.comparingDouble(Product::getEffectivePrice));
    }

    /**
     * Convenience overload — returns null instead of Optional for callers
     * that already null-check (keeps backward compatibility with DashboardScreen).
     *
     * @param products list to search
     * @return cheapest in-stock product or null
     */
    public Product findBestPriceOrNull(List<Product> products) {
        return findBestPrice(products).orElse(null);
    }

    // =========================================================================
    //  DEAL LABEL
    // =========================================================================

    /**
     * Returns the deal label for a product, marking the best-priced one with
     * "BEST PRICE" and deferring all other labels to Product.getDealLabel().
     *
     * This is the only place that overrides the product's own label — and only
     * for the single winner — so thresholds stay consistent everywhere.
     *
     * @param product          the product to label
     * @param bestPriceProduct the winner returned by findBestPrice / findBestPriceOrNull
     * @return deal label string
     */
    public String getDealLabel(Product product, Product bestPriceProduct) {
        if (product == null) return Product.DEAL_REGULAR;
        if (bestPriceProduct != null && product.equals(bestPriceProduct)) {
            return "BEST PRICE";
        }
        // Delegate to Product — single source of truth for HOT/GOOD/FAIR thresholds
        return product.getDealLabel();
    }

    // =========================================================================
    //  AGGREGATIONS BY SITE
    // =========================================================================

    /**
     * Returns the average effective price (not raw price) grouped by site name.
     *
     * Uses getEffectivePrice() so discounted products are counted at their real
     * cost, matching what DashboardScreen's bar chart shows.
     *
     * @param products list to aggregate
     * @return map of site name → average effective price
     */
    public Map<String, Double> averagePriceBySite(List<Product> products) {
        if (products == null || products.isEmpty()) return Collections.emptyMap();
        return products.stream()
                .filter(p -> p.getSiteName() != null && !p.getSiteName().isBlank())
                .collect(Collectors.groupingBy(
                        Product::getSiteName,
                        Collectors.averagingDouble(Product::getEffectivePrice)
                ));
    }

    /**
     * Returns the lowest effective price per site — used by the bar chart's
     * "Lowest Price" metric.
     *
     * @param products list to aggregate
     * @return map of site name → lowest effective price
     */
    public Map<String, Double> lowestPriceBySite(List<Product> products) {
        if (products == null || products.isEmpty()) return Collections.emptyMap();
        return products.stream()
                .filter(p -> p.getSiteName() != null && !p.getSiteName().isBlank())
                .collect(Collectors.groupingBy(
                        Product::getSiteName,
                        Collectors.minBy(Comparator.comparingDouble(Product::getEffectivePrice))
                ))
                .entrySet().stream()
                .filter(e -> e.getValue().isPresent())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().get().getEffectivePrice()
                ));
    }

    /**
     * Returns the highest effective price per site — used by the bar chart's
     * "Highest Price" metric.
     *
     * @param products list to aggregate
     * @return map of site name → highest effective price
     */
    public Map<String, Double> highestPriceBySite(List<Product> products) {
        if (products == null || products.isEmpty()) return Collections.emptyMap();
        return products.stream()
                .filter(p -> p.getSiteName() != null && !p.getSiteName().isBlank())
                .collect(Collectors.groupingBy(
                        Product::getSiteName,
                        Collectors.maxBy(Comparator.comparingDouble(Product::getEffectivePrice))
                ))
                .entrySet().stream()
                .filter(e -> e.getValue().isPresent())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().get().getEffectivePrice()
                ));
    }

    // =========================================================================
    //  DEAL SCORE RANKING
    // =========================================================================

    /**
     * Returns products sorted by deal score (highest first).
     *
     * Delegates entirely to Product.computeDealScore(), which already combines
     * discount, rating, and availability — no logic duplication.
     *
     * @param products list to sort
     * @return new sorted list, original list unchanged
     */
    public List<Product> rankByDealScore(List<Product> products) {
        if (products == null || products.isEmpty()) return Collections.emptyList();
        return products.stream()
                .sorted(Comparator.comparingDouble(Product::computeDealScore).reversed())
                .collect(Collectors.toList());
    }

    // =========================================================================
    //  TOP STORE
    // =========================================================================

    /**
     * Returns the site name that appears most often in the product list.
     * Mirrors the top-store logic used by DashboardScreen's crown card.
     *
     * @param products list to analyse
     * @return Optional containing the top store name, or empty if list is empty
     */
    public Optional<String> findTopStore(List<Product> products) {
        if (products == null || products.isEmpty()) return Optional.empty();
        return products.stream()
                .filter(p -> p.getSiteName() != null && !p.getSiteName().isBlank())
                .collect(Collectors.groupingBy(Product::getSiteName, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }

    // =========================================================================
    //  FILTERING HELPERS
    // =========================================================================

    /**
     * Returns only in-stock products from the list.
     * Uses Product.isInStock() — consistent with how the table filters work.
     *
     * @param products list to filter
     * @return new list containing only in-stock products
     */
    public List<Product> filterInStock(List<Product> products) {
        if (products == null || products.isEmpty()) return Collections.emptyList();
        return products.stream()
                .filter(Product::isInStock)
                .collect(Collectors.toList());
    }

    /**
     * Returns products with a deal score at or above the given threshold.
     *
     * @param products  list to filter
     * @param threshold minimum deal score (0–100)
     * @return filtered list, sorted by deal score descending
     */
    public List<Product> filterByMinDealScore(List<Product> products, double threshold) {
        if (products == null || products.isEmpty()) return Collections.emptyList();
        return products.stream()
                .filter(p -> p.computeDealScore() >= threshold)
                .sorted(Comparator.comparingDouble(Product::computeDealScore).reversed())
                .collect(Collectors.toList());
    }

    // =========================================================================
    //  SAVINGS SUMMARY
    // =========================================================================

    /**
     * Returns the total savings across all products in the list.
     * Savings per product = originalPrice − effectivePrice (floored at 0).
     *
     * @param products list to sum
     * @return total savings value
     */
    public double totalSavings(List<Product> products) {
        if (products == null || products.isEmpty()) return 0.0;
        return products.stream()
                .mapToDouble(p -> Math.max(0, p.getOriginalPrice() - p.getEffectivePrice()))
                .sum();
    }

    /**
     * Returns the average savings per product in the list.
     *
     * @param products list to average
     * @return average savings, or 0.0 if the list is empty
     */
    public double averageSavings(List<Product> products) {
        if (products == null || products.isEmpty()) return 0.0;
        return products.stream()
                .mapToDouble(p -> Math.max(0, p.getOriginalPrice() - p.getEffectivePrice()))
                .average()
                .orElse(0.0);
    }
}