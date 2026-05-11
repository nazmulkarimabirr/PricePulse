package com.pricepulse.ui;

import com.pricepulse.exceptions.InvalidLoginException;
import com.pricepulse.models.User;
import com.pricepulse.services.*;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;
import com.pricepulse.config.AppConfig;


/**
 * LoginScreen — Dark-theme two-panel login screen for PricePulse.
 *
 * Left  → Branding panel: logo, headline, short description only
 * Right → Centered login card: email, password (show/hide),
 *          login button, sign-up link
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 5.2.0
 */
public class LoginScreen {

    // ── Design tokens (dark theme) ────────────────────────────────────────────
    private static final String BG_DARK      = "#0D1117";
    private static final String BG_LEFT      = "#0D1117";
    private static final String BG_RIGHT     = "#0D1117";
    private static final String BG_CARD      = "#161B22";
    private static final String BG_INPUT     = "#1C2128";
    private static final String ACCENT_GREEN = "#22C55E";
    private static final String ACCENT_DARK  = "#16A34A";
    private static final String BORDER_CARD  = "#30363D";
    private static final String BORDER_INPUT = "#30363D";
    private static final String TEXT_WHITE   = "#F0F6FC";
    private static final String TEXT_BODY    = "#8B949E";
    private static final String ERROR_RED    = "#F85149";
    private static final String SUCCESS_GRN  = "#22C55E";
    private static final String ICON_COLOR   = "#484F58";

    // ── Services ──────────────────────────────────────────────────────────────
    private final Stage          primaryStage;
    private final AuthService    authService;
    private final ApiService     apiService;
    private final HistoryService historyService;

    // ── State ─────────────────────────────────────────────────────────────────
    private TextField     emailField;
    private PasswordField passwordField;
    private TextField     passwordVisible;
    private boolean       passwordShown = false;
    private Label         statusLabel;
    private Button        loginButton;
    private HBox          root;

    public LoginScreen(Stage primaryStage) {
        this.primaryStage   = primaryStage;
        this.authService    = new AuthService();
        this.apiService = AppConfig.USE_MOCK_API
                ? new MockApiService()
                : new ApifyApiService();

        this.historyService = new HistoryService();
        buildUI();
        applyFadeIn();
    }

    // =========================================================================
    //  ROOT
    // =========================================================================
    private void buildUI() {
        root = new HBox(0);
        root.setStyle("-fx-background-color: " + BG_DARK + ";");

        VBox left  = buildLeftPanel();
        VBox right = buildRightPanel();

        left.setPrefWidth(460);
        left.setMinWidth(400);
        left.setMaxWidth(500);
        HBox.setHgrow(right, Priority.ALWAYS);

        root.getChildren().addAll(left, right);
    }

    // =========================================================================
    //  LEFT PANEL — logo, headline, description only
    // =========================================================================
    private VBox buildLeftPanel() {
        VBox panel = new VBox(0);
        panel.setStyle("-fx-background-color: " + BG_LEFT + ";");
        panel.setAlignment(Pos.CENTER_LEFT);

        // ── Logo row ──────────────────────────────────────────────────────────
        HBox logoRow = new HBox(12);
        logoRow.setAlignment(Pos.CENTER_LEFT);
        logoRow.setPadding(new Insets(32, 40, 28, 40));

        StackPane badge = new StackPane();
        Rectangle badgeBg = new Rectangle(44, 44);
        badgeBg.setFill(Color.web(ACCENT_GREEN));
        badgeBg.setArcWidth(10);
        badgeBg.setArcHeight(10);
        Label ppText = new Label("PP");
        ppText.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 15));
        ppText.setTextFill(Color.WHITE);
        VBox badgeContent = new VBox(0);
        badgeContent.setAlignment(Pos.CENTER);
        badgeContent.getChildren().add(ppText);
        badge.getChildren().addAll(badgeBg, badgeContent);

        VBox brandText = new VBox(2);
        HBox nameRow = new HBox(0);
        Label priceLbl = new Label("Price");
        priceLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        priceLbl.setTextFill(Color.web(TEXT_WHITE));
        Label pulseLbl = new Label("Pulse");
        pulseLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        pulseLbl.setTextFill(Color.web(ACCENT_GREEN));
        nameRow.getChildren().addAll(priceLbl, pulseLbl);
        Label tagline = new Label("Track Smarter. Buy Better.");
        tagline.setFont(Font.font("Segoe UI", 12));
        tagline.setTextFill(Color.web(TEXT_BODY));
        brandText.getChildren().addAll(nameRow, tagline);

        logoRow.getChildren().addAll(badge, brandText);

        // ── Headlines + description ───────────────────────────────────────────
        VBox headlineBox = new VBox(4);
        headlineBox.setPadding(new Insets(0, 40, 20, 40));

        Label h1 = new Label("Smart Price Tracking");
        h1.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        h1.setTextFill(Color.web(TEXT_WHITE));
        Label h2 = new Label("for Smarter You!");
        h2.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        h2.setTextFill(Color.web(ACCENT_GREEN));
        Label desc = new Label(
                "PricePulse helps you compare prices across multiple\n" +
                        "e-commerce platforms, track price trends, and get\n" +
                        "the best deals every time."
        );
        desc.setFont(Font.font("Segoe UI", 13));
        desc.setTextFill(Color.web(TEXT_BODY));
        desc.setLineSpacing(3);
        VBox.setMargin(desc, new Insets(10, 0, 0, 0));
        headlineBox.getChildren().addAll(h1, h2, desc);

        panel.getChildren().addAll(logoRow, headlineBox);
        return panel;
    }

    // =========================================================================
    //  RIGHT PANEL
    // =========================================================================
    private VBox buildRightPanel() {
        StackPane centerArea = new StackPane();
        VBox.setVgrow(centerArea, Priority.ALWAYS);
        centerArea.setStyle("-fx-background-color: " + BG_RIGHT + ";");
        centerArea.setPadding(new Insets(40));

        VBox card = new VBox(0);
        card.setMaxWidth(460);
        card.setPrefWidth(460);
        card.setStyle(
                "-fx-background-color: " + BG_CARD + ";" +
                        "-fx-border-color: " + BORDER_CARD + ";" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 14;" +
                        "-fx-background-radius: 14;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 24, 0, 0, 6);"
        );

        // ── Card header ───────────────────────────────────────────────────────
        VBox cardHeader = new VBox(6);
        cardHeader.setPadding(new Insets(32, 36, 24, 36));
        cardHeader.setAlignment(Pos.CENTER);

        Label welcomeLbl = new Label("Welcome Back! 👋");
        welcomeLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        welcomeLbl.setTextFill(Color.web(TEXT_WHITE));

        HBox subRow = new HBox(5);
        subRow.setAlignment(Pos.CENTER);
        Label loginTo = new Label("Login to continue to");
        loginTo.setFont(Font.font("Segoe UI", 13));
        loginTo.setTextFill(Color.web(TEXT_BODY));
        Label ppName = new Label("PricePulse");
        ppName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        ppName.setTextFill(Color.web(ACCENT_GREEN));
        subRow.getChildren().addAll(loginTo, ppName);
        cardHeader.getChildren().addAll(welcomeLbl, subRow);

        // ── Card body ─────────────────────────────────────────────────────────
        VBox cardBody = new VBox(16);
        cardBody.setPadding(new Insets(8, 36, 24, 36));

        // Email field
        VBox emailGroup = buildLabeledField("Email / Username",
                emailField = buildPlainInput("Enter your email or username", false));

        // Password with show/hide
        passwordField   = (PasswordField) buildPlainInput("Enter your password", true);
        passwordVisible = buildPlainInput("Enter your password", false);
        passwordVisible.setManaged(false);
        passwordVisible.setVisible(false);
        passwordField.textProperty().addListener((obs, o, n) -> {
            if (!passwordShown) passwordVisible.setText(n);
        });
        passwordVisible.textProperty().addListener((obs, o, n) -> {
            if (passwordShown) passwordField.setText(n);
        });

        Button eyeBtn = new Button("🙈");
        eyeBtn.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-cursor: hand; -fx-font-size: 14px; -fx-padding: 0 6 0 0;"
        );
        eyeBtn.setOnAction(e -> {
            passwordShown = !passwordShown;
            if (passwordShown) {
                passwordVisible.setText(passwordField.getText());
                passwordVisible.setManaged(true);  passwordVisible.setVisible(true);
                passwordField.setManaged(false);   passwordField.setVisible(false);
                eyeBtn.setText("👁");
            } else {
                passwordField.setText(passwordVisible.getText());
                passwordField.setManaged(true);    passwordField.setVisible(true);
                passwordVisible.setManaged(false); passwordVisible.setVisible(false);
                eyeBtn.setText("🙈");
            }
        });

        StackPane passStack = new StackPane(passwordField, passwordVisible, eyeBtn);
        StackPane.setAlignment(eyeBtn, Pos.CENTER_RIGHT);
        Label passLabel = new Label("Password");
        passLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        passLabel.setTextFill(Color.web(TEXT_BODY));
        VBox passGroup = new VBox(7, passLabel, passStack);

        // Status label
        statusLabel = new Label("");
        statusLabel.setFont(Font.font("Segoe UI", 11));
        statusLabel.setTextFill(Color.web(ERROR_RED));
        statusLabel.setWrapText(true);
        statusLabel.setMinHeight(14);

        // Login button
        loginButton = new Button("→  Login");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(48);
        loginButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        loginButton.setTextFill(Color.WHITE);
        loginButton.setStyle(buildBtnStyle(ACCENT_GREEN));
        loginButton.setOnAction(e -> handleLogin());
        loginButton.setOnMouseEntered(e -> loginButton.setStyle(buildBtnStyle(ACCENT_DARK)));
        loginButton.setOnMouseExited(e  -> loginButton.setStyle(buildBtnStyle(ACCENT_GREEN)));

        emailField.setOnAction(e -> handleLogin());
        passwordField.setOnAction(e -> handleLogin());
        passwordVisible.setOnAction(e -> handleLogin());

        cardBody.getChildren().addAll(emailGroup, passGroup, statusLabel, loginButton);

        // ── Card footer ───────────────────────────────────────────────────────
        HBox cardFooter = new HBox(6);
        cardFooter.setAlignment(Pos.CENTER);
        cardFooter.setPadding(new Insets(18, 36, 22, 36));
        cardFooter.setStyle("-fx-border-color:" + BORDER_CARD + ";-fx-border-width:1 0 0 0;");

        Label noAccLbl = new Label("Don't have an account?");
        noAccLbl.setFont(Font.font("Segoe UI", 12));
        noAccLbl.setTextFill(Color.web(TEXT_BODY));

        Button signUpBtn = new Button("Sign Up");
        signUpBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        signUpBtn.setTextFill(Color.web(ACCENT_GREEN));
        signUpBtn.setStyle(
                "-fx-background-color: transparent; -fx-border-width: 0;" +
                        "-fx-cursor: hand; -fx-underline: true; -fx-padding: 0;"
        );
        signUpBtn.setOnAction(e -> showSignupScreen());
        signUpBtn.setOnMouseEntered(e -> signUpBtn.setTextFill(Color.web(ACCENT_DARK)));
        signUpBtn.setOnMouseExited(e  -> signUpBtn.setTextFill(Color.web(ACCENT_GREEN)));
        cardFooter.getChildren().addAll(noAccLbl, signUpBtn);

        card.getChildren().addAll(cardHeader, cardBody, cardFooter);
        centerArea.getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);

        VBox rightWrapper = new VBox(centerArea);
        VBox.setVgrow(centerArea, Priority.ALWAYS);
        return rightWrapper;
    }

    // =========================================================================
    //  FIELD BUILDERS
    // =========================================================================
    private VBox buildLabeledField(String labelText, TextField field) {
        VBox group = new VBox(7);
        Label lbl = new Label(labelText);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web(TEXT_BODY));
        group.getChildren().addAll(lbl, field);
        return group;
    }

    private TextField buildPlainInput(String prompt, boolean isPassword) {
        TextField field = isPassword ? new PasswordField() : new TextField();
        field.setPromptText(prompt);
        field.setPrefHeight(46);
        field.setFont(Font.font("Segoe UI", 13));
        String base =
                "-fx-background-color:" + BG_INPUT + ";-fx-text-fill:" + TEXT_WHITE + ";" +
                        "-fx-prompt-text-fill:" + ICON_COLOR + ";-fx-border-color:" + BORDER_INPUT + ";" +
                        "-fx-border-width:1;-fx-border-radius:8;-fx-background-radius:8;" +
                        "-fx-padding:0 40 0 12;";
        String focused =
                "-fx-background-color:" + BG_INPUT + ";-fx-text-fill:" + TEXT_WHITE + ";" +
                        "-fx-prompt-text-fill:" + ICON_COLOR + ";-fx-border-color:" + ACCENT_GREEN + ";" +
                        "-fx-border-width:1.5;-fx-border-radius:8;-fx-background-radius:8;" +
                        "-fx-padding:0 40 0 12;";
        field.setStyle(base);
        field.focusedProperty().addListener((obs, was, now) ->
                field.setStyle(now ? focused : base));
        return field;
    }

    private String buildBtnStyle(String color) {
        return "-fx-background-color:" + color + ";-fx-background-radius:10;-fx-cursor:hand;";
    }

    // =========================================================================
    //  LOGIC
    // =========================================================================
    private void handleLogin() {
        String username = emailField.getText().trim();
        String password = passwordShown
                ? passwordVisible.getText()
                : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please enter your username and password.", false);
            return;
        }

        loginButton.setDisable(true);
        loginButton.setText("Signing in...");

        try {
            User user = authService.login(username, password);
            showStatus("Login successful! Loading dashboard...", true);

            PauseTransition pause = new PauseTransition(Duration.millis(600));
            pause.setOnFinished(e -> {
                DashboardScreen dashboard = new DashboardScreen(
                        primaryStage,
                        user,
                        authService,
                        apiService,
                        historyService
                );
                Scene scene = new Scene(dashboard.getRoot(), 1280, 800);
                try {
                    scene.getStylesheets().add(
                            getClass().getResource("/css/style.css").toExternalForm());
                } catch (Exception ignored) {}
                primaryStage.setScene(scene);
            });
            pause.play();

        } catch (InvalidLoginException ex) {
            showStatus(ex.getMessage(), false);
            passwordField.clear();
            passwordVisible.clear();
            passwordField.requestFocus();
            loginButton.setDisable(false);
            loginButton.setText("→  Login");
        }
    }

    private void showSignupScreen() {
        SignupScreen reg = new SignupScreen(primaryStage);
        Scene scene = new Scene(reg.getRoot(), 960, 640);
        try {
            scene.getStylesheets().add(
                    getClass().getResource("/css/style.css").toExternalForm());
        } catch (Exception ignored) {}
        primaryStage.setScene(scene);
    }

    private void showStatus(String message, boolean success) {
        statusLabel.setText(message);
        statusLabel.setTextFill(Color.web(success ? SUCCESS_GRN : ERROR_RED));
    }

    private void applyFadeIn() {
        FadeTransition ft = new FadeTransition(Duration.millis(400), root);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.play();
    }

    // =========================================================================
    //  PUBLIC
    // =========================================================================
    public VBox getRoot() {
        VBox wrapper = new VBox(root);
        VBox.setVgrow(root, Priority.ALWAYS);
        return wrapper;
    }
}