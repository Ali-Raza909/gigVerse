package gigverse;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.screens.LoginScreen;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        AppConfig config = AppConfig.load();
        Navigator nav = new Navigator();
        nav.go(new LoginScreen(nav, config));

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
