package com.pricepulse.ui;

import com.pricepulse.services.AuthService;
import com.pricepulse.utils.AlertUtils;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * SignupScreen — Dark-theme user registration screen for PricePulse.
 *
 * Left  → Branding panel: logo, headline, short description only
 *          (mirrors LoginScreen — no feature rows, no chart)
 * Right → Signup card: Full Name, Username, Password (show/hide + strength),
 *          Confirm Password — NO email field
 *
 * Password rules shown as placeholder text; inline red errors appear
 * only when the user submits and the rules are violated.
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 4.0.0
 */
public class SignupScreen {

    // ── Design tokens — identical to LoginScreen ──────────────────────────────
    private static final String BG_DARK      = "#0D1117";
    private static final String BG_CARD      = "#161B22";
    private static final String BG_INPUT     = "#1C2128";
    private static final String ACCENT_GREEN = "#22C55E";
    private static final String ACCENT_DARK  = "#16A34A";
    private static final String BORDER_CARD  = "#30363D";
    private static final String BORDER_INPUT = "#30363D";
    private static final String TEXT_WHITE   = "#F0F6FC";
    private static final String TEXT_BODY    = "#8B949E";
    private static final String TEXT_MUTED   = "#484F58";
    private static final String ERROR_RED    = "#F85149";
    private static final String SUCCESS_GRN  = "#22C55E";

    // ── State ─────────────────────────────────────────────────────────────────
    private final Stage       primaryStage;
    private final AuthService authService;

    // Form fields
    private TextField     fullNameField;
    private TextField     usernameField;
    private PasswordField passwordField;
    private TextField     passwordVisible;
    private PasswordField confirmField;
    private TextField     confirmVisible;
    private boolean       passwordShown = false;
    private boolean       confirmShown  = false;

    // Inline error / strength labels
    private Label fullNameError;
    private Label usernameError;
    private Label passwordError;
    private Label confirmError;
    private Label strengthLabel;

    private Button signupButton;
    private HBox   root;

    // ── Constructor ───────────────────────────────────────────────────────────
    public SignupScreen(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.authService  = new AuthService();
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
    //  LEFT PANEL — logo, headline, description only (mirrors LoginScreen)
    // =========================================================================
    private VBox buildLeftPanel() {
        VBox panel = new VBox(0);
        panel.setStyle("-fx-background-color: " + BG_DARK + ";");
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

        Label h1 = new Label("Join PricePulse");
        h1.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        h1.setTextFill(Color.web(TEXT_WHITE));

        Label h2 = new Label("Start Saving Today!");
        h2.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        h2.setTextFill(Color.web(ACCENT_GREEN));

        Label desc = new Label(
                "Create your free account and unlock smart\n" +
                        "price comparisons across Amazon, Daraz,\n" +
                        "Alibaba and Flipkart instantly."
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
    //  RIGHT PANEL — signup card
    // =========================================================================
    private VBox buildRightPanel() {
        StackPane centerArea = new StackPane();
        VBox.setVgrow(centerArea, Priority.ALWAYS);
        centerArea.setStyle("-fx-background-color: " + BG_DARK + ";");
        centerArea.setPadding(new Insets(40));

        // ── Card ──────────────────────────────────────────────────────────────
        VBox card = new VBox(0);
        card.setMaxWidth(460);
        card.setPrefWidth(460);
        card.setStyle(
                "-fx-background-color: " + BG_CARD  + ";" +
                        "-fx-border-color: "     + BORDER_CARD + ";" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 14;" +
                        "-fx-background-radius: 14;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 24, 0, 0, 6);"
        );

        // ── Card header ───────────────────────────────────────────────────────
        VBox cardHeader = new VBox(6);
        cardHeader.setPadding(new Insets(32, 36, 24, 36));
        cardHeader.setAlignment(Pos.CENTER);

        Label headingLbl = new Label("Create Your Account 🚀");
        headingLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        headingLbl.setTextFill(Color.web(TEXT_WHITE));

        Label subLbl = new Label("Join thousands of smart shoppers on PricePulse");
        subLbl.setFont(Font.font("Segoe UI", 13));
        subLbl.setTextFill(Color.web(TEXT_BODY));
        subLbl.setTextAlignment(TextAlignment.CENTER);
        subLbl.setWrapText(true);

        cardHeader.getChildren().addAll(headingLbl, subLbl);

        // ── Card body ─────────────────────────────────────────────────────────
        VBox cardBody = new VBox(16);
        cardBody.setPadding(new Insets(8, 36, 24, 36));

        // Full Name
        VBox fullNameGroup = buildLabeledField(
                "Full Name",
                fullNameField = makeDarkTextField("Enter your full name"),
                fullNameError = makeErrorLabel()
        );

        // Username
        VBox usernameGroup = buildLabeledField(
                "Username",
                usernameField = makeDarkTextField("Choose a unique username (letters, numbers, _)"),
                usernameError = makeErrorLabel()
        );

        // Password + show/hide + strength
        passwordField   = new PasswordField();
        styleInput(passwordField, "Min 6 chars, at least 1 letter and 1 number");
        passwordVisible = makeDarkTextField("Min 6 chars, at least 1 letter and 1 number");
        passwordVisible.setManaged(false);
        passwordVisible.setVisible(false);

        passwordField.textProperty().addListener((obs, o, n) -> {
            if (!passwordShown) passwordVisible.setText(n);
            updateStrengthLabel(n);
        });
        passwordVisible.textProperty().addListener((obs, o, n) -> {
            if (passwordShown) passwordField.setText(n);
        });

        Button passEye = makeEyeButton();
        passEye.setOnAction(e -> {
            passwordShown = !passwordShown;
            toggleVisibility(passwordField, passwordVisible, passEye, passwordShown);
        });
        StackPane passStack = new StackPane(passwordField, passwordVisible, passEye);
        StackPane.setAlignment(passEye, Pos.CENTER_RIGHT);

        strengthLabel = new Label("");
        strengthLabel.setFont(Font.font("Segoe UI", 11));

        passwordError = makeErrorLabel();

        VBox passwordGroup = new VBox(7);
        Label passLabel = new Label("Password");
        passLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        passLabel.setTextFill(Color.web(TEXT_BODY));
        passwordGroup.getChildren().addAll(passLabel, passStack, strengthLabel, passwordError);

        // Confirm Password + show/hide
        confirmField   = new PasswordField();
        styleInput(confirmField, "Re-enter your password");
        confirmVisible = makeDarkTextField("Re-enter your password");
        confirmVisible.setManaged(false);
        confirmVisible.setVisible(false);

        confirmField.textProperty().addListener((obs, o, n) -> {
            if (!confirmShown) confirmVisible.setText(n);
        });
        confirmVisible.textProperty().addListener((obs, o, n) -> {
            if (confirmShown) confirmField.setText(n);
        });

        Button confirmEye = makeEyeButton();
        confirmEye.setOnAction(e -> {
            confirmShown = !confirmShown;
            toggleVisibility(confirmField, confirmVisible, confirmEye, confirmShown);
        });
        StackPane confirmStack = new StackPane(confirmField, confirmVisible, confirmEye);
        StackPane.setAlignment(confirmEye, Pos.CENTER_RIGHT);

        confirmError = makeErrorLabel();

        VBox confirmGroup = new VBox(7);
        Label confirmLabel = new Label("Confirm Password");
        confirmLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        confirmLabel.setTextFill(Color.web(TEXT_BODY));
        confirmGroup.getChildren().addAll(confirmLabel, confirmStack, confirmError);

        // Status label (form-wide messages)
        cardBody.getChildren().addAll(fullNameGroup, usernameGroup, passwordGroup, confirmGroup);

        // ── Signup button + terms ──────────────────────────────────────────────
        signupButton = new Button("→  Create Account");
        signupButton.setMaxWidth(Double.MAX_VALUE);
        signupButton.setPrefHeight(48);
        signupButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        signupButton.setTextFill(Color.WHITE);
        signupButton.setStyle(btnStyle(ACCENT_GREEN));
        signupButton.setOnAction(e -> handleSignup());
        signupButton.setOnMouseEntered(e -> signupButton.setStyle(btnStyle(ACCENT_DARK)));
        signupButton.setOnMouseExited(e  -> signupButton.setStyle(btnStyle(ACCENT_GREEN)));

        // Allow Enter key on any field
        fullNameField.setOnAction(e -> handleSignup());
        usernameField.setOnAction(e -> handleSignup());
        passwordField.setOnAction(e -> handleSignup());
        passwordVisible.setOnAction(e -> handleSignup());
        confirmField.setOnAction(e -> handleSignup());
        confirmVisible.setOnAction(e -> handleSignup());

        Label termsNote = new Label(
                "By creating an account you agree to PricePulse's Terms of Use.");
        termsNote.setFont(Font.font("Segoe UI", 10));
        termsNote.setTextFill(Color.web(TEXT_MUTED));
        termsNote.setWrapText(true);
        termsNote.setTextAlignment(TextAlignment.CENTER);

        VBox cardActions = new VBox(10);
        cardActions.setPadding(new Insets(4, 36, 18, 36));
        cardActions.getChildren().addAll(signupButton, termsNote);

        // ── Card footer ───────────────────────────────────────────────────────
        HBox cardFooter = new HBox(6);
        cardFooter.setAlignment(Pos.CENTER);
        cardFooter.setPadding(new Insets(18, 36, 22, 36));
        cardFooter.setStyle(
                "-fx-border-color: " + BORDER_CARD + ";" +
                        "-fx-border-width: 1 0 0 0;"
        );

        Label alreadyLbl = new Label("Already have an account?");
        alreadyLbl.setFont(Font.font("Segoe UI", 12));
        alreadyLbl.setTextFill(Color.web(TEXT_BODY));

        Button loginBtn = new Button("Log In");
        loginBtn.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        loginBtn.setTextFill(Color.web(ACCENT_GREEN));
        loginBtn.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-border-width: 0;" +
                        "-fx-cursor: hand;" +
                        "-fx-underline: true;" +
                        "-fx-padding: 0;"
        );
        loginBtn.setOnAction(e -> showLoginScreen());
        loginBtn.setOnMouseEntered(e -> loginBtn.setTextFill(Color.web(ACCENT_DARK)));
        loginBtn.setOnMouseExited(e  -> loginBtn.setTextFill(Color.web(ACCENT_GREEN)));

        cardFooter.getChildren().addAll(alreadyLbl, loginBtn);

        card.getChildren().addAll(cardHeader, cardBody, cardActions, cardFooter);

        centerArea.getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);

        VBox rightWrapper = new VBox(centerArea);
        VBox.setVgrow(centerArea, Priority.ALWAYS);
        return rightWrapper;
    }

    // =========================================================================
    //  FIELD / STYLE HELPERS
    // =========================================================================
    private VBox buildLabeledField(String labelText, TextField field, Label errorLabel) {
        VBox group = new VBox(7);
        Label lbl = new Label(labelText);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web(TEXT_BODY));
        group.getChildren().addAll(lbl, field, errorLabel);
        return group;
    }

    private void styleInput(TextInputControl field, String prompt) {
        field.setPromptText(prompt);
        ((Control) field).setPrefHeight(46);
        field.setFont(Font.font("Segoe UI", 13));
        field.setStyle(inputStyle());
        field.focusedProperty().addListener((obs, was, now) ->
                field.setStyle(now ? inputFocusStyle() : inputStyle()));
    }

    private TextField makeDarkTextField(String prompt) {
        TextField tf = new TextField();
        styleInput(tf, prompt);
        return tf;
    }

    private Button makeEyeButton() {
        Button btn = new Button("🙈");
        btn.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-cursor: hand;" +
                        "-fx-font-size: 14px;" +
                        "-fx-padding: 0 10 0 0;"
        );
        return btn;
    }

    private void toggleVisibility(PasswordField hidden, TextField visible,
                                  Button eye, boolean showNow) {
        if (showNow) {
            visible.setText(hidden.getText());
            visible.setManaged(true);  visible.setVisible(true);
            hidden.setManaged(false);  hidden.setVisible(false);
            eye.setText("👁");
        } else {
            hidden.setText(visible.getText());
            hidden.setManaged(true);   hidden.setVisible(true);
            visible.setManaged(false); visible.setVisible(false);
            eye.setText("🙈");
        }
    }

    private Label makeErrorLabel() {
        Label lbl = new Label("");
        lbl.setFont(Font.font("Segoe UI", 11));
        lbl.setTextFill(Color.web(ERROR_RED));
        lbl.setVisible(false);
        lbl.setManaged(false);
        return lbl;
    }

    private String inputStyle() {
        return "-fx-background-color: " + BG_INPUT    + ";" +
                "-fx-text-fill: "        + TEXT_WHITE  + ";" +
                "-fx-prompt-text-fill: " + TEXT_MUTED  + ";" +
                "-fx-border-color: "     + BORDER_INPUT + ";" +
                "-fx-border-width: 1;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-padding: 0 40 0 12;";
    }

    private String inputFocusStyle() {
        return "-fx-background-color: " + BG_INPUT    + ";" +
                "-fx-text-fill: "        + TEXT_WHITE  + ";" +
                "-fx-prompt-text-fill: " + TEXT_MUTED  + ";" +
                "-fx-border-color: "     + ACCENT_GREEN + ";" +
                "-fx-border-width: 1.5;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-padding: 0 40 0 12;";
    }

    private String inputErrorStyle() {
        return "-fx-background-color: " + BG_INPUT   + ";" +
                "-fx-text-fill: "        + TEXT_WHITE + ";" +
                "-fx-prompt-text-fill: " + TEXT_MUTED + ";" +
                "-fx-border-color: "     + ERROR_RED  + ";" +
                "-fx-border-width: 1.5;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-padding: 0 40 0 12;";
    }

    private String btnStyle(String color) {
        return "-fx-background-color: " + color + ";" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;";
    }

    // =========================================================================
    //  PASSWORD STRENGTH
    // =========================================================================
    private void updateStrengthLabel(String pw) {
        if (pw == null || pw.isEmpty()) { strengthLabel.setText(""); return; }
        int score = 0;
        if (pw.length() >= 6)                            score++;
        if (pw.length() >= 10)                           score++;
        if (pw.matches(".*[A-Z].*"))                     score++;
        if (pw.matches(".*[0-9].*"))                     score++;
        if (pw.matches(".*[!@#$%^&*()_+\\-=\\[\\]].*")) score++;

        switch (score) {
            case 0, 1 -> { strengthLabel.setText("● Weak");      strengthLabel.setTextFill(Color.web("#F85149")); }
            case 2, 3 -> { strengthLabel.setText("●● Fair");     strengthLabel.setTextFill(Color.web("#F0883E")); }
            case 4    -> { strengthLabel.setText("●●● Good");    strengthLabel.setTextFill(Color.web("#58A6FF")); }
            default   -> { strengthLabel.setText("●●●● Strong"); strengthLabel.setTextFill(Color.web(SUCCESS_GRN)); }
        }
    }

    // =========================================================================
    //  VALIDATION  — clear, user-friendly error messages
    // =========================================================================
    private boolean validateForm() {
        boolean valid = true;

        // Full Name
        if (fullNameField.getText().trim().isEmpty()) {
            showFieldError(fullNameField, fullNameError, "Please enter your full name.");
            valid = false;
        } else {
            clearFieldError(fullNameField, fullNameError);
        }

        // Username
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            showFieldError(usernameField, usernameError, "Please choose a username.");
            valid = false;
        } else if (username.length() < 3) {
            showFieldError(usernameField, usernameError,
                    "Username must be at least 3 characters.");
            valid = false;
        } else if (!username.matches("[a-zA-Z0-9_]+")) {
            showFieldError(usernameField, usernameError,
                    "Only letters, numbers, and underscores are allowed.");
            valid = false;
        } else {
            clearFieldError(usernameField, usernameError);
        }

        // Password
        String password = passwordShown ? passwordVisible.getText() : passwordField.getText();
        if (password.isEmpty()) {
            showFieldError(passwordField, passwordError, "Please enter a password.");
            valid = false;
        } else if (password.length() < 6) {
            showFieldError(passwordField, passwordError,
                    "Password must be at least 6 characters long.");
            valid = false;
        } else if (!password.matches(".*[A-Za-z].*")) {
            showFieldError(passwordField, passwordError,
                    "Password must include at least one letter (e.g. a–z or A–Z).");
            valid = false;
        } else if (!password.matches(".*[0-9].*")) {
            showFieldError(passwordField, passwordError,
                    "Password must include at least one number (e.g. 1, 2, 3...).");
            valid = false;
        } else {
            clearFieldError(passwordField, passwordError);
        }

        // Confirm Password
        String confirm = confirmShown ? confirmVisible.getText() : confirmField.getText();
        if (confirm.isEmpty()) {
            showFieldError(confirmField, confirmError, "Please re-enter your password.");
            valid = false;
        } else if (!confirm.equals(password)) {
            showFieldError(confirmField, confirmError,
                    "Passwords don't match. Please re-enter them.");
            valid = false;
        } else {
            clearFieldError(confirmField, confirmError);
        }

        return valid;
    }

    private void showFieldError(Control field, Label errorLabel, String message) {
        field.setStyle(inputErrorStyle());
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearFieldError(Control field, Label errorLabel) {
        field.setStyle(inputStyle());
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    // =========================================================================
    //  HANDLERS
    // =========================================================================
    private void handleSignup() {
        if (!validateForm()) return;

        String username = usernameField.getText().trim();
        String password = passwordShown ? passwordVisible.getText() : passwordField.getText();
        String fullName = fullNameField.getText().trim();

        signupButton.setDisable(true);
        signupButton.setText("Creating account…");

        // NOTE: AuthService.register signature — if your current method also requires
        // email, pass an empty string or update AuthService to accept (username, password,
        // fullName) without email. See "Classes to update" note in the handoff comment.
        boolean success = authService.register(username, password, "", fullName);

        signupButton.setDisable(false);
        signupButton.setText("→  Create Account");

        if (success) {
            AlertUtils.showInfo("Account created! Please log in.");
            showLoginScreen();
        } else {
            showFieldError(usernameField, usernameError,
                    "That username is already taken. Please choose another.");
        }
    }

    private void showLoginScreen() {
        LoginScreen loginScreen = new LoginScreen(primaryStage);
        Scene scene = new Scene(loginScreen.getRoot(), 960, 640);
        try {
            scene.getStylesheets().add(
                    getClass().getResource("/css/style.css").toExternalForm());
        } catch (Exception ignored) {}
        primaryStage.setScene(scene);
    }

    // =========================================================================
    //  ANIMATION
    // =========================================================================
    private void applyFadeIn() {
        FadeTransition fade = new FadeTransition(Duration.millis(450), root);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
    }

    // =========================================================================
    //  PUBLIC
    // =========================================================================
    public HBox getRoot() {
        return root;
    }
}