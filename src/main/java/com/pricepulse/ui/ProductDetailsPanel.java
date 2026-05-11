package com.pricepulse.ui;

import com.pricepulse.models.BookProduct;
import com.pricepulse.models.LaptopProduct;
import com.pricepulse.models.PhoneProduct;
import com.pricepulse.models.Product;
import com.pricepulse.utils.AlertUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.Locale;

public class ProductDetailsPanel {

    private final Stage parentStage;
    private final Product product;
    private VBox root;

    // Same palette as the redesigned DashboardScreen
    private static final String BG_MAIN = "#05090D";
    private static final String BG_CARD = "#0B1218";
    private static final String BG_CARD2 = "#101922";
    private static final String BG_PANEL = "#081018";
    private static final String BORDER = "#1C2A33";
    private static final String BORDER_SOFT = "#14222B";
    private static final String GREEN = "#00E676";
    private static final String GREEN_SOFT = "#063C26";
    private static final String GREEN_DARK = "#022516";
    private static final String BLUE = "#38BDF8";
    private static final String AMBER = "#FBBF24";
    private static final String ORANGE = "#FB923C";
    private static final String RED = "#FF5252";
    private static final String RED_DARK = "#3A1212";
    private static final String TEXT_W = "#F4F7FB";
    private static final String TEXT_M = "#AAB6C2";
    private static final String TEXT_D = "#65717D";

    public ProductDetailsPanel(Product product) {
        this(null, product);
    }

    public ProductDetailsPanel(Stage parent, Product product) {
        this.parentStage = parent;
        this.product = product;
        this.root = buildRoot(null);
    }

    public void show() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (parentStage != null) {
            dialog.initOwner(parentStage);
        }
        dialog.setTitle("Product Details");
        dialog.setResizable(false);

        root = buildRoot(dialog);
        Scene scene = new Scene(root, 500, 610);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    public Node getRoot() {
        return root;
    }

    private VBox buildRoot(Stage dialog) {
        VBox view = new VBox(0);
        view.setStyle("-fx-background-color:" + BG_MAIN + ";");
        view.getChildren().addAll(
                buildHeader(),
                buildBody(),
                buildFooter(dialog)
        );
        return view;
    }

    // Header

    private VBox buildHeader() {
        VBox header = new VBox(14);
        header.setPadding(new Insets(22, 22, 18, 22));
        header.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:0 0 1 0;");

        HBox sourceRow = new HBox(10);
        sourceRow.setAlignment(Pos.CENTER_LEFT);

        StackPane sourceIcon = new StackPane();
        Circle iconBg = new Circle(17, Color.web(GREEN_SOFT));
        Label icon = lbl(sourceInitial(), 12, FontWeight.EXTRA_BOLD, GREEN);
        sourceIcon.getChildren().addAll(iconBg, icon);

        Label sourceBadge = pill(safe(product.getSource(), "Unknown"), sourceColor(product.getSource()), sourceColor(product.getSource()) + "22");
        Region sourceSpacer = new Region();
        HBox.setHgrow(sourceSpacer, Priority.ALWAYS);
        Label statusBadge = pill(isInStock() ? "In Stock" : "Out of Stock", isInStock() ? GREEN : RED, isInStock() ? GREEN_DARK : RED_DARK);
        sourceRow.getChildren().addAll(sourceIcon, sourceBadge, sourceSpacer, statusBadge);

        Label title = lbl(safe(product.getTitle(), "Untitled product"), 18, FontWeight.BOLD, TEXT_W);
        title.setWrapText(true);
        title.setMaxWidth(450);

        HBox priceRow = new HBox(10);
        priceRow.setAlignment(Pos.BASELINE_LEFT);

        Label price = lbl(formatMoney(product.getCurrency(), product.getEffectivePrice()), 28, FontWeight.EXTRA_BOLD, GREEN);
        priceRow.getChildren().add(price);

        double discount = getDiscountPercent();
        if (discount > 0 && product.getOriginalPrice() > 0) {
            Label original = lbl(formatMoney(product.getCurrency(), product.getOriginalPrice()), 13, FontWeight.NORMAL, TEXT_M);
            original.setStyle("-fx-strikethrough:true;-fx-text-fill:" + TEXT_M + ";");

            Label discountBadge = pill(String.format(Locale.US, "-%.0f%%", discount), RED, RED_DARK);
            priceRow.getChildren().addAll(original, discountBadge);
        }

        HBox ratingRow = new HBox(8);
        ratingRow.setAlignment(Pos.CENTER_LEFT);
        double rating = product.getRating();
        Label stars = lbl(buildStars(rating), 14, FontWeight.BOLD, rating >= 4.0 ? AMBER : TEXT_M);
        Label ratingVal = lbl(String.format(Locale.US, "%.1f / 5", rating), 12, FontWeight.NORMAL, TEXT_M);
        ratingRow.getChildren().addAll(stars, ratingVal);

        header.getChildren().addAll(sourceRow, title, priceRow, ratingRow);
        return header;
    }

    // Body

    private ScrollPane buildBody() {
        VBox body = new VBox(0);
        body.setPadding(new Insets(2, 0, 8, 0));
        body.setStyle("-fx-background-color:" + BG_MAIN + ";");

        body.getChildren().add(sectionLabel("General Info"));
        body.getChildren().add(infoCard(buildGeneralRows()));

        VBox specificRows = buildSpecificRows();
        if (specificRows != null) {
            body.getChildren().add(sectionLabel(specificSectionTitle()));
            body.getChildren().add(infoCard(specificRows));
        }

        body.getChildren().add(sectionLabel("Price Insight"));
        body.getChildren().add(infoCard(buildPriceRows()));

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(420);
        scroll.setStyle(
                "-fx-background:" + BG_MAIN + ";"
                        + "-fx-background-color:" + BG_MAIN + ";"
                        + "-fx-border-color:transparent;");
        return scroll;
    }

    private VBox buildGeneralRows() {
        VBox rows = new VBox(0);
        rows.getChildren().addAll(
                infoRow("Brand", product.getBrand(), false),
                infoRow("Category", product.getCategory(), true),
                infoRow("Availability", product.getAvailability(), false, isInStock() ? GREEN : RED),
                infoRow("Deal", product.getDealLabel(), true)
        );
        return rows;
    }

    private VBox buildPriceRows() {
        double savings = Math.max(0, product.getOriginalPrice() - product.getEffectivePrice());
        double discount = getDiscountPercent();
        VBox rows = new VBox(0);
        rows.getChildren().addAll(
                infoRow("Current", formatMoney(product.getCurrency(), product.getEffectivePrice()), false, GREEN),
                infoRow("Original", product.getOriginalPrice() > 0 ? formatMoney(product.getCurrency(), product.getOriginalPrice()) : "-", true),
                infoRow("You Save", savings > 0 ? formatMoney(product.getCurrency(), savings) : "-", false, savings > 0 ? GREEN : TEXT_M),
                infoRow("Discount", discount > 0 ? String.format(Locale.US, "%.0f%%", discount) : "-", true, discount > 0 ? RED : TEXT_M)
        );
        return rows;
    }

    private VBox buildSpecificRows() {
        if (product instanceof LaptopProduct lap) {
            VBox rows = new VBox(0);
            rows.getChildren().addAll(
                    infoRow("Processor", lap.getProcessor(), false),
                    infoRow("RAM", lap.getRamGB() + " GB", true)
            );
            return rows;
        }
        if (product instanceof PhoneProduct phone) {
            VBox rows = new VBox(0);
            rows.getChildren().addAll(
                    infoRow("Screen", phone.getScreenSize(), false),
                    infoRow("Battery", phone.getBatteryMah() + " mAh", true)
            );
            return rows;
        }
        if (product instanceof BookProduct book) {
            VBox rows = new VBox(0);
            rows.getChildren().addAll(
                    infoRow("Author", book.getAuthor(), false),
                    infoRow("ISBN", book.getIsbn(), true)
            );
            return rows;
        }
        return null;
    }

    private String specificSectionTitle() {
        if (product instanceof LaptopProduct) return "Laptop Specs";
        if (product instanceof PhoneProduct) return "Phone Specs";
        if (product instanceof BookProduct) return "Book Info";
        return "Details";
    }

    // Footer

    private HBox buildFooter(Stage dialog) {
        HBox footer = new HBox(10);
        footer.setPadding(new Insets(16, 22, 16, 22));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1 0 0 0;");

        Button closeBtn = outlineButton("Close");
        closeBtn.setOnAction(e -> {
            if (dialog != null) {
                dialog.close();
            } else if (root != null && root.getScene() != null && root.getScene().getWindow() != null) {
                root.getScene().getWindow().hide();
            }
        });

        Button openBtn = primaryButton("Open Product Page  →");
        openBtn.setDisable(product.getProductUrl() == null || product.getProductUrl().isBlank());
        openBtn.setOnAction(e -> openProductPage());

        footer.getChildren().addAll(closeBtn, openBtn);
        return footer;
    }

    private void openProductPage() {
        try {
            if (product.getProductUrl() == null || product.getProductUrl().isBlank()) {
                AlertUtils.showError("No product URL is available.");
                return;
            }
            Desktop.getDesktop().browse(URI.create(product.getProductUrl()));
        } catch (Exception ex) {
            AlertUtils.showError("Could not open browser: " + ex.getMessage());
        }
    }

    // UI helpers

    private Label sectionLabel(String text) {
        Label label = lbl(text.toUpperCase(Locale.ROOT), 10, FontWeight.EXTRA_BOLD, TEXT_D);
        label.setPadding(new Insets(16, 22, 7, 22));
        return label;
    }

    private VBox infoCard(VBox rows) {
        rows.setStyle(
                "-fx-background-color:" + BG_CARD + ";"
                        + "-fx-border-color:" + BORDER + ";"
                        + "-fx-border-width:1;"
                        + "-fx-border-radius:8;"
                        + "-fx-background-radius:8;");

        VBox wrapper = new VBox(rows);
        wrapper.setPadding(new Insets(0, 18, 0, 18));
        return wrapper;
    }

    private HBox infoRow(String labelText, String valueText, boolean stripe) {
        return infoRow(labelText, valueText, stripe, null);
    }

    private HBox infoRow(String labelText, String valueText, boolean stripe, String valueColor) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(11, 12, 11, 12));
        row.setStyle(
                "-fx-background-color:" + (stripe ? BG_PANEL : BG_CARD) + ";"
                        + "-fx-border-color:" + BORDER_SOFT + ";"
                        + "-fx-border-width:0 0 1 0;");

        Label label = lbl(labelText, 12, FontWeight.NORMAL, TEXT_M);
        label.setPrefWidth(120);

        Label value = lbl(safe(valueText, "-"), 12, FontWeight.BOLD, valueColor != null ? valueColor : TEXT_W);
        value.setWrapText(true);
        HBox.setHgrow(value, Priority.ALWAYS);

        row.getChildren().addAll(label, value);
        return row;
    }

    private Label pill(String text, String fg, String bg) {
        Label label = lbl(text, 11, FontWeight.BOLD, fg);
        label.setPadding(new Insets(5, 10, 5, 10));
        label.setStyle(
                "-fx-background-color:" + bg + ";"
                        + "-fx-border-radius:5;"
                        + "-fx-background-radius:5;");
        return label;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.setPrefHeight(36);
        button.setPadding(new Insets(0, 16, 0, 16));
        button.setFont(Font.font("System", FontWeight.BOLD, 12));
        button.setTextFill(Color.web(BG_MAIN));
        button.setCursor(Cursor.HAND);
        button.setStyle(primaryButtonStyle(GREEN));
        button.setOnMouseEntered(e -> button.setStyle(primaryButtonStyle("#00C965")));
        button.setOnMouseExited(e -> button.setStyle(primaryButtonStyle(GREEN)));
        return button;
    }

    private Button outlineButton(String text) {
        Button button = new Button(text);
        button.setPrefHeight(36);
        button.setPadding(new Insets(0, 16, 0, 16));
        button.setFont(Font.font("System", FontWeight.NORMAL, 12));
        button.setTextFill(Color.web(TEXT_W));
        button.setCursor(Cursor.HAND);
        button.setStyle(outlineButtonStyle("transparent"));
        button.setOnMouseEntered(e -> button.setStyle(outlineButtonStyle(BG_CARD2)));
        button.setOnMouseExited(e -> button.setStyle(outlineButtonStyle("transparent")));
        return button;
    }

    private String primaryButtonStyle(String bg) {
        return "-fx-background-color:" + bg + ";"
                + "-fx-background-radius:6;"
                + "-fx-border-radius:6;";
    }

    private String outlineButtonStyle(String bg) {
        return "-fx-background-color:" + bg + ";"
                + "-fx-border-color:" + BORDER + ";"
                + "-fx-border-width:1;"
                + "-fx-border-radius:6;"
                + "-fx-background-radius:6;";
    }

    private Label lbl(String text, double size, FontWeight weight, String color) {
        Label label = new Label(text);
        label.setFont(Font.font("System", weight, size));
        label.setTextFill(Color.web(color));
        return label;
    }

    // Utility

    private String buildStars(double rating) {
        int full = (int) Math.floor(Math.max(0, Math.min(5, rating)));
        boolean half = rating - full >= 0.3 && full < 5;
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < full; i++) stars.append("★");
        if (half) stars.append("½");
        for (int i = full + (half ? 1 : 0); i < 5; i++) stars.append("☆");
        return stars.toString();
    }

    private boolean isInStock() {
        String availability = product.getAvailability();
        return availability != null && availability.toLowerCase(Locale.ROOT).contains("in stock");
    }

    private String sourceInitial() {
        String source = safe(product.getSource(), "?").trim();
        return source.isEmpty() ? "?" : source.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private String sourceColor(String source) {
        return switch (safe(source, "")) {
            case "Amazon" -> AMBER;
            case "Daraz" -> ORANGE;
            case "Alibaba" -> "#FF6B6B";
            case "Flipkart" -> BLUE;
            default -> GREEN;
        };
    }

    private String formatMoney(String currency, double amount) {
        String symbol = currencySymbol(currency);
        if ("$".equals(symbol)) {
            return String.format(Locale.US, "$%.2f", amount);
        }
        return String.format(Locale.US, "%s %.2f", symbol, amount);
    }

    private String currencySymbol(String currency) {
        if (currency == null || currency.isBlank()) return "$";
        if ("USD".equalsIgnoreCase(currency)) return "$";
        return currency;
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private double getDiscountPercent() {
        Double direct = invokeDoubleGetter("getDiscountPercentage");
        if (direct != null) return direct;

        direct = invokeDoubleGetter("getDiscountPercent");
        if (direct != null) return direct;

        if (product.getOriginalPrice() <= 0) return 0;
        return Math.max(0, (product.getOriginalPrice() - product.getEffectivePrice()) / product.getOriginalPrice() * 100.0);
    }

    private Double invokeDoubleGetter(String methodName) {
        try {
            Method method = product.getClass().getMethod(methodName);
            Object value = method.invoke(product);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
        } catch (Exception ignored) {
            // Supports both getDiscountPercentage() and getDiscountPercent() without tying this panel to one model version.
        }
        return null;
    }
}
