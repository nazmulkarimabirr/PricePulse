module com.pricepulse {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.google.gson;
    requires java.net.http;
    requires java.desktop;

    // Allow JavaFX to inject controllers, etc.
    opens com.pricepulse to javafx.graphics, javafx.fxml;

    // Allow Gson to access the fields of our model classes
    opens com.pricepulse.models to com.google.gson;

    // In case Gson also needs access to the main package (for any reason)
    exports com.pricepulse;
}