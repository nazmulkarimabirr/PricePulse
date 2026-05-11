package com.pricepulse.services;

import com.pricepulse.config.AppConfig;
import com.pricepulse.models.User;

/**
 * LoyaltyService - Calculates loyalty discounts and tier information.
 *
 * This service is the single source of truth for loyalty logic in the
 * SERVICE layer. All calculations delegate to User's methods or
 * AppConfig constants — no thresholds are duplicated here.
 *
 * Loyalty Tier Table:
 * ┌───────────┬─────────────────┬──────────┐
 * │ Tier      │ Searches Needed │ Discount │
 * ├───────────┼─────────────────┼──────────┤
 * │ Newcomer  │ 0 – 4           │ 0%       │
 * │ Bronze    │ 5 – 14          │ 2%       │
 * │ Silver    │ 15 – 29         │ 5%       │
 * │ Gold      │ 30 – 49         │ 8%       │
 * │ Diamond   │ 50+             │ 12%      │
 * └───────────┴─────────────────┴──────────┘
 *
 * Used by: DashboardScreen → updateLoyaltyLabel()
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.0.0
 */
public class LoyaltyService {

    // =========================================================================
    //  CORE DISCOUNT CALCULATION
    // =========================================================================

    /**
     * Returns the loyalty discount percentage for a given search count.
     * Delegates to AppConfig constants — no magic numbers here.
     *
     * Called by DashboardScreen:
     *   double discount = loyaltyService.calculateDiscount(user.getSearchCount());
     *
     * @param searchCount total searches made by the user
     * @return discount percentage: 0.0, 2.0, 5.0, 8.0, or 12.0
     */
    public double calculateDiscount(int searchCount) {
        if (searchCount >= AppConfig.LOYALTY_TIER_4_SEARCHES) return AppConfig.LOYALTY_TIER_4_DISCOUNT;
        if (searchCount >= AppConfig.LOYALTY_TIER_3_SEARCHES) return AppConfig.LOYALTY_TIER_3_DISCOUNT;
        if (searchCount >= AppConfig.LOYALTY_TIER_2_SEARCHES) return AppConfig.LOYALTY_TIER_2_DISCOUNT;
        if (searchCount >= AppConfig.LOYALTY_TIER_1_SEARCHES) return AppConfig.LOYALTY_TIER_1_DISCOUNT;
        return 0.0;
    }

    /**
     * Overloaded version — accepts a User object directly.
     * Cleaner call site: loyaltyService.calculateDiscount(user)
     *
     * @param user the currently logged-in user
     * @return discount percentage for this user
     */
    public double calculateDiscount(User user) {
        if (user == null) return 0.0;
        return calculateDiscount(user.getSearchCount());
    }

    // =========================================================================
    //  TIER INFORMATION
    // =========================================================================

    /**
     * Returns the tier name for a given search count.
     * Plain text — no emojis — consistent with User.getLoyaltyTier().
     *
     * @param searchCount total searches made by the user
     * @return "Diamond", "Gold", "Silver", "Bronze", or "Newcomer"
     */
    public String getTierName(int searchCount) {
        if (searchCount >= AppConfig.LOYALTY_TIER_4_SEARCHES) return "Diamond";
        if (searchCount >= AppConfig.LOYALTY_TIER_3_SEARCHES) return "Gold";
        if (searchCount >= AppConfig.LOYALTY_TIER_2_SEARCHES) return "Silver";
        if (searchCount >= AppConfig.LOYALTY_TIER_1_SEARCHES) return "Bronze";
        return "Newcomer";
    }

    /**
     * Overloaded version — accepts a User object directly.
     *
     * @param user the currently logged-in user
     * @return tier name string
     */
    public String getTierName(User user) {
        if (user == null) return "Newcomer";
        return getTierName(user.getSearchCount());
    }

    /**
     * Returns how many more searches are needed to reach the next tier.
     * Returns 0 if the user is already at Diamond (max tier).
     *
     * @param searchCount total searches made by the user
     * @return number of searches remaining to next tier
     */
    public int getSearchesUntilNextTier(int searchCount) {
        if (searchCount < AppConfig.LOYALTY_TIER_1_SEARCHES)
            return AppConfig.LOYALTY_TIER_1_SEARCHES - searchCount;
        if (searchCount < AppConfig.LOYALTY_TIER_2_SEARCHES)
            return AppConfig.LOYALTY_TIER_2_SEARCHES - searchCount;
        if (searchCount < AppConfig.LOYALTY_TIER_3_SEARCHES)
            return AppConfig.LOYALTY_TIER_3_SEARCHES - searchCount;
        if (searchCount < AppConfig.LOYALTY_TIER_4_SEARCHES)
            return AppConfig.LOYALTY_TIER_4_SEARCHES - searchCount;
        return 0; // Diamond — already at max
    }

    /**
     * Returns progress through the current tier as a value from 0.0 to 1.0.
     * Used directly by DashboardScreen's ProgressBar:
     *   tierProgress.setProgress(loyaltyService.getTierProgress(searchCount));
     *
     * Example: 8 searches = Bronze tier (5–14)
     *          progress = (8 - 5) / (15 - 5) = 0.30
     *
     * @param searchCount total searches made by the user
     * @return progress ratio between 0.0 and 1.0
     */
    public double getTierProgress(int searchCount) {
        if (searchCount < AppConfig.LOYALTY_TIER_1_SEARCHES)
            return (double) searchCount / AppConfig.LOYALTY_TIER_1_SEARCHES;

        if (searchCount < AppConfig.LOYALTY_TIER_2_SEARCHES)
            return (double)(searchCount - AppConfig.LOYALTY_TIER_1_SEARCHES)
                    / (AppConfig.LOYALTY_TIER_2_SEARCHES - AppConfig.LOYALTY_TIER_1_SEARCHES);

        if (searchCount < AppConfig.LOYALTY_TIER_3_SEARCHES)
            return (double)(searchCount - AppConfig.LOYALTY_TIER_2_SEARCHES)
                    / (AppConfig.LOYALTY_TIER_3_SEARCHES - AppConfig.LOYALTY_TIER_2_SEARCHES);

        if (searchCount < AppConfig.LOYALTY_TIER_4_SEARCHES)
            return (double)(searchCount - AppConfig.LOYALTY_TIER_3_SEARCHES)
                    / (AppConfig.LOYALTY_TIER_4_SEARCHES - AppConfig.LOYALTY_TIER_3_SEARCHES);

        return 1.0; // Diamond — fully complete
    }

    // =========================================================================
    //  PRICE CALCULATION
    // =========================================================================

    /**
     * Applies the loyalty discount to a given price.
     *
     * Mathematical calculation:
     *   loyaltyPrice = originalPrice × (1 - discountPercent / 100)
     *
     * Example: price = $500, user has 20 searches (Silver = 5% off)
     *          → loyaltyPrice = $500 × (1 - 0.05) = $475.00
     *
     * @param price       the base price to discount
     * @param searchCount the user's total search count
     * @return the price after loyalty discount is applied
     */
    public double applyLoyaltyDiscount(double price, int searchCount) {
        double discountPct = calculateDiscount(searchCount);
        return price * (1.0 - (discountPct / 100.0));
    }

    /**
     * Returns the money saved by the loyalty discount on a given price.
     *
     * Example: price = $500, 5% discount → savings = $25.00
     *
     * @param price       the base price
     * @param searchCount the user's total search count
     * @return the monetary saving amount
     */
    public double calculateSavings(double price, int searchCount) {
        return price - applyLoyaltyDiscount(price, searchCount);
    }

    // =========================================================================
    //  DISPLAY HELPERS  (for DashboardScreen)
    // =========================================================================

    /**
     * Returns a formatted one-line loyalty status string.
     * Used by DashboardScreen's loyalty label.
     *
     * Examples:
     *   "Newcomer — 0% discount  (5 searches to Bronze)"
     *   "Gold — 8% discount  (12 searches to Diamond)"
     *   "Diamond — 12% discount  (Max tier reached!)"
     *
     * @param searchCount total searches made by the user
     * @return formatted status string
     */
    public String getLoyaltyStatusText(int searchCount) {
        String tier     = getTierName(searchCount);
        double discount = calculateDiscount(searchCount);
        int    toNext   = getSearchesUntilNextTier(searchCount);

        if (toNext == 0) {
            return tier + " — " + (int) discount + "% discount  (Max tier reached!)";
        }
        String nextTierName = getTierName(searchCount + toNext);
        return tier + " — " + (int) discount + "% discount"
                + "  (" + toNext + " searches to " + nextTierName + ")";
    }

    /**
     * Returns a formatted discount label for the loyalty card in DashboardScreen.
     * Examples: "0% Discount", "8% Discount"
     *
     * @param searchCount total searches made by the user
     * @return formatted discount label string
     */
    public String getDiscountLabel(int searchCount) {
        int discount = (int) calculateDiscount(searchCount);
        return discount + "% Discount";
    }
}