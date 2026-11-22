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
        stage.initStyle(javafx.stage.StageStyle.DECORATED);
        stage.setResizable(true);
        stage.setMinWidth(760);
        stage.setMinHeight(540);
        stage.setTitle("GigVerse");
        stage.getIcons().add(new javafx.scene.image.Image(App.class.getResource("/brand/icon.png").toExternalForm()));
        stage.setScene(new Scene(nav.root(), 1060, 720));
        stage.show();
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
