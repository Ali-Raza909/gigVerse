package gigverse.ui.screens;

import gigverse.config.AppConfig;
import gigverse.ui.Navigator;
import gigverse.ui.Screen;
import gigverse.ui.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class LoginScreen extends Screen {

    private final AppConfig config;

    public LoginScreen(Navigator nav, AppConfig config) {
        super(nav);
        this.config = config;
    }

    @Override
    protected Parent buildContent() {
        TextField emailOrIdField = new TextField();
        PasswordField passwordField = new PasswordField();

        Button loginButton = new Button("Sign in");
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(e -> run(() -> {
            config.auth().login(emailOrIdField.getText(), passwordField.getText());
            nav.go(new DashboardScreen(nav, config));
        }));

        Button registerButton = new Button("Register");
        registerButton.getStyleClass().add("secondary");
        registerButton.setOnAction(e -> nav.go(new RegisterScreen(nav, config)));

        var title = DeskLayout.text("Welcome back", "page-title");
        var subtitle = DeskLayout.text("Log in with your university email or roll number.", "page-copy");
        emailOrIdField.setPromptText("e.g. 25I-0984");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setText("Create an account");
        var session = new VBox(4, DeskLayout.text("Session length", "field-caption"),
                DeskLayout.text("Your session ends when your sign-in expires or your enrollment validity ends.", "muted"));
        session.getStyleClass().add("session-note");
        var links = new javafx.scene.layout.HBox(10, new Label("New here?"), registerButton);
        links.setAlignment(Pos.CENTER_LEFT);
        var form = new VBox(20, new VBox(6, title, subtitle),
                DeskLayout.field("Email or roll number", emailOrIdField), DeskLayout.field("Password", passwordField),
                loginButton, session, links);
        form.setMaxHeight(VBox.USE_PREF_SIZE);
        return DeskLayout.auth(nav, form);
    }
}
