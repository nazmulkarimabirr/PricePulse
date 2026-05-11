package com.pricepulse.utils;

import com.pricepulse.models.User;

/**
 * LoyaltyUtils — Calculates loyalty discounts based on user search count.
 * Tier: Bronze(0) → Silver(5) → Gold(15) → Platinum(30) → Legend(50)
 *
 * @author Nazmul Karim Abir — NSU CSE 215
 */
public final class LoyaltyUtils {

    private LoyaltyUtils() {}

    public static double getLoyaltyDiscount(User user) {
        if (user == null) return 0.0;
        int s = user.getSearchCount();
        if      (s >= 50) return 12.0;
        else if (s >= 30) return  8.0;
        else if (s >= 15) return  5.0;
        else if (s >=  5) return  2.0;
        else              return  0.0;
    }

    public static double applyLoyaltyDiscount(double price, User user) {
        return price * (1.0 - getLoyaltyDiscount(user) / 100.0);
    }

    public static double getLoyaltySaving(double price, User user) {
        return price - applyLoyaltyDiscount(price, user);
    }

    public static String getTierBadge(User user) {
        if (user == null) return "🥉 Bronze Member";
        return switch (user.getLoyaltyTier()) {
            case "Silver"   -> "🥈 Silver Member";
            case "Gold"     -> "🥇 Gold Member";
            case "Platinum" -> "💎 Platinum Member";
            default         -> "🥉 Bronze Member";
        };
    }

    public static int searchesToNextTier(User user) {
        if (user == null) return 5;
        int s = user.getSearchCount();
        if (s <  5) return  5 - s;
        if (s < 15) return 15 - s;
        if (s < 30) return 30 - s;
        if (s < 50) return 50 - s;
        return 0;
    }
}