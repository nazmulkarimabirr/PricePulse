package com.pricepulse.config;

public final class AppConfig {

    private AppConfig() {}

    public static final String APP_NAME        = "PricePulse";
    public static final String APP_VERSION     = "1.0.0";
    public static final String APP_AUTHOR      = "Nazmul Karim Abir";
    public static final String APP_COURSE      = "CSE 215 - Programming Language II";
    public static final String APP_UNIVERSITY  = "North South University";

    public static final String APIFY_API_TOKEN = "apify_api_WkMsUczXs4tzUnXD5f3TmYsRlWCDvg3uPD5P";
    public static final String APIFY_BASE_URL  = "https://api.apify.com/v2/acts/";

    public static final boolean USE_MOCK_API = false;
    public static final boolean APIFY_SEARCH_ALL_MARKETPLACES = false;

    public static final String ACTOR_AMAZON   = "junglee/amazon-crawler";
    public static final String ACTOR_DARAZ    = "buseta/daraz-advanced-scraper";
    public static final String ACTOR_ALIBABA  = "lexis-solutions/alibaba-scraper";
    public static final String ACTOR_FLIPKART = "scrapeai/flipkart-advanced-product-scraper";


    public static final int API_TIMEOUT_SECONDS    = 30;
    public static final int MAX_RESULTS_PER_SOURCE = 10;

    public static final String DATA_DIR     = "data/";
    public static final String CACHE_DIR    = "data/cache/";
    public static final String USERS_FILE   = "data/users.json";
    public static final String HISTORY_FILE = "data/history.json";
    public static final String LOGS_DIR     = "data/logs/";

    public static final int MAX_HISTORY_ENTRIES = 50;

    public static final double DEAL_HOT_THRESHOLD  = 20.0;
    public static final double DEAL_GOOD_THRESHOLD = 10.0;
    public static final double DEAL_FAIR_THRESHOLD = 5.0;

    public static final int LOYALTY_TIER_1_SEARCHES = 5;
    public static final int LOYALTY_TIER_2_SEARCHES = 15;
    public static final int LOYALTY_TIER_3_SEARCHES = 30;
    public static final int LOYALTY_TIER_4_SEARCHES = 50;

    public static final double LOYALTY_TIER_1_DISCOUNT = 2.0;
    public static final double LOYALTY_TIER_2_DISCOUNT = 5.0;
    public static final double LOYALTY_TIER_3_DISCOUNT = 8.0;
    public static final double LOYALTY_TIER_4_DISCOUNT = 12.0;

    public static final String COLOR_PRIMARY   = "#7C3AED";
    public static final String COLOR_SECONDARY = "#4F46E5";
    public static final String COLOR_ACCENT    = "#A78BFA";
    public static final String COLOR_BG_DARK   = "#0D0B1E";
    public static final String COLOR_BG_CARD   = "#16132B";
    public static final String COLOR_TEXT      = "#F5F3FF";
    public static final String COLOR_DEAL_HOT  = "#EF4444";
    public static final String COLOR_DEAL_GOOD = "#10B981";
    public static final String COLOR_DEAL_FAIR = "#F59E0B";
}
