package com.pricepulse.ui;

import com.pricepulse.models.Product;
import com.pricepulse.models.User;
import com.pricepulse.services.ApiService;
import com.pricepulse.services.AuthService;
import com.pricepulse.services.CacheService;
import com.pricepulse.services.HistoryService;
import com.pricepulse.utils.LoyaltyUtils;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.Chart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * DashboardScreen
 *
 * This version keeps the mockup-style JavaFX layout, but makes the dashboard
 * interactive:
 * - search updates table, stat cards, charts, loyalty, history, and best-price bar
 * - Apply Filters opens a real filter dialog
 * - Clear resets filters and sort mode
 * - Sort, chart metric selectors, sidebar links, notifications, benefits,
 *   analytics, and product rows all have handlers
 * - product row clicks try to open ProductDetailsPanel, then fall back to an
 *   internal details dialog if ProductDetailsPanel does not expose the expected API
 */
public class DashboardScreen {

    // Services
    private final Stage primaryStage;
    private final User loggedInUser;
    private final AuthService authService;
    private final ApiService scraperService;
    private final HistoryService historyService;
    @SuppressWarnings("unused")
    private final CacheService cacheService;

    // Live data
    private List<Product> lastSearchResults = new ArrayList<>();
    private List<DashboardDeal> renderedDeals = new ArrayList<>();
    private final List<String> sessionHistory = new ArrayList<>();
    private boolean hasSearched = false;
    private String lastQuery = "laptop";
    private double totalSavings = 0.0;

    // Filters and sort
    private final Set<String> activeSources = new LinkedHashSet<>();
    private double minRatingFilter = 0.0;
    private double minDiscountFilter = 0.0;
    private double maxPriceFilter = Double.MAX_VALUE;
    private boolean onlyInStockFilter = false;
    private String sortMode = SORT_BEST_MATCH;
    private String priceMetric = PRICE_AVERAGE;
    private String savingsRange = RANGE_6_MONTHS;

    // UI references
    private BorderPane root;
    private TextField searchField;
    private Label statusDot;

    private Label statTotalSearches;
    private Label statTotalSearchesPct;
    private Label statBestDeals;
    private Label statBestDealsPct;
    private Label statAvgSavings;
    private Label statAvgSavingsPct;
    private Label statTotalSavings;
    private Label statTotalSavingsPct;

    private Label loyaltyDiscountLabel;
    private Label loyaltyTierLabel;
    private Label loyaltySearchCount;
    private ProgressBar loyaltyProgress;
    private Label loyaltyProgressLabel;

    private Label userNameLabel;
    private Label userTierLabel;

    private VBox dealsTableBox;
    private Label dealsQueryLabel;
    private Label filterSummaryLabel;
    private Label resultsCountLabel;
    private Label bestPriceLabel;
    private ComboBox<String> sortComboBox;
    private ComboBox<String> priceMetricCombo;
    private ComboBox<String> savingsRangeCombo;
    private BarChart<String, Number> barChart;
    private LineChart<String, Number> lineChart;
    private StackPane ratingDonutPane;
    private VBox ratingLegendBox;
    private Label topStoreNameLabel;
    private Label topStorePctLabel;
    private ComboBox<String> comparisonProductCombo;
    private VBox priceComparisonRowsBox;
    private Label comparisonTitleLabel;
    private Label comparisonSubtitleLabel;
    private Label comparisonNoteLabel;
    private ComboBox<String> marketplaceCombo;
    private ComboBox<String> categoryCombo;
    private ComboBox<String> quickPriceCombo;
    private ComboBox<String> quickDiscountCombo;
    private ComboBox<String> quickStockCombo;
    private String categoryFilter = "All Categories";
    private String priceRangeFilter = "Price Range";
    private String discountQuickFilter = "Discount";
    private String stockQuickFilter = "Stock Status";

    // Light dashboard palette matching the supplied mockup
    private static final String BG_MAIN = "#F8FAFC";
    private static final String BG_SIDEBAR = "#FFFFFF";
    private static final String BG_CARD = "#FFFFFF";
    private static final String BG_CARD2 = "#F8FAFC";
    private static final String BG_PANEL = "#FFFFFF";
    private static final String BG_ROW_HOVER = "#F0FDF4";
    private static final String BORDER = "#E2E8F0";
    private static final String BORDER_SOFT = "#E5E7EB";
    private static final String LOGO_GREEN = "#22C55E";
    private static final String GREEN = "#16A34A";
    private static final String GREEN_SOFT = "#E8F8EF";
    private static final String GREEN_DARK = "#DDF7E8";
    private static final String BLUE = "#2563EB";
    private static final String BLUE_SOFT = "#EFF6FF";
    private static final String AMBER = "#F59E0B";
    private static final String ORANGE = "#F97316";
    private static final String RED = "#DC2626";
    private static final String RED_DARK = "#FEE2E2";
    private static final String TEXT_W = "#0F172A";
    private static final String TEXT_M = "#334155";
    private static final String TEXT_D = "#64748B";
    private static final String SEARCH_BG = "#FFFFFF";

    private static final String SORT_BEST_MATCH = "Best Match";
    private static final String SORT_LOWEST_PRICE = "Lowest Price";
    private static final String SORT_HIGHEST_DISCOUNT = "Highest Discount";
    private static final String SORT_HIGHEST_RATING = "Highest Rating";
    private static final String SORT_SOURCE = "Source A-Z";

    private static final String PRICE_AVERAGE = "Average Price";
    private static final String PRICE_LOWEST = "Lowest Price";
    private static final String PRICE_HIGHEST = "Highest Price";

    private static final String RANGE_6_MONTHS = "Last 6 Months";
    private static final String RANGE_12_MONTHS = "Last 12 Months";

    public DashboardScreen(Stage stage, User user,
                           AuthService auth,
                           ApiService scraper,
                           HistoryService history) {
        this.primaryStage = stage;
        this.loggedInUser = user;
        this.authService = auth;
        this.scraperService = scraper;
        this.historyService = history;
        this.cacheService = new CacheService();
        build();
        refreshLoyaltyCard();
    }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color:" + BG_MAIN + ";");

        BorderPane dashboardShell = new BorderPane();
        dashboardShell.setTop(buildTopBar());
        dashboardShell.setCenter(buildMainContent());

        root.setLeft(buildSidebar());
        root.setCenter(dashboardShell);
    }

    // Sidebar

    private VBox buildSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.setPrefWidth(250);
        sidebar.setMinWidth(250);
        sidebar.setStyle(
                "-fx-background-color:" + BG_SIDEBAR + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:0 1 0 0;");

        HBox logo = new HBox(10);
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(24, 18, 24, 18));

        StackPane badge = new StackPane();
        Rectangle badgeBg = new Rectangle(38, 38);
        badgeBg.setArcWidth(8);
        badgeBg.setArcHeight(8);
        badgeBg.setFill(Color.web(LOGO_GREEN));
        Label ppText = lbl("PP", 12, FontWeight.EXTRA_BOLD, "#FFFFFF");
        badge.getChildren().addAll(badgeBg, ppText);

        HBox brand = new HBox(0,
                lbl("Price", 20, FontWeight.EXTRA_BOLD, TEXT_W),
                lbl("Pulse", 20, FontWeight.EXTRA_BOLD, LOGO_GREEN));
        VBox logoText = new VBox(2, brand, lbl("Track Smarter. Buy Better.", 10, FontWeight.NORMAL, TEXT_M));
        logo.getChildren().addAll(badge, logoText);

        VBox nav = new VBox(8);
        nav.setPadding(new Insets(8, 16, 8, 16));
        nav.getChildren().addAll(
                navItem("⌂", "Dashboard", true, this::showDashboardHome),
                navItem("⌕", "Product Search", false, this::focusSearch),
                navItem("▥", "Analytics", false, this::showAnalyticsDialog),
                navItem("◷", "History", false, this::showHistoryDialog),
                navItem("◇", "Best Deals", false, this::showBestDealsOnly)
        );

        VBox tools = new VBox(8);
        tools.setPadding(new Insets(14, 16, 8, 16));
        tools.getChildren().addAll(
                navItem("▽", "Filter", false, this::openFilterDialog),
                navItem("⊗", "Clear Filter", false, this::clearFilters)
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        HBox logoutRow = new HBox(10);
        logoutRow.setAlignment(Pos.CENTER_LEFT);
        logoutRow.setPadding(new Insets(18, 18, 22, 18));
        logoutRow.setCursor(Cursor.HAND);
        Label logoutIco = lbl("↪", 16, FontWeight.NORMAL, TEXT_M);
        Label logoutTxt = lbl("Logout", 13, FontWeight.NORMAL, TEXT_M);
        logoutRow.getChildren().addAll(logoutIco, logoutTxt);
        logoutRow.setOnMouseClicked(e -> handleLogout());
        logoutRow.setOnMouseEntered(e -> {
            logoutTxt.setTextFill(Color.web(TEXT_W));
            logoutIco.setTextFill(Color.web(GREEN));
        });
        logoutRow.setOnMouseExited(e -> {
            logoutTxt.setTextFill(Color.web(TEXT_M));
            logoutIco.setTextFill(Color.web(TEXT_M));
        });

        sidebar.getChildren().addAll(logo, hDivider(), nav, hDivider(), tools, spacer, buildAboutCard(), hDivider(), logoutRow);
        return sidebar;
    }

    private HBox navItem(String icon, String text, boolean active, Runnable action) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 12, 12, 12));
        row.setCursor(Cursor.HAND);
        row.setMaxWidth(Double.MAX_VALUE);

        Label iconLabel = lbl(icon, 17, FontWeight.BOLD, active ? BLUE : TEXT_M);
        Label textLabel = lbl(text, 14, active ? FontWeight.BOLD : FontWeight.NORMAL, active ? BLUE : TEXT_M);
        row.getChildren().addAll(iconLabel, textLabel);
        setNavStyle(row, active);

        row.setOnMouseClicked(e -> {
            if (action != null) action.run();
        });
        row.setOnMouseEntered(e -> {
            if (!active) {
                row.setStyle("-fx-background-color:" + BG_CARD2 + ";-fx-background-radius:8;");
                iconLabel.setTextFill(Color.web(BLUE));
                textLabel.setTextFill(Color.web(TEXT_W));
            }
        });
        row.setOnMouseExited(e -> {
            if (!active) {
                setNavStyle(row, false);
                iconLabel.setTextFill(Color.web(TEXT_M));
                textLabel.setTextFill(Color.web(TEXT_M));
            }
        });
        return row;
    }

    private void setNavStyle(HBox row, boolean active) {
        if (active) {
            row.setStyle(
                    "-fx-background-color:" + BLUE_SOFT + ";"
                            + "-fx-background-radius:8;"
                            + "-fx-border-radius:8;");
        } else {
            row.setStyle("-fx-background-color:transparent;-fx-background-radius:8;");
        }
    }

    private VBox buildAboutCard() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        VBox.setMargin(card, new Insets(0, 16, 12, 16));
        card.setStyle(
                "-fx-background-color:#F8FBFF;"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:8;"
                        + "-fx-background-radius:8;");

        Label title = lbl("About PricePulse", 11, FontWeight.BOLD, BLUE);
        Label about = lbl("PricePulse helps you track product prices across multiple marketplaces and find the best deals in real-time.",
                12, FontWeight.NORMAL, TEXT_M);
        about.setWrapText(true);
        Label devTitle = lbl("Developer", 11, FontWeight.BOLD, BLUE);
        Label devName = lbl("Nazmul Karim Abir", 11, FontWeight.BOLD, TEXT_W);
        card.getChildren().addAll(title, about, devTitle, devName);
        return card;
    }

    private VBox buildLoyaltyCard() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(16));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:10;"
                        + "-fx-background-radius:10;");
        VBox.setMargin(card, new Insets(0, 16, 20, 16));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        StackPane gemPane = new StackPane();
        Rectangle gemBg = new Rectangle(34, 34);
        gemBg.setArcWidth(8);
        gemBg.setArcHeight(8);
        gemBg.setFill(Color.web(GREEN_SOFT));
        gemPane.getChildren().addAll(gemBg, lbl("◆", 15, FontWeight.BOLD, GREEN));
        header.getChildren().addAll(gemPane, lbl("LOYALTY PROGRAM", 11, FontWeight.BOLD, TEXT_W));

        loyaltyDiscountLabel = lbl("0%", 34, FontWeight.EXTRA_BOLD, GREEN);
        loyaltyDiscountLabel.setAlignment(Pos.CENTER);
        loyaltyDiscountLabel.setMaxWidth(Double.MAX_VALUE);
        Label discWord = lbl("Discount", 16, FontWeight.BOLD, GREEN);
        discWord.setAlignment(Pos.CENTER);
        discWord.setMaxWidth(Double.MAX_VALUE);

        loyaltySearchCount = lbl("Search more to earn rewards!", 12, FontWeight.NORMAL, TEXT_M);
        loyaltyTierLabel = lbl("Bronze Member", 12, FontWeight.NORMAL, AMBER);

        loyaltyProgress = new ProgressBar(0.0);
        loyaltyProgress.setMaxWidth(Double.MAX_VALUE);
        loyaltyProgress.setPrefHeight(7);
        loyaltyProgress.setStyle(
                "-fx-accent:" + GREEN + ";"
                        + "-fx-control-inner-background:" + BG_CARD2 + ";"
                        + "-fx-background-radius:4;");

        loyaltyProgressLabel = lbl("0 / 5", 11, FontWeight.BOLD, GREEN);
        loyaltyProgressLabel.setMaxWidth(Double.MAX_VALUE);
        loyaltyProgressLabel.setAlignment(Pos.CENTER_RIGHT);

        Button viewBtn = outlineButton("View Benefits", TEXT_W, BORDER);
        viewBtn.setOnAction(e -> showBenefitsDialog());

        card.getChildren().addAll(
                header, loyaltyDiscountLabel, discWord,
                loyaltySearchCount, loyaltyTierLabel,
                loyaltyProgress, loyaltyProgressLabel, viewBtn
        );
        return card;
    }

    // Top bar

    private HBox buildTopBar() {
        HBox bar = new HBox(16);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 24, 0, 20));
        bar.setPrefHeight(78);
        bar.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER_SOFT + ";"
                        + "-fx-border-width:0 0 1 0;");

        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(0, 10, 0, 12));
        searchBox.setStyle(
                "-fx-background-color:" + SEARCH_BG + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:7;"
                        + "-fx-background-radius:7;");
        searchBox.setPrefHeight(46);
        searchBox.setPrefWidth(720);
        searchBox.setMaxWidth(760);

        Label searchIcon = lbl("⌕", 22, FontWeight.NORMAL, TEXT_M);
        searchField = new TextField();
        searchField.setPromptText("Search products across Amazon, Daraz, Alibaba...");
        searchField.setStyle(
                "-fx-background-color:transparent;"
                        + "-fx-text-fill:" + TEXT_W + ";"
                        + "-fx-prompt-text-fill:" + TEXT_D + ";"
                        + "-fx-font-size:13px;"
                        + "-fx-border-width:0;");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.setOnAction(e -> handleSearch());

        Label cmdK = lbl("⌘K", 11, FontWeight.NORMAL, TEXT_M);
        cmdK.setPadding(new Insets(4, 8, 4, 8));
        cmdK.setStyle(
                "-fx-background-color:" + BG_CARD2 + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:5;"
                        + "-fx-background-radius:5;");

        searchBox.getChildren().addAll(searchIcon, searchField, cmdK);
        searchBox.setOnMouseClicked(e -> focusSearch());

        HBox liveBox = new HBox(6);
        liveBox.setAlignment(Pos.CENTER);
        liveBox.setPadding(new Insets(8, 16, 8, 16));
        liveBox.setMinWidth(92);
        liveBox.setPrefHeight(46);
        liveBox.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;");
        statusDot = lbl("●", 11, FontWeight.BOLD, GREEN);
        liveBox.getChildren().addAll(statusDot, lbl("Live", 13, FontWeight.BOLD, GREEN));

        StackPane bellPane = new StackPane();
        Label bell = lbl("♧", 22, FontWeight.NORMAL, TEXT_D);
        StackPane badge = new StackPane();
        Circle badgeBg = new Circle(7, Color.web(GREEN));
        Label badgeNum = lbl("3", 8, FontWeight.BOLD, BG_MAIN);
        badge.getChildren().addAll(badgeBg, badgeNum);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        bellPane.getChildren().addAll(bell, badge);
        bellPane.setPadding(new Insets(0, 10, 0, 8));
        bellPane.setCursor(Cursor.HAND);
        bellPane.setOnMouseClicked(e -> showNotifications());

        StackPane avatarPane = new StackPane();
        Circle avatarBg = new Circle(20, Color.web("#E2E8F0"));
        Label avatarLbl = lbl(getInitials(loggedInUser.getUsername()), 13, FontWeight.BOLD, TEXT_M);
        avatarPane.getChildren().addAll(avatarBg, avatarLbl);

        userNameLabel = lbl(loggedInUser.getUsername(), 13, FontWeight.NORMAL, TEXT_W);
        userTierLabel = lbl("Bronze Member", 11, FontWeight.NORMAL, AMBER);
        VBox userInfo = new VBox(2, userNameLabel, userTierLabel);

        Label chevron = lbl("⌄", 15, FontWeight.BOLD, TEXT_M);
        HBox userBox = new HBox(10, avatarPane, userInfo, chevron);
        userBox.setAlignment(Pos.CENTER_LEFT);
        userBox.setCursor(Cursor.HAND);
        userBox.setOnMouseClicked(e -> showUserMenu(userBox));

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        bar.getChildren().addAll(searchBox, topSpacer, liveBox, bellPane, userBox);
        return bar;
    }

    // Main content

    private ScrollPane buildMainContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(28, 22, 24, 22));
        content.setStyle("-fx-background-color:" + BG_MAIN + ";");

        HBox headerRow = buildMockupHeaderRow();
        HBox filterToolbar = buildFilterToolbar();
        HBox tableAndComparison = new HBox(14);
        tableAndComparison.setAlignment(Pos.TOP_LEFT);
        VBox deals = buildDealsTable();
        VBox comparison = buildRightRail();
        HBox.setHgrow(deals, Priority.ALWAYS);
        tableAndComparison.getChildren().addAll(deals, comparison);

        content.getChildren().addAll(
                headerRow,
                filterToolbar,
                tableAndComparison,
                buildBottomStatusBar()
        );

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color:" + BG_MAIN + ";"
                        + "-fx-background:" + BG_MAIN + ";"
                        + "-fx-border-width:0;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private HBox buildMockupHeaderRow() {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16, 10, 12, 10));

        Label topDealsFor = lbl("Top Deals for ", 18, FontWeight.BOLD, TEXT_W);
        dealsQueryLabel = lbl("\"laptop\"", 18, FontWeight.BOLD, GREEN);
        HBox title = new HBox(0, topDealsFor, dealsQueryLabel);
        title.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().add(title);
        return row;
    }

    private HBox buildFilterToolbar() {
        HBox toolbar = new HBox(16);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(18));
        toolbar.setStyle(cardStyle(8));

        marketplaceCombo = smallCombo(List.of("All Marketplaces", "Amazon", "Daraz", "Alibaba", "Flipkart"), "All Marketplaces");
        marketplaceCombo.setPrefWidth(180);
        marketplaceCombo.setOnAction(e -> {
            activeSources.clear();
            String selected = marketplaceCombo.getValue();
            if (selected != null && !"All Marketplaces".equals(selected)) {
                activeSources.add(selected);
            }
            renderCurrentDeals();
        });

        categoryCombo = smallCombo(List.of("All Categories", "Laptop", "Phone", "Book", "Accessories"), categoryFilter);
        categoryCombo.setPrefWidth(168);
        categoryCombo.setOnAction(e -> {
            categoryFilter = categoryCombo.getValue();
            renderCurrentDeals();
        });

        quickPriceCombo = smallCombo(List.of("Price Range", "Under $700", "$700 - $1000", "$1000+"), priceRangeFilter);
        quickPriceCombo.setPrefWidth(160);
        quickPriceCombo.setOnAction(e -> {
            priceRangeFilter = quickPriceCombo.getValue();
            renderCurrentDeals();
        });

        quickDiscountCombo = smallCombo(List.of("Discount", "10%+", "20%+", "30%+"), discountQuickFilter);
        quickDiscountCombo.setPrefWidth(148);
        quickDiscountCombo.setOnAction(e -> {
            discountQuickFilter = quickDiscountCombo.getValue();
            renderCurrentDeals();
        });

        quickStockCombo = smallCombo(List.of("Stock Status", "In Stock", "Out of Stock"), stockQuickFilter);
        quickStockCombo.setPrefWidth(168);
        quickStockCombo.setOnAction(e -> {
            stockQuickFilter = quickStockCombo.getValue();
            renderCurrentDeals();
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button filterBtn = filledButton("▽  Filter");
        filterBtn.setPrefWidth(112);
        filterBtn.setOnAction(e -> openFilterDialog());

        Button clearBtn = outlineButton("Clear Filter", TEXT_M, BORDER);
        clearBtn.setPrefWidth(132);
        clearBtn.setOnAction(e -> clearFilters());

        toolbar.getChildren().addAll(
                marketplaceCombo, categoryCombo, quickPriceCombo,
                quickDiscountCombo, quickStockCombo, sp, filterBtn, clearBtn
        );
        return toolbar;
    }

    private HBox buildStatCards() {
        HBox row = new HBox(14);
        row.setMaxWidth(Double.MAX_VALUE);

        statTotalSearches = lbl(formatInt(getCurrentSearchCount()), 26, FontWeight.NORMAL, TEXT_W);
        statTotalSearchesPct = lbl("↑ 18%", 11, FontWeight.BOLD, GREEN);
        statBestDeals = lbl("0", 26, FontWeight.NORMAL, TEXT_W);
        statBestDealsPct = lbl("↑ 24%", 11, FontWeight.BOLD, GREEN);
        statAvgSavings = lbl("$0.00", 26, FontWeight.NORMAL, TEXT_W);
        statAvgSavingsPct = lbl("↑ 12%", 11, FontWeight.BOLD, GREEN);
        statTotalSavings = lbl("$0", 26, FontWeight.NORMAL, TEXT_W);
        statTotalSavingsPct = lbl("↑ 28%", 11, FontWeight.BOLD, GREEN);

        VBox c1 = statCard("Total Searches", statTotalSearches, statTotalSearchesPct,
                "vs last month", new double[]{60, 55, 70, 65, 80, 75, 90});
        VBox c2 = statCard("Best Deals Found", statBestDeals, statBestDealsPct,
                "vs last month", new double[]{40, 50, 45, 60, 55, 70, 68});
        VBox c3 = statCard("Avg. Savings", statAvgSavings, statAvgSavingsPct,
                "per deal", new double[]{50, 60, 55, 70, 65, 80, 75});
        VBox c4 = statCard("Total Savings", statTotalSavings, statTotalSavingsPct,
                "vs last month", new double[]{30, 50, 60, 55, 80, 85, 95});
        VBox c5 = buildFilterCard();

        for (VBox c : List.of(c1, c2, c3, c4)) {
            HBox.setHgrow(c, Priority.ALWAYS);
        }
        row.getChildren().addAll(c1, c2, c3, c4, c5);
        return row;
    }

    private VBox statCard(String title, Label valueLabel, Label pctLabel, String subText, double[] sparkData) {
        VBox card = new VBox(0);
        card.setPadding(new Insets(18, 18, 14, 18));
        card.setStyle(cardStyle(8));

        Label titleLbl = lbl(title, 12, FontWeight.NORMAL, TEXT_M);
        titleLbl.setPadding(new Insets(0, 0, 8, 0));

        HBox topRow = new HBox(8, valueLabel, pctLabel);
        topRow.setAlignment(Pos.BASELINE_LEFT);

        Label sub = lbl(subText, 11, FontWeight.NORMAL, TEXT_M);
        sub.setPadding(new Insets(3, 0, 9, 0));

        Canvas spark = drawSparkline(sparkData, 112, 34);
        card.getChildren().addAll(titleLbl, topRow, sub, spark);
        return card;
    }

    private Canvas drawSparkline(double[] vals, double w, double h) {
        Canvas c = new Canvas(w, h);
        GraphicsContext gc = c.getGraphicsContext2D();

        double min = Arrays.stream(vals).min().orElse(0);
        double max = Arrays.stream(vals).max().orElse(1);
        double range = Math.max(max - min, 1);

        gc.setStroke(Color.web(GREEN));
        gc.setLineWidth(1.8);
        gc.beginPath();
        for (int i = 0; i < vals.length; i++) {
            double x = i * (w / Math.max(1, vals.length - 1));
            double y = h - ((vals[i] - min) / range) * (h - 4) - 2;
            if (i == 0) gc.moveTo(x, y);
            else gc.lineTo(x, y);
        }
        gc.stroke();
        return c;
    }

    private VBox buildFilterCard() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(14));
        card.setMinWidth(176);
        card.setPrefWidth(176);
        card.setAlignment(Pos.TOP_CENTER);
        card.setStyle(cardStyle(8));

        Button applyBtn = primaryOutlineButton("⌯  Apply Filters");
        applyBtn.setOnAction(e -> openFilterDialog());

        Button clearBtn = outlineButton("Clear", TEXT_W, BORDER);
        clearBtn.setOnAction(e -> clearFilters());

        filterSummaryLabel = lbl("No filters active", 10, FontWeight.NORMAL, TEXT_D);
        filterSummaryLabel.setAlignment(Pos.CENTER);
        filterSummaryLabel.setMaxWidth(Double.MAX_VALUE);

        card.getChildren().addAll(applyBtn, clearBtn, filterSummaryLabel);
        return card;
    }

    // Deals table

    private VBox buildDealsTable() {
        VBox wrapper = new VBox(0);
        wrapper.setStyle(cardStyle(8));
        VBox.setVgrow(wrapper, Priority.ALWAYS);
        HBox.setHgrow(wrapper, Priority.ALWAYS);

        dealsTableBox = new VBox(0);
        wrapper.getChildren().addAll(buildTableColHeader(), dealsTableBox, buildDealsFooter());
        renderCurrentDeals();
        return wrapper;
    }

    private HBox buildTableColHeader() {
        HBox row = new HBox(0);
        row.setPadding(new Insets(16, 18, 16, 18));
        row.setStyle(
                "-fx-background-color:" + BG_PANEL + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:0 0 1 0;");
        row.getChildren().addAll(
                colHdr("#", 36, Pos.CENTER),
                colHdr("Product", 255, Pos.CENTER_LEFT),
                colHdr("Current Price", 116, Pos.CENTER),
                colHdr("Old Price", 106, Pos.CENTER),
                colHdr("Source", 112, Pos.CENTER),
                colHdr("Discount", 104, Pos.CENTER),
                colHdr("Stock", 116, Pos.CENTER),
                colHdr("Action", 84, Pos.CENTER)
        );
        return row;
    }

    private HBox buildDealsFooter() {
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(14, 18, 14, 18));
        footer.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER_SOFT + ";"
                        + "-fx-border-width:1 0 0 0;");

        resultsCountLabel = lbl("Showing 0 results", 12, FontWeight.NORMAL, TEXT_M);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button viewAll = primaryOutlineButton("View All Deals  →");
        viewAll.setPrefWidth(156);
        viewAll.setOnAction(e -> showDashboardHome());

        footer.getChildren().addAll(resultsCountLabel, sp, viewAll);
        return footer;
    }

    private Label colHdr(String text, double w, Pos align) {
        Label l = lbl(text, 11, FontWeight.NORMAL, TEXT_M);
        l.setMinWidth(w);
        l.setPrefWidth(w);
        l.setAlignment(align);
        return l;
    }

    private void renderCurrentDeals() {
        if (dealsTableBox == null) return;

        List<DashboardDeal> base = hasSearched
                ? buildDealsFromProducts(lastSearchResults)
                : createDefaultDeals();
        List<DashboardDeal> deals = applyFiltersAndSort(base);
        renderDeals(deals, lastQuery);
    }

    private void renderDeals(List<DashboardDeal> deals, String query) {
        renderedDeals = new ArrayList<>(deals);
        dealsQueryLabel.setText("\"" + (query == null || query.isBlank() ? "products" : query) + "\"");
        dealsTableBox.getChildren().clear();

        if (deals.isEmpty()) {
            Label empty = lbl("No products match the current filters.", 13, FontWeight.NORMAL, TEXT_M);
            empty.setPadding(new Insets(24));
            dealsTableBox.getChildren().add(empty);
        } else {
            for (int i = 0; i < deals.size(); i++) {
                DashboardDeal displayDeal = deals.get(i).displayedAt(i + 1, i == 0);
                dealsTableBox.getChildren().add(buildTableRow(displayDeal));
            }
        }

        if (resultsCountLabel != null) {
            resultsCountLabel.setText(deals.isEmpty()
                    ? "Showing 0 results"
                    : "Showing 1 to " + deals.size() + " of " + deals.size() + " results");
        }

        updateFilterSummary();
        updateStatCardsFromDeals(deals);
        updateBottomChartsFromDeals(deals);
    }

    private List<DashboardDeal> createDefaultDeals() {
        List<DashboardDeal> deals = new ArrayList<>();
        deals.add(new DashboardDeal(1, true, "ASUS ROG Strix G16", "Gaming Laptop",
                "$899.99", "$1,299.99", 899.99, 1299.99, "$", 4.6,
                "Amazon", 31, "BEST DEAL", true, null));
        deals.add(new DashboardDeal(2, false, "Dell Inspiron 15 3520", "Business Laptop",
                "$949.00", "$1,199.00", 949.00, 1199.00, "$", 4.2,
                "Daraz", 21, "GOOD DEAL", true, null));
        deals.add(new DashboardDeal(3, false, "MacBook Air M2 13-inch", "Apple Laptop",
                "$1,099.00", "$1,299.00", 1099.00, 1299.00, "$", 4.7,
                "Amazon", 15, "PREMIUM", true, null));
        deals.add(new DashboardDeal(4, false, "Lenovo IdeaPad Slim 3", "Everyday Laptop",
                "$749.00", "$899.00", 749.00, 899.00, "$", 4.1,
                "Alibaba", 17, "BUDGET PICK", true, null));
        deals.add(new DashboardDeal(5, false, "HP Pavilion 14", "Performance Laptop",
                "$699.00", "$799.00", 699.00, 799.00, "$", 4.0,
                "Flipkart", 13, "FLASH DEAL", false, null));
        deals.add(new DashboardDeal(6, false, "Acer Aspire 5", "Thin & Light Laptop",
                "$649.00", "$749.00", 649.00, 749.00, "$", 3.9,
                "Daraz", 13, "VALUE DEAL", true, null));
        return deals;
    }

    private List<DashboardDeal> buildDealsFromProducts(List<Product> products) {
        List<DashboardDeal> deals = new ArrayList<>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            double effective = safeNumber(p.getEffectivePrice());
            double original = safeNumber(p.getOriginalPrice());
            double discount = Math.max(0.0, getProductDiscountPercent(p));
            String currency = safeText(p.getCurrency(), "$");
            String oldPrice = original > 0 ? formatCurrency(original, currency) : "—";
            String priceText = effective > 0
                    ? formatCurrency(effective, currency)
                    : safeText(p.getFormattedPrice(), formatCurrency(0, currency));
            String badge = badgeForDiscount(discount);

            deals.add(new DashboardDeal(
                    i + 1,
                    i == 0,
                    truncate(safeText(p.getTitle(), "Untitled product"), 42),
                    safeText(p.getSource(), "Unknown source"),
                    priceText,
                    oldPrice,
                    effective,
                    original,
                    currency,
                    safeNumber(p.getRating()),
                    safeText(p.getSource(), "Unknown"),
                    discount,
                    badge,
                    isProductInStock(p),
                    p
            ));
        }
        return deals;
    }

    private List<DashboardDeal> applyFiltersAndSort(List<DashboardDeal> base) {
        List<DashboardDeal> filtered = base.stream()
                .filter(d -> activeSources.isEmpty() || activeSources.contains(d.source))
                .filter(d -> d.rating >= minRatingFilter)
                .filter(d -> d.discountPercent >= minDiscountFilter)
                .filter(d -> d.effectivePrice <= maxPriceFilter)
                .filter(d -> !onlyInStockFilter || d.inStock)
                .filter(this::matchesQuickFilters)
                .collect(Collectors.toCollection(ArrayList::new));

        Comparator<DashboardDeal> comparator = switch (sortMode) {
            case SORT_LOWEST_PRICE -> Comparator.comparingDouble(d -> d.effectivePrice);
            case SORT_HIGHEST_DISCOUNT -> Comparator.comparingDouble((DashboardDeal d) -> d.discountPercent).reversed();
            case SORT_HIGHEST_RATING -> Comparator.comparingDouble((DashboardDeal d) -> d.rating).reversed();
            case SORT_SOURCE -> Comparator.comparing((DashboardDeal d) -> d.source.toLowerCase(Locale.ROOT))
                    .thenComparingDouble(d -> d.effectivePrice);
            default -> Comparator.comparingDouble((DashboardDeal d) -> d.discountPercent).reversed()
                    .thenComparing(Comparator.comparingDouble((DashboardDeal d) -> d.rating).reversed())
                    .thenComparingDouble(d -> d.effectivePrice);
        };
        filtered.sort(comparator);
        return filtered.stream().limit(12).collect(Collectors.toList());
    }

    private boolean matchesQuickFilters(DashboardDeal d) {
        if (categoryFilter != null && !"All Categories".equals(categoryFilter)) {
            String text = (d.name + " " + d.subTitle).toLowerCase(Locale.ROOT);
            String cat = categoryFilter.toLowerCase(Locale.ROOT);
            if ("accessories".equals(cat)) {
                if (!(text.contains("mouse") || text.contains("keyboard") || text.contains("charger")
                        || text.contains("headphone") || text.contains("monitor") || text.contains("storage"))) {
                    return false;
                }
            } else if (!text.contains(cat)) {
                return false;
            }
        }

        if ("Under $700".equals(priceRangeFilter) && d.effectivePrice >= 700) return false;
        if ("$700 - $1000".equals(priceRangeFilter) && (d.effectivePrice < 700 || d.effectivePrice > 1000)) return false;
        if ("$1000+".equals(priceRangeFilter) && d.effectivePrice < 1000) return false;

        if ("10%+".equals(discountQuickFilter) && d.discountPercent < 10) return false;
        if ("20%+".equals(discountQuickFilter) && d.discountPercent < 20) return false;
        if ("30%+".equals(discountQuickFilter) && d.discountPercent < 30) return false;

        if ("In Stock".equals(stockQuickFilter) && !d.inStock) return false;
        return !"Out of Stock".equals(stockQuickFilter) || !d.inStock;
    }

    private HBox buildTableRow(DashboardDeal d) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 18, 14, 18));
        row.setCursor(Cursor.HAND);
        styleTableRow(row, false);
        row.setOnMouseEntered(e -> styleTableRow(row, true));
        row.setOnMouseExited(e -> styleTableRow(row, false));
        row.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                showProductDetails(d.product, d);
            }
        });

        StackPane rankPane = new StackPane();
        rankPane.setMinWidth(36);
        rankPane.setPrefWidth(36);
        rankPane.getChildren().add(lbl(String.valueOf(d.rank), 13, FontWeight.NORMAL, TEXT_W));

        StackPane imgBox = new StackPane();
        Rectangle imgBg = new Rectangle(44, 38);
        imgBg.setArcWidth(8);
        imgBg.setArcHeight(8);
        imgBg.setFill(Color.web(productThumbColor(d.source)));
        imgBg.setStroke(Color.web(BORDER));
        Label imgIco = lbl(productIcon(d), 17, FontWeight.BOLD, "#FFFFFF");
        imgBox.getChildren().addAll(imgBg, imgIco);

        VBox nameBox = new VBox(4,
                lbl(d.name, 13, FontWeight.BOLD, TEXT_W),
                lbl(d.subTitle, 13, FontWeight.NORMAL, TEXT_M));
        nameBox.setPadding(new Insets(0, 0, 0, 10));
        HBox productCell = new HBox(8, imgBox, nameBox);
        productCell.setAlignment(Pos.CENTER_LEFT);
        productCell.setMinWidth(255);
        productCell.setPrefWidth(255);

        Label priceCell = lbl(d.priceText, 13, FontWeight.BOLD, GREEN);
        priceCell.setMinWidth(116);
        priceCell.setPrefWidth(116);
        priceCell.setAlignment(Pos.CENTER);

        Label origCell = lbl(d.oldPriceText, 11, FontWeight.NORMAL, TEXT_M);
        origCell.setStyle("-fx-strikethrough:true;-fx-text-fill:" + TEXT_M + ";");
        origCell.setMinWidth(106);
        origCell.setPrefWidth(106);
        origCell.setAlignment(Pos.CENTER);

        HBox sourceCell = new HBox(8, sourceLogo(d.source), lbl(d.source, 11, FontWeight.NORMAL, TEXT_M));
        sourceCell.setAlignment(Pos.CENTER);
        sourceCell.setMinWidth(112);
        sourceCell.setPrefWidth(112);

        Label discCell = pillLabel(Math.round(d.discountPercent) + "% OFF", GREEN, GREEN_DARK);
        discCell.setMinWidth(104);
        discCell.setPrefWidth(104);
        discCell.setAlignment(Pos.CENTER);

        HBox stockCell = new HBox(6);
        stockCell.setAlignment(Pos.CENTER);
        stockCell.setMinWidth(116);
        stockCell.setPrefWidth(116);
        stockCell.getChildren().addAll(
                lbl("●", 9, FontWeight.BOLD, d.inStock ? GREEN : RED),
                lbl(d.inStock ? "In Stock" : "Out of Stock", 11, FontWeight.NORMAL, d.inStock ? TEXT_M : RED)
        );

        HBox actionCell = new HBox(12);
        actionCell.setAlignment(Pos.CENTER);
        actionCell.setMinWidth(84);
        actionCell.setPrefWidth(84);
        Label star = lbl("☆", 18, FontWeight.NORMAL, TEXT_M);
        Label open = lbl("↗", 16, FontWeight.BOLD, TEXT_M);
        star.setCursor(Cursor.HAND);
        open.setCursor(Cursor.HAND);
        star.setOnMouseClicked(e -> {
            e.consume();
            star.setText("★");
            star.setTextFill(Color.web(BLUE));
        });
        open.setOnMouseClicked(e -> {
            e.consume();
            showProductDetails(d.product, d);
        });
        actionCell.getChildren().addAll(star, open);

        row.getChildren().addAll(
                rankPane, productCell, priceCell, origCell,
                sourceCell, discCell, stockCell, actionCell
        );
        return row;
    }

    private String productThumbColor(String source) {
        return switch (safeText(source, "")) {
            case "Amazon" -> "#312E81";
            case "Daraz" -> "#EA580C";
            case "Alibaba" -> "#F97316";
            case "Flipkart" -> "#2563EB";
            default -> "#475569";
        };
    }

    private String productIcon(DashboardDeal d) {
        String haystack = (d.name + " " + d.subTitle).toLowerCase(Locale.ROOT);
        if (haystack.contains("phone")) return "☎";
        if (haystack.contains("book")) return "B";
        if (haystack.contains("mouse") || haystack.contains("keyboard")) return "⌘";
        return "▰";
    }

    private Label sourceLogo(String source) {
        String safe = safeText(source, "");
        String mark = switch (safe) {
            case "Amazon" -> "a";
            case "Daraz" -> "♦";
            case "Alibaba" -> "a";
            case "Flipkart" -> "▣";
            default -> safe.isBlank() ? "•" : safe.substring(0, 1).toUpperCase(Locale.ROOT);
        };
        Label logo = lbl(mark, 18, FontWeight.EXTRA_BOLD, sourceColor(source));
        logo.setMinWidth(22);
        logo.setAlignment(Pos.CENTER);
        return logo;
    }

    private void styleTableRow(HBox row, boolean hover) {
        row.setStyle(
                "-fx-background-color:" + (hover ? BG_ROW_HOVER : "transparent") + ";"
                        + "-fx-border-color:" + BORDER_SOFT + ";"
                        + "-fx-border-width:0 0 1 0;");
    }

    private String buildStars(double rating) {
        int full = (int) Math.floor(Math.max(0, Math.min(5, rating)));
        boolean half = rating - full >= 0.3 && full < 5;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < full; i++) sb.append("★");
        if (half) sb.append("½");
        for (int i = full + (half ? 1 : 0); i < 5; i++) sb.append("☆");
        return sb.toString();
    }

    private String sourceColor(String source) {
        return switch (safeText(source, "")) {
            case "Amazon" -> AMBER;
            case "Daraz" -> ORANGE;
            case "Alibaba" -> "#FF6B6B";
            case "Flipkart" -> BLUE;
            default -> GREEN;
        };
    }

    private Label buildDealBadge(String badge) {
        String[] colors = dealBadgeColors(badge);
        Label l = new Label(badgeIcon(badge) + " " + badge);
        l.setFont(Font.font("System", FontWeight.EXTRA_BOLD, 10));
        l.setTextFill(Color.web(colors[0]));
        l.setPadding(new Insets(5, 10, 5, 10));
        l.setStyle(
                "-fx-background-color:" + colors[1] + ";"
                        + "-fx-border-radius:5;"
                        + "-fx-background-radius:5;");
        return l;
    }

    private String[] dealBadgeColors(String badge) {
        return switch (safeText(badge, "")) {
            case "BEST DEAL" -> new String[]{RED, RED_DARK};
            case "HOT", "FLASH DEAL" -> new String[]{AMBER, "#3B2B02"};
            case "PREMIUM" -> new String[]{AMBER, "#2F2408"};
            case "BUDGET PICK" -> new String[]{GREEN, GREEN_DARK};
            case "GOOD DEAL" -> new String[]{GREEN, GREEN_DARK};
            case "VALUE DEAL" -> new String[]{GREEN, GREEN_DARK};
            default -> new String[]{TEXT_M, BG_CARD2};
        };
    }

    private String badgeIcon(String badge) {
        return switch (safeText(badge, "")) {
            case "BEST DEAL" -> "🔥";
            case "FLASH DEAL" -> "⚡";
            case "PREMIUM" -> "★";
            case "BUDGET PICK" -> "✤";
            case "GOOD DEAL" -> "●";
            case "VALUE DEAL" -> "●";
            default -> "•";
        };
    }

    private String badgeForDiscount(double disc) {
        if (disc >= 25) return "BEST DEAL";
        if (disc >= 18) return "GOOD DEAL";
        if (disc >= 12) return "FLASH DEAL";
        if (disc >= 8) return "VALUE DEAL";
        return "DEAL";
    }

    private VBox buildRightRail() {
        VBox rail = new VBox(16);
        rail.setPrefWidth(360);
        rail.setMinWidth(340);
        rail.getChildren().addAll(buildPriceComparisonCard(), buildBarChartCard());
        return rail;
    }

    private VBox buildPriceComparisonCard() {
        VBox card = new VBox(16);
        card.setPadding(new Insets(18));
        card.setPrefWidth(360);
        card.setMinWidth(340);
        card.setStyle(cardStyle(8));

        Label title = lbl("Price Comparison", 18, FontWeight.BOLD, TEXT_W);

        HBox productSummary = new HBox(12);
        productSummary.setAlignment(Pos.CENTER_LEFT);
        StackPane image = new StackPane();
        Rectangle imageBg = new Rectangle(72, 52);
        imageBg.setArcWidth(8);
        imageBg.setArcHeight(8);
        imageBg.setFill(Color.web("#312E81"));
        imageBg.setStroke(Color.web(BORDER));
        image.getChildren().addAll(imageBg, lbl("▰", 24, FontWeight.BOLD, "#FFFFFF"));
        comparisonTitleLabel = lbl("ASUS ROG Strix G16", 13, FontWeight.BOLD, TEXT_W);
        comparisonSubtitleLabel = lbl("Gaming Laptop", 13, FontWeight.NORMAL, TEXT_M);
        VBox productText = new VBox(4, comparisonTitleLabel, comparisonSubtitleLabel);
        productSummary.getChildren().addAll(image, productText);

        comparisonProductCombo = smallCombo(List.of("Select product"), "Select product");
        comparisonProductCombo.setMaxWidth(Double.MAX_VALUE);
        comparisonProductCombo.setOnAction(e -> updatePriceComparisonRows());

        priceComparisonRowsBox = new VBox(0);
        priceComparisonRowsBox.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;");

        comparisonNoteLabel = lbl("Best prices are estimated from marketplace mock data.", 12, FontWeight.NORMAL, TEXT_D);
        comparisonNoteLabel.setWrapText(true);

        card.getChildren().addAll(title, productSummary, comparisonProductCombo, priceComparisonRowsBox, comparisonNoteLabel);
        updatePriceComparisonCard(renderedDeals);
        return card;
    }

    private void updatePriceComparisonCard(List<DashboardDeal> deals) {
        if (comparisonProductCombo == null || priceComparisonRowsBox == null) return;

        List<String> names = deals.stream()
                .map(d -> d.name)
                .distinct()
                .collect(Collectors.toList());
        if (names.isEmpty()) {
            comparisonProductCombo.setItems(FXCollections.observableArrayList("No products"));
            comparisonProductCombo.setValue("No products");
            updatePriceComparisonRows();
            return;
        }

        String current = comparisonProductCombo.getValue();
        comparisonProductCombo.setItems(FXCollections.observableArrayList(names));
        if (current == null || !names.contains(current)) {
            comparisonProductCombo.setValue(names.get(0));
        } else {
            comparisonProductCombo.setValue(current);
        }
        updatePriceComparisonRows();
    }

    private void updatePriceComparisonRows() {
        if (priceComparisonRowsBox == null) return;
        priceComparisonRowsBox.getChildren().clear();

        String selected = comparisonProductCombo == null ? null : comparisonProductCombo.getValue();
        Optional<DashboardDeal> selectedDeal = renderedDeals.stream()
                .filter(d -> d.name.equals(selected))
                .findFirst();

        if (selectedDeal.isEmpty()) {
            Label empty = lbl("No comparison data", 12, FontWeight.NORMAL, TEXT_D);
            empty.setPadding(new Insets(18));
            priceComparisonRowsBox.getChildren().add(empty);
            return;
        }

        DashboardDeal deal = selectedDeal.get();
        if (comparisonTitleLabel != null) comparisonTitleLabel.setText(deal.name);
        if (comparisonSubtitleLabel != null) comparisonSubtitleLabel.setText(deal.subTitle);
        Map<String, Double> prices = comparisonPrices(deal);

        HBox header = comparisonRow("Site", "Price", true, false);
        priceComparisonRowsBox.getChildren().add(header);

        prices.forEach((source, price) ->
                priceComparisonRowsBox.getChildren().add(comparisonRow(source, formatCurrency(price, deal.currency), false, false)));

        Map.Entry<String, Double> best = prices.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .orElse(Map.entry(deal.source, deal.effectivePrice));
        priceComparisonRowsBox.getChildren().add(
                comparisonRow("Best Price", formatCurrency(best.getValue(), deal.currency), false, true));
    }

    private Map<String, Double> comparisonPrices(DashboardDeal deal) {
        Map<String, Double> prices = new LinkedHashMap<>();
        double base = Math.max(1, deal.effectivePrice);
        prices.put("Amazon", roundMoney(base * 1.000));
        prices.put("Daraz", roundMoney(base * 1.021));
        prices.put("Alibaba", roundMoney(base * 0.977));
        prices.put("Flipkart", roundMoney(base * 1.034));
        prices.put("Croma", roundMoney(base * 1.055));
        prices.put(deal.source, roundMoney(base));
        return prices;
    }

    private HBox comparisonRow(String site, String price, boolean header, boolean best) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 12, 12, 12));
        row.setStyle(
                "-fx-background-color:" + (best ? GREEN_SOFT : BG_CARD) + ";"
                        + "-fx-border-color:" + BORDER_SOFT + ";"
                        + "-fx-border-width:0 0 1 0;");

        Label siteLabel = lbl(site, header || best ? 12 : 11,
                header || best ? FontWeight.BOLD : FontWeight.NORMAL,
                best ? GREEN : TEXT_M);
        Label priceLabel = lbl(price, header || best ? 12 : 11,
                header || best ? FontWeight.BOLD : FontWeight.NORMAL,
                best ? GREEN : TEXT_W);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        row.getChildren().addAll(siteLabel, sp, priceLabel);
        return row;
    }

    private double roundMoney(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // Charts

    private HBox buildBottomChartsRow() {
        HBox row = new HBox(12);
        row.setPrefHeight(260);

        VBox barCard = buildBarChartCard();
        VBox lineCard = buildLineChartCard();
        VBox donutCard = buildDonutCard();
        VBox topStore = buildTopStoreCard();

        HBox.setHgrow(barCard, Priority.ALWAYS);
        HBox.setHgrow(lineCard, Priority.ALWAYS);
        donutCard.setPrefWidth(360);
        donutCard.setMinWidth(320);
        topStore.setPrefWidth(228);
        topStore.setMinWidth(200);

        row.getChildren().addAll(barCard, lineCard, donutCard, topStore);
        updateBottomChartsFromDeals(renderedDeals);
        return row;
    }

    private VBox buildBarChartCard() {
        priceMetricCombo = smallCombo(List.of(PRICE_AVERAGE, PRICE_LOWEST, PRICE_HIGHEST), priceMetric);
        priceMetricCombo.setOnAction(e -> {
            priceMetric = priceMetricCombo.getValue();
            updateBottomChartsFromDeals(renderedDeals);
        });
        priceMetricCombo.setPrefWidth(170);
        VBox card = chartCard("Price Comparison Graph", priceMetricCombo);
        card.setPrefHeight(310);
        card.setMinHeight(290);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setTickLabelFill(Color.web(TEXT_M));
        yAxis.setTickLabelFill(Color.web(TEXT_M));
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis, "$", null));

        barChart = new BarChart<>(xAxis, yAxis);
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
        barChart.setBarGap(8);
        barChart.setCategoryGap(18);
        barChart.setPrefHeight(235);
        barChart.setMinHeight(220);
        barChart.setStyle("-fx-background-color:transparent;");
        VBox.setVgrow(barChart, Priority.ALWAYS);

        card.getChildren().add(barChart);
        updateBarChart(renderedDeals.isEmpty() ? createDefaultDeals() : renderedDeals);
        return card;
    }

    private VBox buildLineChartCard() {
        savingsRangeCombo = smallCombo(List.of(RANGE_6_MONTHS, RANGE_12_MONTHS), savingsRange);
        savingsRangeCombo.setOnAction(e -> {
            savingsRange = savingsRangeCombo.getValue();
            updateBottomChartsFromDeals(renderedDeals);
        });
        VBox card = chartCard("Savings Over Time", savingsRangeCombo);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setTickLabelFill(Color.web(TEXT_M));
        yAxis.setTickLabelFill(Color.web(TEXT_M));
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis, "$", null));

        lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setLegendVisible(false);
        lineChart.setCreateSymbols(true);
        lineChart.setAnimated(false);
        lineChart.setStyle("-fx-background-color:transparent;");
        VBox.setVgrow(lineChart, Priority.ALWAYS);

        card.getChildren().add(lineChart);
        return card;
    }

    private VBox buildDonutCard() {
        VBox card = chartCard("Rating Distribution", null);
        ratingDonutPane = new StackPane();
        ratingDonutPane.setMinSize(132, 132);
        ratingDonutPane.setMaxSize(132, 132);

        ratingLegendBox = new VBox(8);
        HBox content = new HBox(20, ratingDonutPane, ratingLegendBox);
        content.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(content, Priority.ALWAYS);
        card.getChildren().add(content);
        return card;
    }

    private VBox buildTopStoreCard() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(18));
        card.setAlignment(Pos.CENTER);
        card.setStyle(cardStyle(8));

        StackPane crownPane = new StackPane();
        Rectangle crownBg = new Rectangle(42, 42);
        crownBg.setArcWidth(10);
        crownBg.setArcHeight(10);
        crownBg.setFill(Color.web("#2B2206"));
        crownPane.getChildren().addAll(crownBg, lbl("♛", 24, FontWeight.BOLD, AMBER));

        topStoreNameLabel = lbl("Amazon", 22, FontWeight.BOLD, TEXT_W);
        topStorePctLabel = lbl("45%", 36, FontWeight.EXTRA_BOLD, GREEN);
        Label ofBest = lbl("of best deals", 13, FontWeight.NORMAL, TEXT_M);

        card.getChildren().addAll(crownPane, topStoreNameLabel, topStorePctLabel, ofBest);
        card.setCursor(Cursor.HAND);
        card.setOnMouseClicked(e -> showBestDealsOnly());
        return card;
    }

    private VBox chartCard(String title, Node rightControl) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(16));
        card.setStyle(cardStyle(8));

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.getChildren().add(lbl(title, 14, FontWeight.BOLD, TEXT_W));
        if (rightControl != null) {
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            header.getChildren().addAll(sp, rightControl);
        }
        card.getChildren().add(header);
        return card;
    }

    private void updateBottomChartsFromDeals(List<DashboardDeal> deals) {
        if (deals == null) deals = List.of();
        updatePriceComparisonCard(deals);
        updateBarChart(deals);
        updateLineChart(deals);
        updateRatingDonut(deals);
        updateTopStoreCard(deals);
        updateBestPriceBar(deals);
    }

    private void updateBarChart(List<DashboardDeal> deals) {
        if (barChart == null) return;

        Map<String, DoubleSummaryStatistics> stats = deals.stream()
                .filter(d -> d.effectivePrice > 0)
                .collect(Collectors.groupingBy(
                        d -> d.source,
                        LinkedHashMap::new,
                        Collectors.summarizingDouble(d -> d.effectivePrice)));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        stats.forEach((source, summary) -> {
            double value = switch (priceMetric) {
                case PRICE_LOWEST -> summary.getMin();
                case PRICE_HIGHEST -> summary.getMax();
                default -> summary.getAverage();
            };
            series.getData().add(new XYChart.Data<>(source, value));
        });
        barChart.getData().setAll(series);

        Platform.runLater(() -> {
            barChart.lookupAll(".default-color0.chart-bar").forEach(n ->
                    n.setStyle("-fx-bar-fill:linear-gradient(to top, #05B864, " + GREEN + ");"));
            styleChartBg(barChart);
        });
    }

    private void updateLineChart(List<DashboardDeal> deals) {
        if (lineChart == null) return;

        double savings = deals.stream()
                .mapToDouble(d -> Math.max(0, d.originalPrice - d.effectivePrice))
                .sum();
        if (savings <= 0) savings = totalSavings > 0 ? totalSavings : 1000;

        int points = RANGE_12_MONTHS.equals(savingsRange) ? 12 : 6;
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM", Locale.US);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = points - 1; i >= 0; i--) {
            int index = points - i;
            String month = now.minusMonths(i).format(fmt);
            double trend = savings * (0.28 + (index / (double) points) * 0.72);
            series.getData().add(new XYChart.Data<>(month, trend));
        }
        lineChart.getData().setAll(series);

        Platform.runLater(() -> {
            lineChart.lookupAll(".default-color0.chart-series-line").forEach(n ->
                    n.setStyle("-fx-stroke:" + GREEN + ";-fx-stroke-width:2.5;"));
            lineChart.lookupAll(".default-color0.chart-line-symbol").forEach(n ->
                    n.setStyle("-fx-background-color:" + GREEN + "," + BG_MAIN + ";"
                            + "-fx-background-radius:5;"
                            + "-fx-padding:4;"));
            styleChartBg(lineChart);
        });
    }

    private void updateRatingDonut(List<DashboardDeal> deals) {
        if (ratingDonutPane == null || ratingLegendBox == null) return;

        int[] buckets = new int[5];
        for (DashboardDeal d : deals) {
            if (d.rating >= 4.5) buckets[0]++;
            else if (d.rating >= 3.5) buckets[1]++;
            else if (d.rating >= 2.5) buckets[2]++;
            else if (d.rating >= 1.5) buckets[3]++;
            else buckets[4]++;
        }

        ratingDonutPane.getChildren().setAll(drawRatingDonut(buckets));
        ratingLegendBox.getChildren().clear();

        String[] names = {"5 Stars", "4 Stars", "3 Stars", "2 Stars", "1 Star"};
        String[] colors = {GREEN, "#46D369", AMBER, ORANGE, RED};
        int total = Arrays.stream(buckets).sum();
        for (int i = 0; i < names.length; i++) {
            int pct = total == 0 ? 0 : (int) Math.round((buckets[i] * 100.0) / total);
            HBox legRow = new HBox(8);
            legRow.setAlignment(Pos.CENTER_LEFT);
            legRow.getChildren().addAll(
                    lbl("●", 11, FontWeight.BOLD, colors[i]),
                    lbl(names[i], 12, FontWeight.NORMAL, TEXT_M)
            );
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            legRow.getChildren().addAll(sp, lbl(pct + "%", 12, FontWeight.BOLD, TEXT_W));
            ratingLegendBox.getChildren().add(legRow);
        }
    }

    private Canvas drawRatingDonut(int[] buckets) {
        Canvas canvas = new Canvas(132, 132);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        double sw = 18;
        double margin = sw / 2.0 + 3;
        double size = 132 - sw - 6;
        String[] colors = {GREEN, "#46D369", AMBER, ORANGE, RED};
        int total = Arrays.stream(buckets).sum();

        if (total == 0) {
            gc.setStroke(Color.web(BORDER));
            gc.setLineWidth(sw);
            gc.strokeOval(margin, margin, size, size);
            return canvas;
        }

        double start = -90;
        gc.setLineWidth(sw);
        gc.setLineCap(StrokeLineCap.BUTT);
        for (int i = 0; i < buckets.length; i++) {
            if (buckets[i] == 0) continue;
            double sweep = (buckets[i] * 360.0) / total;
            gc.setStroke(Color.web(colors[i]));
            gc.strokeArc(margin, margin, size, size, -start, -sweep, ArcType.OPEN);
            start += sweep;
        }

        gc.setFill(Color.web(BG_CARD));
        double hole = size / 2.0 - sw / 2.0 + 3;
        gc.fillOval(66 - hole, 66 - hole, hole * 2, hole * 2);
        return canvas;
    }

    private void updateTopStoreCard(List<DashboardDeal> deals) {
        if (topStoreNameLabel == null || topStorePctLabel == null) return;
        if (deals.isEmpty()) {
            topStoreNameLabel.setText("No Store");
            topStorePctLabel.setText("0%");
            return;
        }

        Map<String, Long> counts = deals.stream()
                .collect(Collectors.groupingBy(d -> d.source, LinkedHashMap::new, Collectors.counting()));
        Map.Entry<String, Long> best = counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(Map.entry("No Store", 0L));
        int pct = (int) Math.round(best.getValue() * 100.0 / deals.size());
        topStoreNameLabel.setText(best.getKey());
        topStorePctLabel.setText(pct + "%");
    }

    private void updateBestPriceBar(List<DashboardDeal> deals) {
        if (bestPriceLabel == null) return;
        deals.stream()
                .filter(d -> d.effectivePrice > 0)
                .min(Comparator.comparingDouble(d -> d.effectivePrice))
                .ifPresentOrElse(
                        best -> bestPriceLabel.setText(best.priceText + " on " + best.source),
                        () -> bestPriceLabel.setText("No matching product")
                );
    }

    private void styleChartBg(Chart chart) {
        chart.lookupAll(".chart-plot-background").forEach(n ->
                n.setStyle("-fx-background-color:" + BG_MAIN + ";"));
        chart.lookupAll(".chart-horizontal-grid-lines").forEach(n ->
                n.setStyle("-fx-stroke:" + BORDER + ";-fx-stroke-width:1;"));
        chart.lookupAll(".chart-vertical-grid-lines").forEach(n ->
                n.setStyle("-fx-stroke:transparent;"));
    }

    // Bottom status

    private HBox buildBottomStatusBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(18, 24, 18, 24));
        bar.setStyle(cardStyle(8));

        Label trophy = lbl("♕", 24, FontWeight.BOLD, AMBER);
        Label bestTxt = lbl("Best price:", 14, FontWeight.NORMAL, TEXT_M);
        bestPriceLabel = lbl("$899.99 on Amazon", 14, FontWeight.BOLD, GREEN);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Label viewAll = lbl("View All Analytics  →", 13, FontWeight.BOLD, GREEN);
        viewAll.setCursor(Cursor.HAND);
        viewAll.setOnMouseClicked(e -> showAnalyticsDialog());
        viewAll.setOnMouseEntered(e -> viewAll.setUnderline(true));
        viewAll.setOnMouseExited(e -> viewAll.setUnderline(false));

        bar.getChildren().addAll(trophy, bestTxt, bestPriceLabel, sp, viewAll);
        return bar;
    }

    // Actions and data updates

    private void handleSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        if (query.isBlank()) {
            showInfo("Search needed", "Type a product name first, then press Enter.");
            focusSearch();
            return;
        }

        lastQuery = query;
        setSearching(true);
        showSearchLoading(query);

        Thread worker = new Thread(() -> {
            try {
                List<Product> results = scraperService.searchProducts(query);
                Platform.runLater(() -> handleSearchSuccess(query, results));
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    setSearching(false);
                    showError("Search failed", ex.getMessage() == null
                            ? "The search service could not return products."
                            : ex.getMessage());
                });
            }
        }, "pricepulse-search-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void showSearchLoading(String query) {
        if (dealsQueryLabel != null) {
            dealsQueryLabel.setText("\"" + query + "\"");
        }
        if (dealsTableBox != null) {
            dealsTableBox.getChildren().clear();
            VBox loadingBox = new VBox(8);
            loadingBox.setPadding(new Insets(28, 24, 28, 24));
            loadingBox.setAlignment(Pos.CENTER_LEFT);
            loadingBox.getChildren().addAll(
                    lbl("Searching live Apify data for \"" + query + "\"...", 14, FontWeight.BOLD, TEXT_W),
                    lbl("This can take 20-60 seconds because Apify is running a live marketplace scraper.",
                            12, FontWeight.NORMAL, TEXT_M)
            );
            dealsTableBox.getChildren().add(loadingBox);
        }
        if (resultsCountLabel != null) {
            resultsCountLabel.setText("Searching Apify...");
        }
    }

    private void handleSearchSuccess(String query, List<Product> results) {
        setSearching(false);
        hasSearched = true;
        lastSearchResults = results == null ? new ArrayList<>() : new ArrayList<>(results);

        double savings = lastSearchResults.stream()
                .mapToDouble(p -> Math.max(0, safeNumber(p.getOriginalPrice()) - safeNumber(p.getEffectivePrice())))
                .sum();
        totalSavings += savings;

        incrementUserSearchCount();
        refreshLoyaltyCard();
        addHistory(query, lastSearchResults.size());
        renderCurrentDeals();
    }

    private void setSearching(boolean searching) {
        if (statusDot != null) {
            statusDot.setTextFill(Color.web(searching ? AMBER : GREEN));
        }
        if (searchField != null) {
            searchField.setDisable(searching);
        }
    }

    private void incrementUserSearchCount() {
        try {
            loggedInUser.setTotalSearchCount(loggedInUser.getTotalSearchCount() + 1);
            authService.updateUser(loggedInUser);
        } catch (Exception ignored) {
            // UI still updates even if persistence is unavailable.
        }
    }

    private void addHistory(String query, int resultCount) {
        String entry = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US))
                + "  •  " + query + "  •  " + resultCount + " results";
        sessionHistory.add(0, entry);

        try {
            historyService.addEntry(
                    query,
                    resultCount,
                    "Amazon, Daraz, Alibaba, Flipkart",
                    loggedInUser.getUsername(),
                    "");
        } catch (Exception ignored) {
            // Keep session history even if the backing history service fails.
        }
    }

    private void updateStatCardsFromDeals(List<DashboardDeal> deals) {
        if (statTotalSearches == null) return;

        long bestDeals = deals.stream().filter(d -> d.discountPercent > 0).count();
        double avgSavings = deals.stream()
                .mapToDouble(d -> Math.max(0, d.originalPrice - d.effectivePrice))
                .average()
                .orElse(0);
        double visibleSavings = deals.stream()
                .mapToDouble(d -> Math.max(0, d.originalPrice - d.effectivePrice))
                .sum();

        statTotalSearches.setText(formatInt(getCurrentSearchCount()));
        statBestDeals.setText(formatInt((int) bestDeals));
        statAvgSavings.setText(formatCurrency(avgSavings, "$"));
        statTotalSavings.setText(formatCurrency(totalSavings > 0 ? totalSavings : visibleSavings, "$"));

        statTotalSearchesPct.setText(hasSearched ? "↑ live" : "↑ 18%");
        statBestDealsPct.setText(bestDeals > 0 ? "↑ " + Math.min(99, bestDeals * 4) + "%" : "0%");
        statAvgSavingsPct.setText(avgSavings > 0 ? "↑ " + Math.min(99, (int) Math.round(avgSavings / 10)) + "%" : "0%");
        statTotalSavingsPct.setText((totalSavings > 0 || visibleSavings > 0) ? "↑ live" : "0%");
    }

    private void openFilterDialog() {
        List<DashboardDeal> base = hasSearched ? buildDealsFromProducts(lastSearchResults) : createDefaultDeals();
        Set<String> sources = base.stream()
                .map(d -> d.source)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (sources.isEmpty()) sources.addAll(List.of("Amazon", "Daraz", "Alibaba", "Flipkart"));

        Dialog<ButtonType> dialog = darkDialog("Filter Products");
        ButtonType apply = new ButtonType("Apply", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(apply, ButtonType.CANCEL);

        VBox body = new VBox(16);
        body.setPadding(new Insets(6, 0, 0, 0));

        Label sourceTitle = lbl("Sources", 13, FontWeight.BOLD, TEXT_W);
        FlowPane sourcePane = new FlowPane(10, 8);
        Map<String, CheckBox> sourceChecks = new LinkedHashMap<>();
        for (String source : sources) {
            CheckBox cb = new CheckBox(source);
            cb.setSelected(activeSources.isEmpty() || activeSources.contains(source));
            cb.setTextFill(Color.web(TEXT_M));
            cb.setStyle("-fx-font-size:12px;");
            sourceChecks.put(source, cb);
            sourcePane.getChildren().add(cb);
        }

        Slider ratingSlider = new Slider(0, 5, minRatingFilter);
        ratingSlider.setBlockIncrement(0.5);
        ratingSlider.setMajorTickUnit(1);
        ratingSlider.setShowTickLabels(true);
        ratingSlider.setShowTickMarks(true);
        Label ratingValue = lbl(String.format(Locale.US, "Minimum rating: %.1f", minRatingFilter),
                12, FontWeight.NORMAL, TEXT_M);
        ratingSlider.valueProperty().addListener((obs, oldV, newV) ->
                ratingValue.setText(String.format(Locale.US, "Minimum rating: %.1f", newV.doubleValue())));

        Slider discountSlider = new Slider(0, 70, minDiscountFilter);
        discountSlider.setBlockIncrement(5);
        discountSlider.setMajorTickUnit(10);
        discountSlider.setShowTickLabels(true);
        discountSlider.setShowTickMarks(true);
        Label discountValue = lbl("Minimum discount: " + Math.round(minDiscountFilter) + "%",
                12, FontWeight.NORMAL, TEXT_M);
        discountSlider.valueProperty().addListener((obs, oldV, newV) ->
                discountValue.setText("Minimum discount: " + Math.round(newV.doubleValue()) + "%"));

        TextField maxPriceField = new TextField(Double.isInfinite(maxPriceFilter) || maxPriceFilter == Double.MAX_VALUE
                ? ""
                : String.format(Locale.US, "%.2f", maxPriceFilter));
        maxPriceField.setPromptText("Max price, e.g. 1000");
        maxPriceField.setStyle(inputStyle());

        CheckBox inStockOnly = new CheckBox("Only show in-stock products");
        inStockOnly.setSelected(onlyInStockFilter);
        inStockOnly.setTextFill(Color.web(TEXT_M));

        body.getChildren().addAll(
                sourceTitle, sourcePane,
                ratingValue, ratingSlider,
                discountValue, discountSlider,
                lbl("Maximum price", 12, FontWeight.BOLD, TEXT_W), maxPriceField,
                inStockOnly
        );

        dialog.getDialogPane().setContent(body);
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == apply) {
            activeSources.clear();
            sourceChecks.forEach((source, cb) -> {
                if (cb.isSelected()) activeSources.add(source);
            });
            if (activeSources.size() == sourceChecks.size()) {
                activeSources.clear();
            }

            minRatingFilter = roundToHalf(ratingSlider.getValue());
            minDiscountFilter = Math.round(discountSlider.getValue());
            maxPriceFilter = parseMaxPrice(maxPriceField.getText());
            onlyInStockFilter = inStockOnly.isSelected();
            renderCurrentDeals();
        }
    }

    private void clearFilters() {
        activeSources.clear();
        minRatingFilter = 0.0;
        minDiscountFilter = 0.0;
        maxPriceFilter = Double.MAX_VALUE;
        onlyInStockFilter = false;
        sortMode = SORT_BEST_MATCH;
        categoryFilter = "All Categories";
        priceRangeFilter = "Price Range";
        discountQuickFilter = "Discount";
        stockQuickFilter = "Stock Status";
        if (sortComboBox != null) sortComboBox.setValue(sortMode);
        if (marketplaceCombo != null) marketplaceCombo.setValue("All Marketplaces");
        if (categoryCombo != null) categoryCombo.setValue(categoryFilter);
        if (quickPriceCombo != null) quickPriceCombo.setValue(priceRangeFilter);
        if (quickDiscountCombo != null) quickDiscountCombo.setValue(discountQuickFilter);
        if (quickStockCombo != null) quickStockCombo.setValue(stockQuickFilter);
        renderCurrentDeals();
    }

    private void updateFilterSummary() {
        if (filterSummaryLabel == null) return;
        List<String> pieces = new ArrayList<>();
        if (!activeSources.isEmpty()) pieces.add(activeSources.size() + " sources");
        if (minRatingFilter > 0) pieces.add("rating " + minRatingFilter + "+");
        if (minDiscountFilter > 0) pieces.add("discount " + Math.round(minDiscountFilter) + "%+");
        if (maxPriceFilter < Double.MAX_VALUE) pieces.add("under $" + Math.round(maxPriceFilter));
        if (onlyInStockFilter) pieces.add("in stock");
        filterSummaryLabel.setText(pieces.isEmpty() ? "No filters active" : String.join(" · ", pieces));
        filterSummaryLabel.setTextFill(Color.web(pieces.isEmpty() ? TEXT_D : GREEN));
    }

    private void showBestDealsOnly() {
        minDiscountFilter = Math.max(minDiscountFilter, 15);
        sortMode = SORT_HIGHEST_DISCOUNT;
        if (sortComboBox != null) sortComboBox.setValue(sortMode);
        renderCurrentDeals();
    }

    private void showDashboardHome() {
        clearFilters();
        if (searchField != null) searchField.requestFocus();
    }

    private void focusSearch() {
        if (searchField != null) {
            searchField.requestFocus();
            searchField.selectAll();
        }
    }

    // Product details

    private void showProductDetails(Product product, DashboardDeal fallbackDeal) {
        if (product != null && tryOpenProductDetailsPanel(product)) {
            return;
        }
        showFallbackProductDetails(fallbackDeal, product);
    }

    private boolean tryOpenProductDetailsPanel(Product product) {
        try {
            Class<?> panelClass = Class.forName("com.pricepulse.ui.ProductDetailsPanel");
            Object panel = createProductDetailsPanel(panelClass, product);
            if (panel == null) return false;

            if (panel instanceof Stage stage) {
                if (stage.getOwner() == null) stage.initOwner(primaryStage);
                stage.show();
                return true;
            }

            Method showMethod = findNoArgMethod(panelClass, "show", "showPanel", "open");
            if (showMethod != null) {
                showMethod.setAccessible(true);
                showMethod.invoke(panel);
                return true;
            }

            Node content = extractDetailsNode(panel);
            if (content != null) {
                openNodeDialog("Product Details", content);
                return true;
            }
        } catch (Exception ignored) {
            return false;
        }
        return false;
    }

    private Object createProductDetailsPanel(Class<?> panelClass, Product product) throws Exception {
        for (Constructor<?> ctor : panelClass.getDeclaredConstructors()) {
            Class<?>[] types = ctor.getParameterTypes();
            Object[] args = new Object[types.length];
            boolean supported = true;
            boolean productSupplied = false;

            for (int i = 0; i < types.length; i++) {
                Class<?> type = types[i];
                if (type.isInstance(product) || type.isAssignableFrom(Product.class)) {
                    args[i] = product;
                    productSupplied = true;
                } else if (type.isInstance(primaryStage) || type.isAssignableFrom(Stage.class)) {
                    args[i] = primaryStage;
                } else if (type.isInstance(loggedInUser) || type.isAssignableFrom(User.class)) {
                    args[i] = loggedInUser;
                } else {
                    supported = false;
                    break;
                }
            }

            if (supported && productSupplied) {
                ctor.setAccessible(true);
                return ctor.newInstance(args);
            }
        }
        return null;
    }

    private Node extractDetailsNode(Object panel) {
        if (panel instanceof Node node) return node;

        for (String methodName : List.of("getRoot", "getView", "getContent", "getPanel", "build")) {
            try {
                Method m = panel.getClass().getMethod(methodName);
                Object value = m.invoke(panel);
                if (value instanceof Node node) return node;
            } catch (Exception ignored) {
                // Try the next common method name.
            }
        }
        return null;
    }

    private Method findNoArgMethod(Class<?> type, String... names) {
        for (String name : names) {
            try {
                Method m = type.getMethod(name);
                if (m.getParameterCount() == 0) return m;
            } catch (NoSuchMethodException ignored) {
                // Try next name.
            }
        }
        return null;
    }

    private void openNodeDialog(String title, Node content) {
        Dialog<ButtonType> dialog = darkDialog(title);
        dialog.initModality(Modality.NONE);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(content);
        dialog.setResizable(true);
        dialog.show();
    }

    private void showFallbackProductDetails(DashboardDeal deal, Product product) {
        if (deal == null && product != null) {
            deal = buildDealsFromProducts(List.of(product)).stream().findFirst().orElse(null);
        }
        if (deal == null) {
            showInfo("Product Details", "No product data is available for this row.");
            return;
        }

        Dialog<ButtonType> dialog = darkDialog("Product Details");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox body = new VBox(14);
        body.setPadding(new Insets(6));
        body.getChildren().addAll(
                lbl(deal.name, 22, FontWeight.BOLD, TEXT_W),
                lbl(deal.subTitle, 13, FontWeight.NORMAL, TEXT_M),
                detailLine("Current price", deal.priceText, GREEN),
                detailLine("Old price", deal.oldPriceText, TEXT_M),
                detailLine("Source", deal.source, sourceColor(deal.source)),
                detailLine("Rating", String.format(Locale.US, "%.1f / 5", deal.rating), AMBER),
                detailLine("Discount", "-" + Math.round(deal.discountPercent) + "%", RED),
                detailLine("Stock", deal.inStock ? "In Stock" : "Out of Stock", deal.inStock ? GREEN : RED),
                lbl("Connect ProductDetailsPanel to replace this fallback with your custom details UI.",
                        11, FontWeight.NORMAL, TEXT_D)
        );
        dialog.getDialogPane().setContent(body);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    private HBox detailLine(String label, String value, String valueColor) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        Label l = lbl(label + ":", 12, FontWeight.NORMAL, TEXT_M);
        l.setMinWidth(110);
        Label v = lbl(value, 13, FontWeight.BOLD, valueColor);
        row.getChildren().addAll(l, v);
        return row;
    }

    // Dialog actions

    private void showBenefitsDialog() {
        int searches = getCurrentSearchCount();
        double discount = LoyaltyUtils.getLoyaltyDiscount(loggedInUser);
        int toNext = LoyaltyUtils.searchesToNextTier(loggedInUser);

        VBox body = new VBox(12);
        body.getChildren().addAll(
                lbl("Your loyalty status", 18, FontWeight.BOLD, TEXT_W),
                detailLine("Current tier", LoyaltyUtils.getTierBadge(loggedInUser), AMBER),
                detailLine("Discount", String.format(Locale.US, "%.0f%%", discount), GREEN),
                detailLine("Searches", String.valueOf(searches), TEXT_W),
                detailLine("Next tier", toNext > 0 ? toNext + " searches away" : "Maximum tier reached", GREEN),
                lbl("Use more product searches to unlock larger discounts.", 12, FontWeight.NORMAL, TEXT_M)
        );
        showCustomDialog("Loyalty Benefits", body);
    }

    private void showNotifications() {
        VBox body = new VBox(10);
        body.getChildren().addAll(
                notificationLine("Live scraper service is ready."),
                notificationLine(renderedDeals.size() + " deals are visible after filters."),
                notificationLine("Best price: " + (bestPriceLabel == null ? "not calculated" : bestPriceLabel.getText()))
        );
        showCustomDialog("Notifications", body);
    }

    private void showUserMenu(Node anchor) {
        ContextMenu menu = new ContextMenu();
        MenuItem profile = new MenuItem("Account summary");
        profile.setOnAction(e -> showAccountDialog());
        MenuItem benefits = new MenuItem("Loyalty benefits");
        benefits.setOnAction(e -> showBenefitsDialog());
        MenuItem logout = new MenuItem("Logout");
        logout.setOnAction(e -> handleLogout());
        menu.getItems().addAll(profile, benefits, new SeparatorMenuItem(), logout);
        menu.show(anchor, javafx.geometry.Side.BOTTOM, 0, 6);
    }

    private void showAccountDialog() {
        VBox body = new VBox(12);
        body.getChildren().addAll(
                lbl(loggedInUser.getUsername(), 20, FontWeight.BOLD, TEXT_W),
                detailLine("Tier", LoyaltyUtils.getTierBadge(loggedInUser), AMBER),
                detailLine("Search count", String.valueOf(getCurrentSearchCount()), GREEN),
                detailLine("Session searches", String.valueOf(sessionHistory.size()), TEXT_W)
        );
        showCustomDialog("Account", body);
    }

    private void showAnalyticsDialog() {
        double currentSavings = renderedDeals.stream()
                .mapToDouble(d -> Math.max(0, d.originalPrice - d.effectivePrice))
                .sum();
        long sources = renderedDeals.stream().map(d -> d.source).distinct().count();
        Optional<DashboardDeal> best = renderedDeals.stream()
                .min(Comparator.comparingDouble(d -> d.effectivePrice));

        VBox body = new VBox(12);
        body.getChildren().addAll(
                lbl("Current dashboard analytics", 18, FontWeight.BOLD, TEXT_W),
                detailLine("Visible products", String.valueOf(renderedDeals.size()), TEXT_W),
                detailLine("Sources", String.valueOf(sources), BLUE),
                detailLine("Visible savings", formatCurrency(currentSavings, "$"), GREEN),
                detailLine("Best price", best.map(d -> d.priceText + " on " + d.source).orElse("No products"), GREEN),
                detailLine("Sort mode", sortMode, TEXT_W)
        );
        showCustomDialog("Analytics", body);
    }

    private void showHistoryDialog() {
        VBox body = new VBox(10);
        body.getChildren().add(lbl("Recent searches", 18, FontWeight.BOLD, TEXT_W));
        if (sessionHistory.isEmpty()) {
            body.getChildren().add(lbl("No searches in this session yet.", 12, FontWeight.NORMAL, TEXT_M));
        } else {
            sessionHistory.stream().limit(8).forEach(entry ->
                    body.getChildren().add(lbl(entry, 12, FontWeight.NORMAL, TEXT_M)));
        }
        showCustomDialog("History", body);
    }

    private HBox notificationLine(String text) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(lbl("●", 9, FontWeight.BOLD, GREEN), lbl(text, 12, FontWeight.NORMAL, TEXT_M));
        return row;
    }

    private void showCustomDialog(String title, Node content) {
        Dialog<ButtonType> dialog = darkDialog(title);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(content);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.initOwner(primaryStage);
        styleAlert(alert);
        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.initOwner(primaryStage);
        styleAlert(alert);
        alert.showAndWait();
    }

    private Dialog<ButtonType> darkDialog(String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.initOwner(primaryStage);
        dialog.getDialogPane().setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;");
        return dialog;
    }

    private void styleAlert(Alert alert) {
        alert.getDialogPane().setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;");
    }

    // Loyalty

    private void refreshLoyaltyCard() {
        double disc = LoyaltyUtils.getLoyaltyDiscount(loggedInUser);
        int searches = getCurrentSearchCount();
        int toNext = LoyaltyUtils.searchesToNextTier(loggedInUser);
        String badge = LoyaltyUtils.getTierBadge(loggedInUser);

        if (loyaltyDiscountLabel != null)
            loyaltyDiscountLabel.setText(disc > 0 ? String.format(Locale.US, "%.0f%%", disc) : "0%");
        if (loyaltyTierLabel != null)
            loyaltyTierLabel.setText(badge);
        if (loyaltySearchCount != null)
            loyaltySearchCount.setText(toNext > 0
                    ? toNext + " searches to " + nextTierName(searches)
                    : "Max tier reached");
        if (loyaltyProgress != null) {
            int tierSize = getTierSize(searches);
            double progress = toNext > 0 ? (double) (tierSize - toNext) / tierSize : 1.0;
            loyaltyProgress.setProgress(Math.min(1.0, Math.max(0.0, progress)));
        }
        if (loyaltyProgressLabel != null)
            loyaltyProgressLabel.setText(searches + " / " + (searches + Math.max(0, toNext)));
        if (userTierLabel != null)
            userTierLabel.setText(badge);
    }

    private String nextTierName(int searches) {
        if (searches < 5) return "Silver";
        if (searches < 15) return "Gold";
        if (searches < 30) return "Platinum";
        return "Max";
    }

    private int getTierSize(int searches) {
        if (searches < 5) return 5;
        if (searches < 15) return 10;
        if (searches < 30) return 15;
        return 20;
    }

    private int getCurrentSearchCount() {
        try {
            return Math.max(loggedInUser.getSearchCount(), loggedInUser.getTotalSearchCount());
        } catch (Exception ignored) {
            return 0;
        }
    }

    private void handleLogout() {
        LoginScreen loginScreen = new LoginScreen(primaryStage);
        Scene scene = new Scene(loginScreen.getRoot(), 900, 600);
        primaryStage.setScene(scene);
    }

    // UI helpers

    private Label lbl(String text, double size, FontWeight weight, String color) {
        Label l = new Label(text);
        l.setFont(Font.font("System", weight, size));
        l.setTextFill(Color.web(color));
        return l;
    }

    private Label pillLabel(String text, String fg, String bg) {
        Label l = new Label(text);
        l.setFont(Font.font("System", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(fg));
        l.setPadding(new Insets(5, 10, 5, 10));
        l.setAlignment(Pos.CENTER);
        l.setStyle(
                "-fx-background-color:" + bg + ";"
                        + "-fx-border-radius:5;"
                        + "-fx-background-radius:5;");
        return l;
    }

    private Button filledButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setCursor(Cursor.HAND);
        b.setFont(Font.font("System", FontWeight.BOLD, 13));
        b.setTextFill(Color.WHITE);
        b.setMinHeight(42);
        b.setPrefHeight(42);
        b.setPadding(new Insets(9, 12, 9, 12));
        b.setStyle(
                "-fx-background-color:" + BLUE + ";"
                        + "-fx-text-fill:#FFFFFF;"
                        + "-fx-border-color:" + BLUE + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;");
        b.setOnMouseEntered(e -> b.setStyle(
                "-fx-background-color:#1D4ED8;"
                        + "-fx-text-fill:#FFFFFF;"
                        + "-fx-border-color:#1D4ED8;"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        b.setOnMouseExited(e -> b.setStyle(
                "-fx-background-color:" + BLUE + ";"
                        + "-fx-text-fill:#FFFFFF;"
                        + "-fx-border-color:" + BLUE + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        return b;
    }

    private Button primaryOutlineButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setCursor(Cursor.HAND);
        b.setFont(Font.font("System", FontWeight.BOLD, 13));
        b.setTextFill(Color.web(BLUE));
        b.setMinHeight(42);
        b.setPrefHeight(42);
        b.setPadding(new Insets(9, 12, 9, 12));
        b.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-text-fill:" + BLUE + ";"
                        + "-fx-border-color:" + BLUE + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;");
        b.setOnMouseEntered(e -> b.setStyle(
                "-fx-background-color:" + BLUE_SOFT + ";"
                        + "-fx-text-fill:" + BLUE + ";"
                        + "-fx-border-color:" + BLUE + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        b.setOnMouseExited(e -> b.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-text-fill:" + BLUE + ";"
                        + "-fx-border-color:" + BLUE + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        return b;
    }

    private Button outlineButton(String text, String fg, String border) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setCursor(Cursor.HAND);
        b.setFont(Font.font("System", FontWeight.BOLD, 13));
        b.setTextFill(Color.web(fg));
        b.setMinHeight(42);
        b.setPrefHeight(42);
        b.setPadding(new Insets(9, 12, 9, 12));
        b.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-text-fill:" + fg + ";"
                        + "-fx-border-color:" + border + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;");
        b.setOnMouseEntered(e -> b.setStyle(
                "-fx-background-color:" + BG_CARD2 + ";"
                        + "-fx-text-fill:" + fg + ";"
                        + "-fx-border-color:" + border + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        b.setOnMouseExited(e -> b.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-text-fill:" + fg + ";"
                        + "-fx-border-color:" + border + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"));
        return b;
    }

    private ComboBox<String> smallCombo(List<String> values, String selected) {
        ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList(values));
        combo.setValue(selected);
        combo.setVisibleRowCount(Math.min(8, values.size()));
        combo.getStyleClass().add("dashboard-combo");
        combo.setMinHeight(44);
        combo.setPrefHeight(44);
        combo.setButtonCell(dashboardComboCell());
        combo.setCellFactory(list -> dashboardComboCell());
        combo.setStyle(
                "-fx-background-color:#FFFFFF;"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:6;"
                        + "-fx-background-radius:6;"
                        + "-fx-text-fill:" + TEXT_W + ";"
                        + "-fx-mark-color:" + TEXT_M + ";"
                        + "-fx-font-size:14px;");
        return combo;
    }

    private ListCell<String> dashboardComboCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
                setFont(Font.font("System", FontWeight.NORMAL, 14));
                setTextFill(Color.web(TEXT_W));
                setPadding(new Insets(8, 12, 8, 12));
                setStyle("-fx-background-color:#FFFFFF;-fx-text-fill:" + TEXT_W + ";");
            }
        };
    }

    private Region hDivider() {
        Region r = new Region();
        r.setPrefHeight(1);
        r.setMaxWidth(Double.MAX_VALUE);
        r.setStyle("-fx-background-color:" + BORDER + ";");
        return r;
    }

    private String cardStyle(int radius) {
        return "-fx-background-color:" + BG_CARD + ";"
                + "-fx-border-color:" + BORDER + ";"
                + "-fx-border-width:1;"
                + "-fx-border-radius:" + radius + ";"
                + "-fx-background-radius:" + radius + ";"
                + "-fx-effect:dropshadow(gaussian, rgba(15,23,42,0.04), 18, 0, 0, 8);";
    }

    private String inputStyle() {
        return "-fx-background-color:" + SEARCH_BG + ";"
                + "-fx-text-fill:" + TEXT_W + ";"
                + "-fx-prompt-text-fill:" + TEXT_D + ";"
                + "-fx-border-color:" + BORDER + ";"
                + "-fx-border-width:1;"
                + "-fx-border-radius:6;"
                + "-fx-background-radius:6;"
                + "-fx-padding:8 10 8 10;";
    }

    // Formatting and safe helpers

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }

    private String getInitials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        return parts.length == 1
                ? parts[0].substring(0, 1).toUpperCase(Locale.ROOT)
                : (parts[0].substring(0, 1)
                + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private String formatInt(int value) {
        return String.format(Locale.US, "%,d", value);
    }

    private String formatCurrency(double value, String currency) {
        String symbol = currencySymbol(currency);
        if ("$".equals(symbol)) {
            return String.format(Locale.US, "$%,.2f", value);
        }
        return String.format(Locale.US, "%s %,.2f", symbol, value);
    }

    private String currencySymbol(String currency) {
        if (currency == null || currency.isBlank()) return "$";
        if ("USD".equalsIgnoreCase(currency)) return "$";
        return currency;
    }

    private String safeText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private double getProductDiscountPercent(Product product) {
        Double direct = invokeProductDoubleGetter(product, "getDiscountPercentage");
        if (direct != null) return direct;

        direct = invokeProductDoubleGetter(product, "getDiscountPercent");
        if (direct != null) return direct;

        double original = safeNumber(product.getOriginalPrice());
        double effective = safeNumber(product.getEffectivePrice());
        if (original <= 0 || effective <= 0) return 0.0;
        return Math.max(0.0, (original - effective) / original * 100.0);
    }

    private boolean isProductInStock(Product product) {
        try {
            String availability = product.getAvailability();
            return availability != null && availability.toLowerCase(Locale.ROOT).contains("in stock");
        } catch (Exception ignored) {
            return true;
        }
    }

    private Double invokeProductDoubleGetter(Product product, String methodName) {
        try {
            Object value = product.getClass().getMethod(methodName).invoke(product);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
        } catch (Exception ignored) {
            // Supports both Product discount getter names used across the project.
        }
        return null;
    }

    private double safeNumber(double value) {
        return Double.isNaN(value) || Double.isInfinite(value) ? 0.0 : value;
    }

    private double roundToHalf(double value) {
        return Math.round(value * 2.0) / 2.0;
    }

    private double parseMaxPrice(String text) {
        if (text == null || text.isBlank()) return Double.MAX_VALUE;
        try {
            double parsed = Double.parseDouble(text.replace(",", "").trim());
            return parsed <= 0 ? Double.MAX_VALUE : parsed;
        } catch (NumberFormatException ex) {
            showInfo("Invalid price", "Maximum price was ignored because it was not a valid number.");
            return Double.MAX_VALUE;
        }
    }

    public BorderPane getRoot() {
        return root;
    }

    private static final class DashboardDeal {
        private final int rank;
        private final boolean starred;
        private final String name;
        private final String subTitle;
        private final String priceText;
        private final String oldPriceText;
        private final double effectivePrice;
        private final double originalPrice;
        @SuppressWarnings("unused")
        private final String currency;
        private final double rating;
        private final String source;
        private final double discountPercent;
        private final String badge;
        private final boolean inStock;
        private final Product product;

        private DashboardDeal(int rank,
                              boolean starred,
                              String name,
                              String subTitle,
                              String priceText,
                              String oldPriceText,
                              double effectivePrice,
                              double originalPrice,
                              String currency,
                              double rating,
                              String source,
                              double discountPercent,
                              String badge,
                              boolean inStock,
                              Product product) {
            this.rank = rank;
            this.starred = starred;
            this.name = name;
            this.subTitle = subTitle;
            this.priceText = priceText;
            this.oldPriceText = oldPriceText;
            this.effectivePrice = effectivePrice;
            this.originalPrice = originalPrice;
            this.currency = currency;
            this.rating = rating;
            this.source = source;
            this.discountPercent = discountPercent;
            this.badge = badge;
            this.inStock = inStock;
            this.product = product;
        }

        private DashboardDeal displayedAt(int newRank, boolean newStarred) {
            return new DashboardDeal(
                    newRank,
                    newStarred,
                    name,
                    subTitle,
                    priceText,
                    oldPriceText,
                    effectivePrice,
                    originalPrice,
                    currency,
                    rating,
                    source,
                    discountPercent,
                    badge,
                    inStock,
                    product
            );
        }
    }
}
