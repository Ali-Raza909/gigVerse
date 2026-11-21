package gigverse;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.screens.LoginScreen;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.application.Platform;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Navigator nav = new Navigator();
        try {
            AppConfig config = AppConfig.load();
            nav.go(new LoginScreen(nav, config));
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("GigVerse startup error");
            alert.setHeaderText("GigVerse could not start");
            alert.setContentText("Check Java, Maven, Oracle, and app.properties, then try again.\n\n"
                    + (e.getMessage() == null ? "Unknown startup error." : e.getMessage()));
            alert.showAndWait();
            Platform.exit();
            return;
        }

        Scene scene = new Scene(nav.root(), 1100, 720);
        stage.setMinWidth(760);
        stage.setMinHeight(560);
        stage.setTitle("GigVerse");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
