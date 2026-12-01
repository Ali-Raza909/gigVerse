package gigverse;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.screens.LoginScreen;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.application.Platform;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Navigator nav = new Navigator();
        var visualBounds = Screen.getPrimary().getVisualBounds();
        double windowWidth = Math.min(1280, Math.max(1, visualBounds.getWidth() - 40));
        double windowHeight = Math.min(800, Math.max(1, visualBounds.getHeight() - 80));
        stage.initStyle(javafx.stage.StageStyle.DECORATED);
        stage.setResizable(true);
        stage.setMinWidth(Math.min(760, windowWidth));
        stage.setMinHeight(Math.min(540, windowHeight));
        stage.setTitle("GigVerse");
        stage.getIcons().add(new javafx.scene.image.Image(App.class.getResource("/brand/icon.png").toExternalForm()));
        stage.setScene(new Scene(nav.root(), windowWidth, windowHeight));
        stage.show();
        stage.setX(visualBounds.getMinX() + (visualBounds.getWidth() - stage.getWidth()) / 2);
        stage.setY(visualBounds.getMinY() + (visualBounds.getHeight() - stage.getHeight()) / 2);
        connect(nav, stage);
    }

    private void connect(Navigator nav, Stage stage) {
        var loading = new javafx.scene.control.Label("Connecting to GigVerse…");
        nav.showStartup(new javafx.scene.layout.StackPane(loading));
        var task = new javafx.concurrent.Task<AppConfig>() {
            protected AppConfig call() { return AppConfig.load(); }
        };
        task.setOnSucceeded(e -> {
            if (stage.isShowing()) nav.go(new LoginScreen(nav, task.getValue()));
        });
        task.setOnFailed(e -> {
            var title = new javafx.scene.control.Label("Couldn’t connect to GigVerse");
            gigverse.ui.Theme.styleTitle(title);
            var detail = new javafx.scene.control.Label("Check your Oracle connection and app.properties, then retry.");
            detail.setWrapText(true);
            var problem = new javafx.scene.control.Label(task.getException().getMessage());
            problem.setWrapText(true);
            var retry = new javafx.scene.control.Button("Retry connection");
            retry.setOnAction(event -> connect(nav, stage));
            var panel = new javafx.scene.layout.VBox(14, title, detail, problem, retry);
            panel.setAlignment(javafx.geometry.Pos.CENTER);
            panel.setPadding(new javafx.geometry.Insets(32));
            nav.showStartup(panel);
        });
        var worker = new Thread(task, "gigverse-startup");
        worker.setDaemon(true);
        worker.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
