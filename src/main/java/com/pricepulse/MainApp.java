package com.pricepulse;

import com.pricepulse.ui.LoginScreen;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * MainApp — JavaFX entry point for PricePulse.
 *
 * Bootstraps the application:
 *  - Sets window size to match LoginScreen / SignupScreen dimensions
 *  - Loads CSS from classpath (works after Maven build, no hardcoded path)
 *  - Sets window title, minimum size, and close behaviour
 *
 * @author Nazmul Karim Abir — North South University (CSE 215)
 * @version 2.0.0
 */
public class MainApp extends Application {

    // ── Window constants ──────────────────────────────────────────────────────
    private static final String APP_TITLE  = "PricePulse — Smart Price Tracker";
    private static final double WIN_WIDTH  = 960;
    private static final double WIN_HEIGHT = 640;
    private static final double MIN_WIDTH  = 860;
    private static final double MIN_HEIGHT = 580;

    // =========================================================================
    //  ENTRY POINT
    // =========================================================================
    @Override
    public void start(Stage primaryStage) {

        // ── Build the login screen ────────────────────────────────────────────
        LoginScreen loginScreen = new LoginScreen(primaryStage);
        Scene scene = new Scene(loginScreen.getRoot(), WIN_WIDTH, WIN_HEIGHT);

        // ── Load CSS from classpath (safe — no hardcoded absolute path) ───────
        try {
            String css = getClass()
                    .getResource("/css/style.css")
                    .toExternalForm();
            scene.getStylesheets().add(css);
        } catch (Exception e) {
            System.err.println("[MainApp] CSS not found — continuing without stylesheet.");
        }

        // ── Stage configuration ───────────────────────────────────────────────
        primaryStage.setTitle(APP_TITLE);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(MIN_WIDTH);
        primaryStage.setMinHeight(MIN_HEIGHT);
        primaryStage.setResizable(true);
        primaryStage.centerOnScreen();

        // ── App icon (place icon.png in src/main/resources/images/) ──────────
        try {
            Image icon = new Image(
                    getClass().getResourceAsStream("/images/icon.png"));
            primaryStage.getIcons().add(icon);
        } catch (Exception e) {
            // Icon is optional — silently skip if missing
        }

        // ── Graceful shutdown on window close ─────────────────────────────────
        primaryStage.setOnCloseRequest(e -> {
            Platform.exit();
            System.exit(0);
        });

        primaryStage.show();
    }

    // =========================================================================
    //  MAIN
    // =========================================================================
    public static void main(String[] args) {
        launch(args);
    }
}